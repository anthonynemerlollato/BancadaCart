package com.bancadacart.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.TextUtils
import android.util.Base64
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume

class CartAgentAccessibilityService : AccessibilityService() {

    companion object {
        private const val MAX_NODES = 120
        private const val MIN_MEANINGFUL_NODES = 5
        private const val MAX_STEPS_PER_ITEM = 18
        private const val POST_ACTION_DELAY_MS = 2200L
        private const val INITIAL_LAUNCH_DELAY_MS = 3200L
        private const val SCREENSHOT_MAX_WIDTH = 720

        private val FORBIDDEN_CHECKOUT_TERMS = listOf(
            "pagar",
            "finalizar compra",
            "comprar agora",
            "confirmar pedido",
            "pix",
            "cartão",
            "cartao",
            "boleto",
            "pay now",
            "checkout",
            "place order",
            "buy now",
        )
    }

    private data class MappedNode(
        val info: ScreenNodeInfo,
        val node: AccessibilityNodeInfo,
        val bounds: Rect,
    )

    private data class ScreenCaptureSnapshot(
        val nodesJson: String,
        val nodeMap: Map<Int, MappedNode>,
        val meaningfulCount: Int,
    )

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val geminiClient = GeminiClient()
    private var agentJob: Job? = null

    private var windowManager: WindowManager? = null
    private var overlayRoot: View? = null
    private var overlayTitleText: TextView? = null
    private var overlayStepText: TextView? = null
    private var overlayReasonText: TextView? = null
    private var overlayStatusDot: View? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        AgentStateRepository.setServiceConnected(true)

