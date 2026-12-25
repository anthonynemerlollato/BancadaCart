package com.bancadacart.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

enum class WorkbenchTab {
    GUIA_PINAGEM,
    MATERIAIS_CARRINHO,
    VIDEO_BANCADA,
}

data class WorkbenchUiState(
    val apiKey: String = "",
    val projectDescription: String = "",
    val ownedParts: String = "",
    val selectedMarketplace: Marketplace = Marketplace.MERCADO_LIVRE,
    val attachedImageBytes: ByteArray? = null,
    val attachedImageBitmap: Bitmap? = null,
    val isListeningVoice: Boolean = false,
    val isGeneratingPlan: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val currentProject: ProjetoTecnico? = null,
    val projectHistory: List<ProjetoTecnico> = emptyList(),
    val selectedTab: WorkbenchTab = WorkbenchTab.GUIA_PINAGEM,
    val isInputExpanded: Boolean = true,
    // Video studio state (Gemini Interactions API — gemini-omni-1.2-flash)
    val videoSourceImageBytes: ByteArray? = null,
    val videoSourceImageUri: Uri? = null,
    val videoPrompt: String = "",
    val videoAspectRatio: VideoAspectRatio = VideoAspectRatio.LANDSCAPE_16_9,
    val isGeneratingVideo: Boolean = false,
    val videoStatusMessage: String = "",
    val generatedVideo: VideoGenerationResult? = null,
    val videoErrorMessage: String? = null,
) {
    val hasApiKey: Boolean get() = apiKey.isNotBlank()
}

class WorkbenchViewModel : ViewModel() {

    private val geminiClient = GeminiClient()

    private val _uiState = MutableStateFlow(WorkbenchUiState())
    val uiState: StateFlow<WorkbenchUiState> = _uiState.asStateFlow()

    fun loadPersistedData(context: Context) {
        val savedKey = AgentStateRepository.getApiKey(context)
        val history = AgentStateRepository.loadProjectHistory(context)
        _uiState.update { current ->
            current.copy(
                apiKey = savedKey,
                projectHistory = history,
                currentProject = current.currentProject ?: history.firstOrNull(),
            )
        }
    }

    fun saveApiKey(context: Context, key: String) {
        val trimmed = key.trim()
        AgentStateRepository.saveApiKey(context, trimmed)
        _uiState.update {
            it.copy(
                apiKey = trimmed,
                errorMessage = null,
                infoMessage = if (trimmed.isNotBlank()) "Chave da API Gemini salva com sucesso." else "Chave removida.",
            )
        }
    }

    fun onProjectDescriptionChanged(text: String) {
        _uiState.update { it.copy(projectDescription = text, errorMessage = null) }
    }

    fun appendVoiceTranscript(transcript: String) {
        val clean = transcript.trim()
        if (clean.isEmpty()) return
        _uiState.update { current ->
            val updated = if (current.projectDescription.isBlank()) {
                clean
            } else {
                "${current.projectDescription.trimEnd()} $clean"
            }
            current.copy(projectDescription = updated, isListeningVoice = false, errorMessage = null)
        }
    }

    fun setListeningVoice(listening: Boolean) {
        _uiState.update { it.copy(isListeningVoice = listening) }
    }

    fun onOwnedPartsChanged(text: String) {
        _uiState.update { it.copy(ownedParts = text) }
    }

    fun onMarketplaceSelected(marketplace: Marketplace) {
        _uiState.update { it.copy(selectedMarketplace = marketplace) }
    }

    fun onTabSelected(tab: WorkbenchTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setInputExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isInputExpanded = expanded) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun showTransientMessage(message: String, isError: Boolean = false) {
        _uiState.update {
            if (isError) it.copy(errorMessage = message) else it.copy(infoMessage = message)
        }
    }

