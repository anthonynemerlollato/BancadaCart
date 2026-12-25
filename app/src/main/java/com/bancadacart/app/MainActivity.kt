package com.bancadacart.app

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.BancadaCartTheme
import com.example.ui.theme.WorkbenchBg
import com.example.ui.theme.WorkbenchBorder
import com.example.ui.theme.WorkbenchCyan
import com.example.ui.theme.WorkbenchSurface
import com.example.ui.theme.WorkbenchTextPrimary
import com.example.ui.theme.WorkbenchTextSecondary
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: WorkbenchViewModel by viewModels()
    private var speechRecognizer: SpeechRecognizer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        viewModel.loadPersistedData(this)

        setContent {
            BancadaCartTheme {
                BancadaCartScreen(
                    viewModel = viewModel,
                    onStartVoiceRecognition = { startPortugueseVoiceRecognition() },
                    onStopVoiceRecognition = { stopVoiceRecognition() },
                    onOpenAccessibilitySettings = { openAccessibilitySettings() },
                    onLaunchCartAgent = { items, marketplace ->
                        launchAutonomousCartAgent(items, marketplace)
                    },
                )
            }
        }
    }

    override fun onDestroy() {
        stopVoiceRecognition()
        super.onDestroy()
    }

    private fun startPortugueseVoiceRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            viewModel.showTransientMessage(
                "Reconhecimento de voz não disponível neste dispositivo.",
                isError = true,
            )
            return
        }

        stopVoiceRecognition()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    viewModel.setListeningVoice(true)
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    viewModel.setListeningVoice(false)
                }

                override fun onError(error: Int) {
                    viewModel.setListeningVoice(false)
                    if (error != SpeechRecognizer.ERROR_CLIENT) {
                        viewModel.showTransientMessage(
                            "Não foi possível captar a voz (código $error). Tente novamente.",
                            isError = true,
                        )
                    }
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull().orEmpty()
                    if (best.isNotBlank()) {
                        viewModel.appendVoiceTranscript(best)
                    } else {
                        viewModel.setListeningVoice(false)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            },
        )

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Descreva seu projeto de eletrônica…")
        }
        viewModel.setListeningVoice(true)
        recognizer.startListening(intent)
    }

    private fun stopVoiceRecognition() {
        speechRecognizer?.run {
            try {
                stopListening()
                cancel()
                destroy()
            } catch (_: Exception) {
            }
        }
        speechRecognizer = null
        viewModel.setListeningVoice(false)
    }

    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun launchAutonomousCartAgent(
        items: List<ItemCompra>,
        marketplace: Marketplace,
    ) {
        if (!isCartAgentAccessibilityEnabled(this)) {
            viewModel.showTransientMessage(
                getString(R.string.msg_enable_accessibility_first),
                isError = true,
            )
            openAccessibilitySettings()
            return
        }

        if (AgentStateRepository.getApiKey(this).isBlank()) {
            viewModel.showTransientMessage(
                getString(R.string.msg_configure_api_key),
                isError = true,
            )
            return
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(marketplace.packageName)
        if (launchIntent == null) {
            viewModel.showTransientMessage(
                getString(R.string.msg_marketplace_not_installed, marketplace.displayName),
                isError = true,
            )
            return
        }

        AgentStateRepository.startQueue(items = items, marketplace = marketplace)
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(launchIntent)
    }
}

fun isCartAgentAccessibilityEnabled(context: Context): Boolean {
    if (AgentStateRepository.serviceConnected.value) return true

    val expectedComponent = ComponentName(context, CartAgentAccessibilityService::class.java)
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    val enabledList = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    if (enabledList != null) {
        for (info in enabledList) {
            val svcInfo = info.resolveInfo?.serviceInfo ?: continue
            if (svcInfo.packageName == expectedComponent.packageName &&
                svcInfo.name == expectedComponent.className
            ) {
                return true
            }
        }
    }

    val enabledServicesSetting = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ).orEmpty()

    return enabledServicesSetting.contains(expectedComponent.flattenToString(), ignoreCase = true) ||
        enabledServicesSetting.contains(expectedComponent.flattenToShortString(), ignoreCase = true)
}