        serviceScope.launch {
            AgentStateRepository.startSignal.collect {
                startAgentLoop()
            }
        }
        serviceScope.launch {
            AgentStateRepository.stopSignal.collect {
                cancelAgentLoop(removeOverlayImmediately = true)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Screen reading is orchestrated cleanly by the coroutine decision loop.
    }

    override fun onInterrupt() {
        cancelAgentLoop(removeOverlayImmediately = true)
    }

    override fun onDestroy() {
        cancelAgentLoop(removeOverlayImmediately = true)
        AgentStateRepository.setServiceConnected(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startAgentLoop() {
        cancelAgentLoop(removeOverlayImmediately = false)

        val currentState = AgentStateRepository.state.value
        val marketplace = currentState.marketplace ?: return
        val queue = currentState.queue
        if (queue.isEmpty()) return

        val apiKey = AgentStateRepository.getApiKey(this)
        if (apiKey.isBlank()) {
            AgentStateRepository.markError("Chave da API Gemini não configurada.")
            return
        }

        showOverlay()
        updateOverlayUi(
            title = "1/${queue.size}: ${queue.first().item}",
            step = "Passo 0/$MAX_STEPS_PER_ITEM",
            reason = "Aguardando ${marketplace.displayName} abrir…",
            isAlert = false,
        )

        agentJob = serviceScope.launch {
            try {
                delay(INITIAL_LAUNCH_DELAY_MS)

                for ((index, item) in queue.withIndex()) {
                    if (!isActive) break

                    val recentActions = mutableListOf<String>()
                    var itemDone = false
                    var safetyBlocked = false

                    if (index > 0) {
                        // Return cleanly to marketplace home for the next item
                        relaunchMarketplace(marketplace)
                        delay(2600L)
                    }

                    for (step in 1..MAX_STEPS_PER_ITEM) {
                        if (!isActive) break

                        val progressHeader = "${index + 1}/${queue.size}: ${item.item}"
                        val stepLabel = "Passo $step/$MAX_STEPS_PER_ITEM"
                        AgentStateRepository.updateRunningStep(
                            itemIndex = index,
                            step = step,
                            reason = "Lendo tela do ${marketplace.displayName}…",
                        )
                        updateOverlayUi(
                            title = progressHeader,
                            step = stepLabel,
                            reason = "Analisando tela com Gemini…",
                            isAlert = false,
                        )

                        val snapshot = captureAccessibilitySnapshot()
                        val screenshotBase64 = if (snapshot.meaningfulCount < MIN_MEANINGFUL_NODES) {
                            updateOverlayUi(
                                title = progressHeader,
                                step = stepLabel,
                                reason = "Fallback visual ativo (capturando tela)…",
                                isAlert = false,
                            )
                            captureScreenshotBase64()
                        } else {
                            null
                        }

                        if (snapshot.meaningfulCount == 0 && screenshotBase64 == null) {
                            AgentStateRepository.updateRunningStep(
                                itemIndex = index,
                                step = step,
                                reason = "Janela vazia ou carregando, aguardando…",
                            )
                            delay(POST_ACTION_DELAY_MS)
                            continue
                        }

                        val decisionResult = geminiClient.decideNextAgentAction(
                            apiKey = apiKey,
                            marketplace = marketplace,
                            item = item,
                            screenNodesJson = snapshot.nodesJson,
                            screenshotBase64 = screenshotBase64,
                            recentActions = recentActions,
                            currentStep = step,
                            maxSteps = MAX_STEPS_PER_ITEM,
                        )

                        val action = decisionResult.getOrElse { error ->
                            val msg = "Erro Gemini: ${error.message ?: "falha de rede"}"
                            AgentStateRepository.updateRunningStep(index, step, msg)
                            updateOverlayUi(progressHeader, stepLabel, msg, isAlert = true)
                            delay(POST_ACTION_DELAY_MS)
                            continue
                        }

                        val shortReason = action.motivo.ifBlank { action.acao.name }
                        AgentStateRepository.updateRunningStep(index, step, shortReason)
                        updateOverlayUi(progressHeader, stepLabel, shortReason, isAlert = false)

                        when (action.acao) {
                            AgentActionType.CLICK_NODE -> {
                                val mapped = action.nodeId?.let { snapshot.nodeMap[it] }
                                if (mapped == null) {
                                    recentActions.add("CLICK_NODE(id=${action.nodeId}): nó indisponível")
                                } else {
                                    val forbidden = findForbiddenCheckoutTerm(mapped.node, action.motivo)
                                    if (forbidden != null) {
                                        handleSafetyBlock(progressHeader, stepLabel, forbidden, shortReason)
                                        safetyBlocked = true
                                        break
                                    }
                                    executeClickNode(mapped)
                                    recentActions.add(action.toShortHistoryString())
                                }
                            }

                            AgentActionType.TAP_NORM -> {
                                val forbiddenInReason = matchForbiddenTerm(action.motivo)
                                if (forbiddenInReason != null) {
                                    handleSafetyBlock(progressHeader, stepLabel, forbiddenInReason, shortReason)
                                    safetyBlocked = true
                                    break
                                }
                                val normX = (action.x ?: 500).coerceIn(0, 1000)
                                val normY = (action.y ?: 500).coerceIn(0, 1000)
                                executeNormalizedTap(normX, normY)
                                recentActions.add(action.toShortHistoryString())
                            }

                            AgentActionType.TYPE_TEXT -> {
                                val mapped = action.nodeId?.let { snapshot.nodeMap[it] }
                                val textToType = action.texto.orEmpty().ifBlank { item.termoBuscaOtimizado }
                                if (mapped != null) {
                                    executeTypeText(mapped, textToType)
                                    recentActions.add(action.toShortHistoryString())
                                } else {
                                    recentActions.add("TYPE_TEXT(id=${action.nodeId}): campo não encontrado")
                                }
                            }

                            AgentActionType.SCROLL_DOWN -> {
                                executeScrollDown()
                                recentActions.add(action.toShortHistoryString())
                            }

                            AgentActionType.BACK -> {
                                performGlobalAction(GLOBAL_ACTION_BACK)
                                recentActions.add(action.toShortHistoryString())
                            }

                            AgentActionType.ITEM_ADDED -> {
                                AgentStateRepository.recordItemAdded(
                                    itemIndex = index,
                                    reason = "${item.item} adicionado ao carrinho.",
                                )
                                updateOverlayUi(
                                    title = progressHeader,
                                    step = stepLabel,
                                    reason = "✓ Item adicionado ao carrinho!",
                                    isAlert = false,
                                )
                                itemDone = true
                                delay(1400L)
                                break
                            }

                            AgentActionType.ERROR -> {
                                AgentStateRepository.recordItemSkipped(
                                    itemIndex = index,
                                    reason = "Pulado (${item.item}): $shortReason",
                                )
                                updateOverlayUi(
                                    title = progressHeader,
                                    step = stepLabel,
                                    reason = "⚠ Pulado: $shortReason",
                                    isAlert = true,
                                )
                                itemDone = true
                                delay(1400L)
                                break
                            }
                        }

                        if (recentActions.size > 4) {
                            recentActions.removeAt(0)
                        }

                        delay(POST_ACTION_DELAY_MS)
                    }

                    if (safetyBlocked) {
                        delay(3500L)
                        removeOverlay()
                        return@launch
                    }

                    if (!itemDone && isActive) {
                        AgentStateRepository.recordItemSkipped(
                            itemIndex = index,
                            reason = "Limite de $MAX_STEPS_PER_ITEM passos atingido para ${item.item}.",
                        )
                    }
                }

                if (isActive) {
                    val finalState = AgentStateRepository.state.value
                    val summary =
                        "Concluído: ${finalState.addedItemsCount} adicionados, ${finalState.skippedItemsCount} pulados."
                    AgentStateRepository.markCompleted(summary)
                    updateOverlayUi(
                        title = "BancadaCart Finalizado",
                        step = "${queue.size}/${queue.size}",
                        reason = summary,
                        isAlert = false,
                    )
                    delay(2600L)
                    removeOverlay()
                }
            } catch (_: CancellationException) {
                removeOverlay()
            } catch (e: Exception) {
                AgentStateRepository.markError("Falha no agente: ${e.message ?: "erro inesperado"}")
                updateOverlayUi(
                    title = "Erro no Agente",
                    step = "Parado",
                    reason = e.message ?: "Falha inesperada",
                    isAlert = true,
                )
                delay(2600L)
                removeOverlay()
            }
        }
    }

    private fun cancelAgentLoop(removeOverlayImmediately: Boolean) {
        agentJob?.cancel()
        agentJob = null
        if (removeOverlayImmediately) {
            removeOverlay()
        }
    }

    private fun handleSafetyBlock(
        progressHeader: String,
        stepLabel: String,
        forbiddenTerm: String,
        shortReason: String,
    ) {
        AgentStateRepository.markSafetyBlocked(
            forbiddenTerm = forbiddenTerm,
            details = "Ação cancelada por segurança ($shortReason).",
        )
        updateOverlayUi(
            title = "TRAVA DE SEGURANÇA",
            step = stepLabel,
            reason = "Clique bloqueado ('$forbiddenTerm') em $progressHeader.",
            isAlert = true,
        )
    }

    private fun relaunchMarketplace(marketplace: Marketplace) {
        try {
            val intent = packageManager.getLaunchIntentForPackage(marketplace.packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                startActivity(intent)
            }
        } catch (_: Exception) {
            // Safe fallback if OS restricts background activity launch
        }
    }

    // --- Screen Reading & Node Serialization ---

    private fun captureAccessibilitySnapshot(): ScreenCaptureSnapshot {
        val root = try {
            rootInActiveWindow
        } catch (_: Exception) {
            null
        } ?: return ScreenCaptureSnapshot("[]", emptyMap(), 0)

        val candidates = mutableListOf<Pair<AccessibilityNodeInfo, Rect>>()
        collectRelevantNodes(root, candidates)

        // Prioritize editable, clickable, and labeled nodes, capped at MAX_NODES
        val prioritized = candidates
            .sortedByDescending { (node, _) ->
                var score = 0
                if (node.isEditable) score += 100
                if (node.isClickable) score += 50
                if (!node.text.isNullOrBlank()) score += 30
                if (!node.contentDescription.isNullOrBlank()) score += 20
                score
            }
            .take(MAX_NODES)

        val jsonArray = JSONArray()
        val nodeMap = LinkedHashMap<Int, MappedNode>(prioritized.size)
        var meaningfulCount = 0

        prioritized.forEachIndexed { index, (node, rect) ->
            val safeText = node.text?.toString()?.trim()?.take(120).orEmpty()
            val safeDesc = node.contentDescription?.toString()?.trim()?.take(120).orEmpty()
            if (safeText.isNotEmpty() || safeDesc.isNotEmpty()) {
                meaningfulCount++
            }
            val shortClass = node.className?.toString()?.substringAfterLast('.').orEmpty()
            val info = ScreenNodeInfo(
                id = index,
                text = safeText,
                desc = safeDesc,
                cls = shortClass,
                clickable = node.isClickable,
                editable = node.isEditable,
                left = rect.left,
                top = rect.top,
                right = rect.right,
                bottom = rect.bottom,
            )
            jsonArray.put(info.toCompactJson())
            nodeMap[index] = MappedNode(info = info, node = node, bounds = rect)
        }

        return ScreenCaptureSnapshot(
            nodesJson = jsonArray.toString(),
            nodeMap = nodeMap,
            meaningfulCount = meaningfulCount,
        )
    }

    private fun collectRelevantNodes(
        node: AccessibilityNodeInfo?,
        out: MutableList<Pair<AccessibilityNodeInfo, Rect>>,
    ) {
        if (node == null || out.size >= MAX_NODES * 3) return
        try {
            if (!node.isVisibleToUser) return
            val rect = Rect()
            node.getBoundsInScreen(rect)
            val hasValidBounds = rect.width() > 4 && rect.height() > 4
            val hasText = !node.text.isNullOrBlank() || !node.contentDescription.isNullOrBlank()
            val isInteractive = node.isClickable || node.isEditable || node.isCheckable

            if (hasValidBounds && (hasText || isInteractive)) {
                out.add(node to rect)
            }

            val childCount = node.childCount
            for (i in 0 until childCount) {
                collectRelevantNodes(node.getChild(i), out)
            }
        } catch (_: Exception) {
            // Safely ignore stale accessibility nodes
        }
    }

    // --- Hard Checkout / Payment Safety Lock ---

    private fun findForbiddenCheckoutTerm(
        targetNode: AccessibilityNodeInfo,
        reason: String,
    ): String? {
        val textsToInspect = mutableListOf<String>()
        if (reason.isNotBlank()) textsToInspect.add(reason)

        fun collectNodeLabels(n: AccessibilityNodeInfo?) {
            if (n == null) return
            try {
                n.text?.toString()?.takeIf { it.isNotBlank() }?.let { textsToInspect.add(it) }
                n.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { textsToInspect.add(it) }
            } catch (_: Exception) {
                // Ignore stale node
            }
        }

        // Target node
        collectNodeLabels(targetNode)
        // Immediate parent
        try {
            collectNodeLabels(targetNode.parent)
        } catch (_: Exception) {
        }
        // Immediate children
        try {
            for (i in 0 until targetNode.childCount) {
                collectNodeLabels(targetNode.getChild(i))
            }
        } catch (_: Exception) {
        }

        for (candidate in textsToInspect) {
            val matched = matchForbiddenTerm(candidate)
            if (matched != null) return matched
        }
        return null
    }

    private fun matchForbiddenTerm(input: String): String? {
        val lower = input.lowercase()
        return FORBIDDEN_CHECKOUT_TERMS.firstOrNull { term -> lower.contains(term) }
    }

    // --- Action Executors ---

    private suspend fun executeClickNode(mapped: MappedNode) {
        val clickedByAction = try {
            if (mapped.node.isClickable) {
                mapped.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }

        if (!clickedByAction) {
            val cx = mapped.bounds.centerX().toFloat().coerceAtLeast(1f)
            val cy = mapped.bounds.centerY().toFloat().coerceAtLeast(1f)
            dispatchTapGesture(cx, cy)
        }
    }

    private suspend fun executeTypeText(mapped: MappedNode, texto: String) {
        try {
            mapped.node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
            val clicked = mapped.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            if (!clicked) {
                dispatchTapGesture(
                    mapped.bounds.centerX().toFloat().coerceAtLeast(1f),
                    mapped.bounds.centerY().toFloat().coerceAtLeast(1f),
                )
            }
            delay(250L)
            val args = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, texto)
            }
            mapped.node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            delay(300L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                mapped.node.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
            }
        } catch (_: Exception) {
            // Safely ignore stale node
        }
    }

    private suspend fun executeNormalizedTap(normX: Int, normY: Int) {
        val (width, height) = getRealScreenSize()
        val px = (normX / 1000f) * width
        val py = (normY / 1000f) * height
        dispatchTapGesture(px.coerceIn(1f, width - 1f), py.coerceIn(1f, height - 1f))
    }

    private suspend fun executeScrollDown() {
        val (width, height) = getRealScreenSize()
        val x = width * 0.5f
        val startY = height * 0.75f
        val endY = height * 0.25f

        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 350L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGestureAwait(gesture)
    }

    private suspend fun dispatchTapGesture(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 80L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGestureAwait(gesture)
    }

    private suspend fun dispatchGestureAwait(gesture: GestureDescription): Boolean =
        suspendCancellableCoroutine { cont ->
            val dispatched = dispatchGesture(
                gesture,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        if (cont.isActive) cont.resume(true)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        if (cont.isActive) cont.resume(false)
                    }
                },
                null,
            )
            if (!dispatched && cont.isActive) {
                cont.resume(false)
            }
        }

