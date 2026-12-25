package com.bancadacart.app

import android.content.Context
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray

object AgentStateRepository {

    private const val PREFS_NAME = "bancadacart_prefs"
    private const val KEY_GEMINI_API_KEY = "gemini_api_key"
    private const val KEY_PROJECT_HISTORY_JSON = "project_history_json"
    private const val MAX_HISTORY_ITEMS = 25
    private const val MAX_EVENT_LOG = 30

    private val _state = MutableStateFlow(AgentRuntimeState())
    val state: StateFlow<AgentRuntimeState> = _state.asStateFlow()

    private val _serviceConnected = MutableStateFlow(false)
    val serviceConnected: StateFlow<Boolean> = _serviceConnected.asStateFlow()

    private val _startSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val startSignal: SharedFlow<Unit> = _startSignal.asSharedFlow()

    private val _stopSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val stopSignal: SharedFlow<Unit> = _stopSignal.asSharedFlow()

    fun setServiceConnected(connected: Boolean) {
        _serviceConnected.value = connected
    }

    fun startQueue(
        items: List<ItemCompra>,
        marketplace: Marketplace,
    ) {
        if (items.isEmpty()) return
        _state.value = AgentRuntimeState(
            status = AgentRunStatus.STARTING,
            marketplace = marketplace,
            queue = items,
            currentIndex = 0,
            currentStep = 0,
            lastReason = "Abrindo ${marketplace.displayName}…",
            addedItemsCount = 0,
            skippedItemsCount = 0,
            safetyBlockedTerm = null,
            eventLog = listOf("Fila iniciada (${items.size} itens) em ${marketplace.displayName}"),
        )
        _startSignal.tryEmit(Unit)
    }

    fun requestStop(reason: String = "Interrompido pelo usuário.") {
        _state.update { current ->
            current.copy(
                status = AgentRunStatus.STOPPED,
                lastReason = reason,
                eventLog = (current.eventLog + reason).takeLast(MAX_EVENT_LOG),
            )
        }
        _stopSignal.tryEmit(Unit)
    }

    fun updateRunningStep(
        itemIndex: Int,
        step: Int,
        reason: String,
    ) {
        _state.update { current ->
            current.copy(
                status = AgentRunStatus.RUNNING,
                currentIndex = itemIndex,
                currentStep = step,
                lastReason = reason,
                eventLog = (current.eventLog + reason).takeLast(MAX_EVENT_LOG),
            )
        }
    }

    fun recordItemAdded(itemIndex: Int, reason: String) {
        _state.update { current ->
            current.copy(
                status = AgentRunStatus.RUNNING,
                currentIndex = itemIndex,
                addedItemsCount = current.addedItemsCount + 1,
                lastReason = reason,
                eventLog = (current.eventLog + "✓ $reason").takeLast(MAX_EVENT_LOG),
            )
        }
    }

    fun recordItemSkipped(itemIndex: Int, reason: String) {
        _state.update { current ->
            current.copy(
                status = AgentRunStatus.RUNNING,
                currentIndex = itemIndex,
                skippedItemsCount = current.skippedItemsCount + 1,
                lastReason = reason,
                eventLog = (current.eventLog + "⚠ $reason").takeLast(MAX_EVENT_LOG),
            )
        }
    }

    fun markSafetyBlocked(forbiddenTerm: String, details: String) {
        val message = "TRAVA DE SEGURANÇA: bloqueado termo '$forbiddenTerm'. $details"
        _state.update { current ->
            current.copy(
                status = AgentRunStatus.BLOCKED_SAFETY,
                safetyBlockedTerm = forbiddenTerm,
                lastReason = message,
                eventLog = (current.eventLog + "🛑 $message").takeLast(MAX_EVENT_LOG),
            )
        }
    }

    fun markCompleted(summary: String) {
        _state.update { current ->
            current.copy(
                status = AgentRunStatus.COMPLETED,
                lastReason = summary,
                eventLog = (current.eventLog + "✔ $summary").takeLast(MAX_EVENT_LOG),
            )
        }
    }

    fun markError(errorMessage: String) {
        _state.update { current ->
            current.copy(
                status = AgentRunStatus.ERROR,
                lastReason = errorMessage,
                eventLog = (current.eventLog + "✖ $errorMessage").takeLast(MAX_EVENT_LOG),
            )
        }
    }

    // --- SharedPreferences Persistence (API Key + Offline History) ---

    fun getApiKey(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_GEMINI_API_KEY, "")?.trim().orEmpty()
    }

    fun saveApiKey(context: Context, apiKey: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_GEMINI_API_KEY, apiKey.trim()).apply()
    }

    fun loadProjectHistory(context: Context): List<ProjetoTecnico> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PROJECT_HISTORY_JSON, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    array.optJSONObject(i)?.let { add(ProjetoTecnico.fromJson(it)) }
                }
            }.sortedByDescending { it.criadoEmMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveProjectHistory(context: Context, projects: List<ProjetoTecnico>) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val array = JSONArray()
        projects
            .sortedByDescending { it.criadoEmMs }
            .take(MAX_HISTORY_ITEMS)
            .forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_PROJECT_HISTORY_JSON, array.toString()).apply()
    }

    fun upsertProject(context: Context, project: ProjetoTecnico): List<ProjetoTecnico> {
        val existing = loadProjectHistory(context).filterNot { it.id == project.id }
        val updated = (listOf(project) + existing).take(MAX_HISTORY_ITEMS)
        saveProjectHistory(context, updated)
        return updated
    }

    fun deleteProject(context: Context, projectId: String): List<ProjetoTecnico> {
        val updated = loadProjectHistory(context).filterNot { it.id == projectId }
        saveProjectHistory(context, updated)
        return updated
    }
}