@Composable
private fun BancadaCartScreen(
    viewModel: WorkbenchViewModel,
    onStartVoiceRecognition: () -> Unit,
    onStopVoiceRecognition: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onLaunchCartAgent: (List<ItemCompra>, Marketplace) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val agentState by AgentStateRepository.state.collectAsStateWithLifecycle()
    val serviceConnected by AgentStateRepository.serviceConnected.collectAsStateWithLifecycle()

    var isAccessibilityEnabled by remember {
        mutableStateOf(isCartAgentAccessibilityEnabled(context))
    }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Refresh real-time AccessibilityService status whenever user resumes the app
    DisposableEffect(lifecycleOwner, serviceConnected) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = isCartAgentAccessibilityEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        isAccessibilityEnabled = isCartAgentAccessibilityEnabled(context)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.infoMessage) {
        val msg = uiState.infoMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessages()
    }

    // Runtime RECORD_AUDIO permission launcher for native pt-BR SpeechRecognizer
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStartVoiceRecognition()
        } else {
            viewModel.showTransientMessage(
                "Permissão de microfone negada. Habilite para ditar projetos por voz.",
                isError = true,
            )
        }
    }

    // Camera snapshot launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
    ) { bitmap ->
        if (bitmap != null) {
            viewModel.attachBitmap(bitmap)
        }
    }

    // Zero-permission Android Photo Picker for project input gallery
    val projectGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.attachImageUri(context, uri)
        }
    }

    // Zero-permission Android Photo Picker for Video Studio
    val videoPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.selectVideoPhotoUri(context, uri)
        }
    }

    Scaffold(
        containerColor = WorkbenchBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(WorkbenchBg)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") {
                    WorkbenchTopHeader(
                        hasApiKey = uiState.hasApiKey,
                        historyCount = uiState.projectHistory.size,
                        onOpenHistory = { showHistoryDialog = true },
                        onOpenSettings = { showSettingsDialog = true },
                    )
                }

                item(key = "accessibility_card") {
                    AccessibilityStatusCard(
                        isAccessibilityEnabled = isAccessibilityEnabled,
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    )
                }

                if (uiState.errorMessage != null) {
                    item(key = "error_banner") {
                        ErrorBanner(
                            message = uiState.errorMessage!!,
                            onDismiss = { viewModel.clearMessages() },
                        )
                    }
                }

                item(key = "project_input") {
                    ProjectInputCard(
                        uiState = uiState,
                        onToggleExpand = { viewModel.setInputExpanded(!uiState.isInputExpanded) },
                        onDescriptionChange = viewModel::onProjectDescriptionChanged,
                        onOwnedPartsChange = viewModel::onOwnedPartsChanged,
                        onMarketplaceSelected = viewModel::onMarketplaceSelected,
                        onVoiceClick = {
                            if (uiState.isListeningVoice) {
                                onStopVoiceRecognition()
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    onStartVoiceRecognition()
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        onCameraClick = { cameraLauncher.launch(null) },
                        onGalleryClick = {
                            projectGalleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onRemoveImage = viewModel::removeAttachedImage,
                        onGenerateClick = { viewModel.generateTechnicalPlan(context) },
                    )
                }

                item(key = "result_tabs_bar") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WorkbenchSurface,
                        border = BorderStroke(1.dp, WorkbenchBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val tabs = listOf(
                            WorkbenchTab.GUIA_PINAGEM to stringResource(R.string.tab_guide_pinout),
                            WorkbenchTab.MATERIAIS_CARRINHO to stringResource(R.string.tab_materials_cart),
                            WorkbenchTab.VIDEO_BANCADA to stringResource(R.string.tab_video_studio),
                        )
                        val selectedIndex = tabs.indexOfFirst { it.first == uiState.selectedTab }.coerceAtLeast(0)

                        TabRow(
                            selectedTabIndex = selectedIndex,
                            containerColor = WorkbenchSurface,
                            contentColor = WorkbenchCyan,
                            indicator = { tabPositions ->
                                if (selectedIndex < tabPositions.size) {
                                    TabRowDefaults.SecondaryIndicator(
                                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                                        height = 2.5.dp,
                                        color = WorkbenchCyan,
                                    )
                                }
                            },
                            divider = {},
                        ) {
                            tabs.forEach { (tab, label) ->
                                val isSelected = uiState.selectedTab == tab
                                Tab(
                                    selected = isSelected,
                                    onClick = { viewModel.onTabSelected(tab) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("tab_${tab.name.lowercase()}"),
                                    text = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) WorkbenchCyan else WorkbenchTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }

                item(key = "tab_content_${uiState.selectedTab.name}") {
                    when (uiState.selectedTab) {
                        WorkbenchTab.GUIA_PINAGEM -> {
                            GuideAndPinoutTab(
                                project = uiState.currentProject,
                                onCopyCode = { code ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("BancadaCart Código", code))
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(context.getString(R.string.msg_code_copied))
                                    }
                                },
                                onToggleChecklist = { idx -> viewModel.toggleChecklistStep(context, idx) },
                            )
                        }

                        WorkbenchTab.MATERIAIS_CARRINHO -> {
                            MaterialsAndCartTab(
                                project = uiState.currentProject,
                                selectedMarketplace = uiState.selectedMarketplace,
                                agentState = agentState,
                                onToggleOwned = { itemId -> viewModel.toggleItemAlreadyOwned(context, itemId) },
                                onStartCartAgent = {
                                    val itemsToBuy = uiState.currentProject?.itensParaComprar.orEmpty()
                                    if (itemsToBuy.isEmpty()) {
                                        viewModel.showTransientMessage(
                                            context.getString(R.string.msg_all_items_owned),
                                            isError = true,
                                        )
                                    } else {
                                        onLaunchCartAgent(itemsToBuy, uiState.selectedMarketplace)
                                    }
                                },
                                onStopCartAgent = {
                                    AgentStateRepository.requestStop("Parado pelo usuário na tela do BancadaCart.")
                                },
                            )
                        }

                        WorkbenchTab.VIDEO_BANCADA -> {
                            WorkbenchVideoStudioTab(
                                uiState = uiState,
                                onPickPhotoClick = {
                                    videoPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                onPromptChanged = viewModel::onVideoPromptChanged,
                                onAspectRatioSelected = viewModel::onVideoAspectRatioSelected,
                                onGenerateVideoClick = { viewModel.generateWorkbenchVideo(context) },
                            )
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (showSettingsDialog) {
        ApiKeySettingsDialog(
            currentKey = uiState.apiKey,
            onDismiss = { showSettingsDialog = false },
            onSave = { newKey ->
                viewModel.saveApiKey(context, newKey)
                showSettingsDialog = false
            },
        )
    }

    if (showHistoryDialog) {
        ProjectHistoryDialog(
            history = uiState.projectHistory,
            onSelect = { project ->
                viewModel.openProjectFromHistory(project)
                showHistoryDialog = false
            },
            onDelete = { id -> viewModel.deleteProjectFromHistory(context, id) },
            onDismiss = { showHistoryDialog = false },
        )
    }
}