    private fun getRealScreenSize(): Pair<Float, Float> {
        val wm = windowManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            val bounds = wm.currentWindowMetrics.bounds
            return bounds.width().toFloat() to bounds.height().toFloat()
        }
        val metrics = resources.displayMetrics
        return metrics.widthPixels.toFloat() to metrics.heightPixels.toFloat()
    }

    // --- Multimodal Vision Fallback (API 30+) ---

    private suspend fun captureScreenshotBase64(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null

        val rawBitmap = suspendCancellableCoroutine<Bitmap?> { cont ->
            try {
                takeScreenshot(
                    Display.DEFAULT_DISPLAY,
                    mainExecutor,
                    object : TakeScreenshotCallback {
                        override fun onSuccess(screenshot: ScreenshotResult) {
                            try {
                                val hwBitmap = Bitmap.wrapHardwareBuffer(
                                    screenshot.hardwareBuffer,
                                    screenshot.colorSpace,
                                )
                                val softwareCopy = hwBitmap?.copy(Bitmap.Config.ARGB_8888, false)
                                hwBitmap?.recycle()
                                screenshot.hardwareBuffer.close()
                                if (cont.isActive) cont.resume(softwareCopy)
                            } catch (_: Exception) {
                                if (cont.isActive) cont.resume(null)
                            }
                        }

                        override fun onFailure(errorCode: Int) {
                            if (cont.isActive) cont.resume(null)
                        }
                    },
                )
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        } ?: return null

        return withContext(Dispatchers.Default) {
            try {
                val scaled = if (rawBitmap.width > SCREENSHOT_MAX_WIDTH) {
                    val ratio = SCREENSHOT_MAX_WIDTH.toFloat() / rawBitmap.width.toFloat()
                    val targetHeight = (rawBitmap.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(rawBitmap, SCREENSHOT_MAX_WIDTH, targetHeight, true)
                } else {
                    rawBitmap
                }
                val stream = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 70, stream)
                if (scaled !== rawBitmap) scaled.recycle()
                rawBitmap.recycle()
                Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
            } catch (_: Exception) {
                rawBitmap.recycle()
                null
            }
        }
    }

    // --- Floating Control Overlay (TYPE_ACCESSIBILITY_OVERLAY) ---

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics,
    ).toInt()

    private fun showOverlay() {
        val wm = windowManager ?: return
        if (overlayRoot != null) return

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EE131A26"))
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.parseColor("#FF1E293B"))
            }
            elevation = dp(8).toFloat()
        }

        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#FF00E5FF"))
            }
        }
        val dotParams = LinearLayout.LayoutParams(dp(10), dp(10)).apply {
            marginEnd = dp(10)
        }
        container.addView(dot, dotParams)

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val titleTv = TextView(this).apply {
            setTextColor(Color.parseColor("#FFF1F5F9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val stepTv = TextView(this).apply {
            setTextColor(Color.parseColor("#FF00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            setPadding(dp(8), 0, 0, 0)
            maxLines = 1
        }

        headerRow.addView(
            titleTv,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        headerRow.addView(stepTv)

        val reasonTv = TextView(this).apply {
            setTextColor(Color.parseColor("#FF94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }

        textColumn.addView(headerRow)
        textColumn.addView(reasonTv)

        val textColumnParams = LinearLayout.LayoutParams(dp(200), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(10)
        }
        container.addView(textColumn, textColumnParams)

        val stopButton = Button(this).apply {
            text = "PARAR"
            contentDescription = "Parar agente autônomo de carrinho"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            minHeight = dp(48)
            minimumHeight = dp(48)
            minWidth = dp(72)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFFF4B4B"))
                cornerRadius = dp(14).toFloat()
            }
            setOnClickListener {
                AgentStateRepository.requestStop("Parado pelo usuário via botão PARAR.")
                cancelAgentLoop(removeOverlayImmediately = true)
            }
        }
        container.addView(stopButton)

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(42)
        }

        try {
            wm.addView(container, layoutParams)
            overlayRoot = container
            overlayTitleText = titleTv
            overlayStepText = stepTv
            overlayReasonText = reasonTv
            overlayStatusDot = dot
        } catch (_: Exception) {
            overlayRoot = null
        }
    }

    private fun updateOverlayUi(
        title: String,
        step: String,
        reason: String,
        isAlert: Boolean,
    ) {
        overlayTitleText?.text = title
        overlayStepText?.text = step
        overlayReasonText?.text = reason
        val dotColor = if (isAlert) Color.parseColor("#FFFF4B4B") else Color.parseColor("#FF00E5FF")
        (overlayStatusDot?.background as? GradientDrawable)?.setColor(dotColor)
    }

    private fun removeOverlay() {
        val root = overlayRoot ?: return
        try {
            windowManager?.removeViewImmediate(root)
        } catch (_: Exception) {
            try {
                windowManager?.removeView(root)
            } catch (_: Exception) {
            }
        } finally {
            overlayRoot = null
            overlayTitleText = null
            overlayStepText = null
            overlayReasonText = null
            overlayStatusDot = null
        }
    }
}