    fun attachBitmap(bitmap: Bitmap?) {
        if (bitmap == null) return
        viewModelScope.launch(Dispatchers.Default) {
            val bytes = compressBitmapToJpeg(bitmap, maxDimension = 1024)
            _uiState.update {
                it.copy(
                    attachedImageBytes = bytes,
                    attachedImageBitmap = bitmap,
                    errorMessage = null,
                )
            }
        }
    }

    fun attachImageUri(context: Context, uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val decoded = decodeScaledBitmapFromUri(context, uri, maxDimension = 1024)
            if (decoded != null) {
                val bytes = compressBitmapToJpeg(decoded, maxDimension = 1024)
                _uiState.update {
                    it.copy(
                        attachedImageBytes = bytes,
                        attachedImageBitmap = decoded,
                        errorMessage = null,
                    )
                }
            } else {
                _uiState.update { it.copy(errorMessage = "Não foi possível ler a imagem selecionada.") }
            }
        }
    }

    fun removeAttachedImage() {
        _uiState.update { it.copy(attachedImageBytes = null, attachedImageBitmap = null) }
    }

    fun generateTechnicalPlan(context: Context) {
        val snapshot = _uiState.value
        if (snapshot.apiKey.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Configure sua chave da API Gemini no ícone de engrenagem antes de gerar.")
            }
            return
        }
        if (snapshot.projectDescription.isBlank() && snapshot.attachedImageBytes == null) {
            _uiState.update {
                it.copy(errorMessage = "Descreva seu projeto de eletrônica ou anexe uma foto/lista de peças.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingPlan = true,
                    errorMessage = null,
                    infoMessage = null,
                )
            }

            val result = geminiClient.generateTechnicalPlan(
                apiKey = snapshot.apiKey,
                projectDescription = snapshot.projectDescription,
                ownedParts = snapshot.ownedParts,
                marketplace = snapshot.selectedMarketplace,
                imageBytes = snapshot.attachedImageBytes,
            )

            result.fold(
                onSuccess = { project ->
                    val updatedHistory = AgentStateRepository.upsertProject(context, project)
                    _uiState.update {
                        it.copy(
                            isGeneratingPlan = false,
                            currentProject = project,
                            projectHistory = updatedHistory,
                            selectedTab = WorkbenchTab.GUIA_PINAGEM,
                            isInputExpanded = false,
                            infoMessage = "Plano técnico gerado e salvo no histórico offline.",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isGeneratingPlan = false,
                            errorMessage = error.message ?: "Falha ao consultar a API Gemini.",
                        )
                    }
                },
            )
        }
    }

    fun toggleChecklistStep(context: Context, index: Int) {
        val current = _uiState.value.currentProject ?: return
        val newChecked = current.checklistMarcados.toMutableSet().apply {
            if (contains(index)) remove(index) else add(index)
        }
        val updated = current.copy(checklistMarcados = newChecked)
        val history = AgentStateRepository.upsertProject(context, updated)
        _uiState.update { it.copy(currentProject = updated, projectHistory = history) }
    }

    fun toggleItemAlreadyOwned(context: Context, itemId: String) {
        val current = _uiState.value.currentProject ?: return
        val updatedItems = current.listaCompras.map { item ->
            if (item.id == itemId) item.copy(jaPossui = !item.jaPossui) else item
        }
        val updated = current.copy(listaCompras = updatedItems)
        val history = AgentStateRepository.upsertProject(context, updated)
        _uiState.update { it.copy(currentProject = updated, projectHistory = history) }
    }

    fun openProjectFromHistory(project: ProjetoTecnico) {
        _uiState.update {
            it.copy(
                currentProject = project,
                selectedMarketplace = project.marketplace,
                isInputExpanded = false,
                selectedTab = WorkbenchTab.GUIA_PINAGEM,
                infoMessage = "Projeto carregado do histórico offline.",
            )
        }
    }

    fun deleteProjectFromHistory(context: Context, projectId: String) {
        val updatedHistory = AgentStateRepository.deleteProject(context, projectId)
        _uiState.update { current ->
            val nextCurrent = if (current.currentProject?.id == projectId) {
                updatedHistory.firstOrNull()
            } else {
                current.currentProject
            }
            current.copy(
                projectHistory = updatedHistory,
                currentProject = nextCurrent,
            )
        }
    }

    // --- Video Studio (Animate photo into 16:9 or 9:16 video via gemini-omni-1.2-flash) ---

    fun selectVideoPhotoUri(context: Context, uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val bitmap = decodeScaledBitmapFromUri(context, uri, maxDimension = 1280)
            if (bitmap != null) {
                val bytes = compressBitmapToJpeg(bitmap, maxDimension = 1280)
                bitmap.recycle()
                _uiState.update {
                    it.copy(
                        videoSourceImageUri = uri,
                        videoSourceImageBytes = bytes,
                        videoErrorMessage = null,
                    )
                }
            } else {
                _uiState.update { it.copy(videoErrorMessage = "Falha ao carregar a foto selecionada.") }
            }
        }
    }

    fun onVideoPromptChanged(prompt: String) {
        _uiState.update { it.copy(videoPrompt = prompt, videoErrorMessage = null) }
    }

    fun onVideoAspectRatioSelected(ratio: VideoAspectRatio) {
        _uiState.update { it.copy(videoAspectRatio = ratio) }
    }

    fun generateWorkbenchVideo(context: Context) {
        val snapshot = _uiState.value
        if (snapshot.apiKey.isBlank()) {
            _uiState.update {
                it.copy(videoErrorMessage = "Configure sua chave da API Gemini no ícone de engrenagem.")
            }
            return
        }
        val bytes = snapshot.videoSourceImageBytes
        if (bytes == null || bytes.isEmpty()) {
            _uiState.update {
                it.copy(videoErrorMessage = "Selecione uma foto da bancada antes de gerar o vídeo.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingVideo = true,
                    videoErrorMessage = null,
                    videoStatusMessage = "Iniciando interação com gemini-omni-1.2-flash…",
                )
            }

            val result = geminiClient.generateWorkbenchVideo(
                apiKey = snapshot.apiKey,
                imageBytes = bytes,
                imageMimeType = "image/jpeg",
                prompt = snapshot.videoPrompt,
                aspectRatio = snapshot.videoAspectRatio,
                cacheDir = context.cacheDir,
                onStatusUpdate = { statusMsg ->
                    _uiState.update { it.copy(videoStatusMessage = statusMsg) }
                },
            )

            result.fold(
                onSuccess = { videoResult ->
                    _uiState.update {
                        it.copy(
                            isGeneratingVideo = false,
                            generatedVideo = videoResult,
                            videoStatusMessage = "Vídeo pronto (${videoResult.aspectRatio.labelPtBr}).",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isGeneratingVideo = false,
                            videoStatusMessage = "",
                            videoErrorMessage = error.message ?: "Erro ao gerar vídeo pela Interactions API.",
                        )
                    }
                },
            )
        }
    }

    private suspend fun decodeScaledBitmapFromUri(
        context: Context,
        uri: Uri,
        maxDimension: Int,
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val maxSide = maxOf(raw.width, raw.height)
            if (maxSide <= maxDimension) {
                raw
            } else {
                val scale = maxDimension.toFloat() / maxSide.toFloat()
                val targetW = (raw.width * scale).toInt().coerceAtLeast(1)
                val targetH = (raw.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
                raw.recycle()
                scaled
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun compressBitmapToJpeg(bitmap: Bitmap, maxDimension: Int): ByteArray {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        val working = if (maxSide > maxDimension) {
            val scale = maxDimension.toFloat() / maxSide.toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        working.compress(Bitmap.CompressFormat.JPEG, 82, out)
        if (working !== bitmap) working.recycle()
        return out.toByteArray()
    }
}
