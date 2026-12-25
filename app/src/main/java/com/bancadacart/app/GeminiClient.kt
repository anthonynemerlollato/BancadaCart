package com.bancadacart.app

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class GeminiClient {

    companion object {
        private const val GENERATE_CONTENT_URL =
            "[https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent](https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent)"
        private const val INTERACTIONS_BASE_URL =
            "[https://generativelanguage.googleapis.com/v1beta/interactions](https://generativelanguage.googleapis.com/v1beta/interactions)"
        private const val VIDEO_MODEL = "gemini-omni-1.2-flash"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    suspend fun generateTechnicalPlan(
        apiKey: String,
        projectDescription: String,
        ownedParts: String,
        marketplace: Marketplace,
        imageBytes: ByteArray? = null,
        imageMimeType: String = "image/jpeg",
    ): Result<ProjetoTecnico> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) {
                "Chave da API Gemini não configurada. Abra as Configurações e informe sua chave."
            }

            val systemInstruction = """
                Você é um Engenheiro Eletrônico Sênior brasileiro especializado em prototipagem embarcada (ESP32, Arduino, STM32, Raspberry Pi Pico), eletrônica de potência, bancada segura e compras de componentes em marketplaces brasileiros.
                
                REGRAS OBRIGATÓRIAS:
                1. Responda EXCLUSIVAMENTE em Português do Brasil (pt-BR) usando JSON estrito válido, sem markdown nem texto fora do JSON.
                2. O JSON deve seguir EXATAMENTE este esquema:
                {
                  "titulo_projeto": "string",
                  "resumo_executivo": "string",
                  "alertas_seguranca": ["string"],
                  "tabela_pinagem": [
                    {
                      "origem": "string",
                      "pino_origem": "string",
                      "destino": "string",
                      "pino_destino": "string",
                      "fio_cor_sugerida": "string",
                      "observacao": "string"
                    }
                  ],
                  "codigo_base": {
                    "linguagem": "cpp" | "micropython",
                    "codigo": "string"
                  },
                  "checklist_bancada": ["string"],
                  "lista_compras": [
                    {
                      "id": "string",
                      "item": "string",
                      "especificacao_exata": "string",
                      "termo_busca_otimizado": "string",
                      "quantidade": 1,
                      "preco_alvo_brl": 25.90,
                      "ja_possui": false
                    }
                  ]
                }
                3. ALERTAS DE SEGURANÇA OBRIGATÓRIOS: inclua alertas técnicos práticos cobrindo:
                   - Compatibilidade de níveis lógicos (ex.: 3.3V vs 5V em GPIOs, necessidade de divisor resistivo ou conversor bidirecional).
                   - Calibração prévia de conversores DC-DC buck/boost com multímetro ANTES de conectar o microcontrolador ou sensores.
                   - Limites de corrente dos pinos GPIO, reguladores internos e fonte externa (incluindo GND comum).
                   - Verificação de polaridade, diodo flyback para cargas indutivas e proteção contra curto-circuito.
                4. PEÇAS JÁ POSSUÍDAS: Se o usuário informar peças que já possui, inclua o item na lista_compras mas marque "ja_possui": true para esses itens e false para os demais.
                5. TERMOS DE BUSCA: Otimize "termo_busca_otimizado" para encontrar o componente exato no marketplace escolhido (${marketplace.displayName}), com preço realista em Reais (BRL) em "preco_alvo_brl".
                6. Se uma imagem for enviada (lista manuscrita, foto de componentes ou print de carrinho), interprete cada item visível e incorpore ao projeto.
                7. O "codigo_base" deve ser completo, compilável/executável e coerente com os pinos da "tabela_pinagem".
            """.trimIndent()

            val userPrompt = buildString {
                appendLine("Marketplace selecionado: ${marketplace.displayName}")
                appendLine("Descrição do projeto:")
                appendLine(projectDescription.ifBlank { "Analise a imagem anexada e monte o plano técnico completo com lista de compras." })
                if (ownedParts.isNotBlank()) {
                    appendLine()
                    appendLine("Peças que o usuário JÁ POSSUI (marcar ja_possui = true na lista_compras):")
                    appendLine(ownedParts)
                }
            }

            val userParts = JSONArray().apply {
                put(JSONObject().put("text", userPrompt))
                if (imageBytes != null && imageBytes.isNotEmpty()) {
                    put(
                        JSONObject().put(
                            "inline_data",
                            JSONObject()
                                .put("mime_type", imageMimeType)
                                .put("data", Base64.encodeToString(imageBytes, Base64.NO_WRAP)),
                        ),
                    )
                }
            }

            val payload = JSONObject().apply {
                put(
                    "system_instruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))),
                )
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", userParts),
                    ),
                )
                put(
                    "generationConfig",
                    JSONObject()
                        .put("responseMimeType", "application/json")
                        .put("temperature", 0.2),
                )
            }

            val rawResponse = executeGenerateContent(apiKey, payload)
            val jsonObj = parseStrictJsonObject(rawResponse)
            ProjetoTecnico.fromJson(jsonObj, defaultMarketplace = marketplace)
        }
    }

    suspend fun decideNextAgentAction(
        apiKey: String,
        marketplace: Marketplace,
        item: ItemCompra,
        screenNodesJson: String,
        screenshotBase64: String?,
        recentActions: List<String>,
        currentStep: Int,
        maxSteps: Int,
    ): Result<AgentAction> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "Chave da API Gemini ausente." }

            val systemInstruction = """
                Você é o cérebro de automação do BancadaCart operando dentro do aplicativo ${marketplace.displayName} via AccessibilityService no Android.
                Seu objetivo é encontrar o componente especificado e ADICIONÁ-LO AO CARRINHO com segurança.
                
                REGRAS ABSOLUTAS DE SEGURANÇA:
                - NUNCA clique em botões de pagamento, checkout ou compra direta ("pagar", "finalizar compra", "comprar agora", "confirmar pedido", "pix", "cartão", "boleto", "pay now", "checkout", "place order", "buy now").
                - Seu objetivo TERMINA assim que o item for adicionado ao carrinho ("Adicionar ao carrinho" / "Add to cart" / confirmação de item adicionado). Quando confirmar que foi adicionado, retorne {"acao": "ITEM_ADDED", "motivo": "..."}.
                
                ESTRATÉGIA DE COMPRA:
                1. Localize a barra de busca e digite exatamente o termo_busca_otimizado usando TYPE_TEXT.
                2. Nos resultados, escolha um anúncio compatível com especificacao_exata, com preço próximo ou abaixo de preco_alvo_brl e boa avaliação/vendas.
                3. Na página do produto, selecione a variação/voltagem/modelo correto se solicitado, ajuste a quantidade se necessário e clique em "Adicionar ao carrinho".
                4. Se a tela tiver pop-up/modal promocional, feche ou use BACK.
                5. Se estiver em loop repetindo a mesma ação (ver histórico das últimas 4 ações), tente SCROLL_DOWN, BACK ou outro elemento.
                6. Use CLICK_NODE ou TYPE_TEXT quando houver nós válidos na árvore JSON. Quando receber uma captura de tela (fallback visual por WebView/Canvas fechado), use TAP_NORM com coordenadas normalizadas x e y entre 0 e 1000.
                
                FORMATO DE SAÍDA (JSON estrito em pt-BR — APENAS UMA ação por passo):
                - {"acao": "CLICK_NODE", "node_id": 12, "motivo": "Abrir barra de pesquisa"}
                - {"acao": "TAP_NORM", "x": 500, "y": 140, "motivo": "Tocar na barra de busca via visão"}
                - {"acao": "TYPE_TEXT", "node_id": 12, "texto": "ESP32 C3 SuperMini", "motivo": "Pesquisar componente"}
                - {"acao": "SCROLL_DOWN", "motivo": "Ver mais resultados"}
                - {"acao": "BACK", "motivo": "Fechar pop-up"}
                - {"acao": "ITEM_ADDED", "motivo": "Componente adicionado ao carrinho com sucesso"}
                - {"acao": "ERROR", "motivo": "Motivo claro da falha"}
            """.trimIndent()

            val promptText = buildString {
                appendLine("Passo atual: $currentStep de $maxSteps")
                appendLine("Marketplace: ${marketplace.displayName}")
                appendLine("Item alvo:")
                appendLine("- Nome: ${item.item}")
                appendLine("- Especificação exata: ${item.especificacaoExata}")
                appendLine("- Termo de busca otimizado: ${item.termoBuscaOtimizado}")
                appendLine("- Quantidade desejada: ${item.quantidade}")
                appendLine("- Preço alvo (BRL): R$ ${String.format("%.2f", item.precoAlvoBrl)}")
                appendLine()
                appendLine("Últimas ações executadas (evite repetir em loop):")
                if (recentActions.isEmpty()) {
                    appendLine("- Nenhuma ação anterior neste item.")
                } else {
                    recentActions.takeLast(4).forEachIndexed { idx, act ->
                        appendLine("${idx + 1}. $act")
                    }
                }
                appendLine()
                if (screenshotBase64 != null) {
                    appendLine("MODO FALLBACK VISUAL ATIVO (árvore de acessibilidade insuficiente). Use TAP_NORM (x: 0..1000, y: 0..1000) baseado na imagem anexada.")
                    appendLine("Nós parciais encontrados: $screenNodesJson")
                } else {
                    appendLine("Árvore de acessibilidade compacta da tela atual:")
                    appendLine(screenNodesJson)
                }
            }

            val userParts = JSONArray().apply {
                put(JSONObject().put("text", promptText))
                if (screenshotBase64 != null) {
                    put(
                        JSONObject().put(
                            "inline_data",
                            JSONObject()
                                .put("mime_type", "image/jpeg")
                                .put("data", screenshotBase64),
                        ),
                    )
                }
            }

            val payload = JSONObject().apply {
                put(
                    "system_instruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))),
                )
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", userParts),
                    ),
                )
                put(
                    "generationConfig",
                    JSONObject()
                        .put("responseMimeType", "application/json")
                        .put("temperature", 0.1),
                )
            }

            val rawResponse = executeGenerateContent(apiKey, payload)
            val jsonObj = parseStrictJsonObject(rawResponse)
            AgentAction.fromJson(jsonObj)
        }
    }

    suspend fun generateWorkbenchVideo(
        apiKey: String,
        imageBytes: ByteArray,
        imageMimeType: String,
        prompt: String,
        aspectRatio: VideoAspectRatio,
        cacheDir: File,
        onStatusUpdate: (String) -> Unit,
    ): Result<VideoGenerationResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) {
                "Chave da API Gemini não configurada. Abra as Configurações e informe sua chave."
            }
            require(imageBytes.isNotEmpty()) {
                "Selecione uma foto da bancada antes de gerar o vídeo."
            }

            onStatusUpdate("Enviando foto para o modelo $VIDEO_MODEL (${aspectRatio.apiValue})…")

            val inputArray = JSONArray().apply {
                put(
                    JSONObject()
                        .put("type", "text")
                        .put(
                            "text",
                            prompt.ifBlank {
                                "Animar suavemente esta foto de bancada eletrônica com movimento cinematográfico de câmera e LEDs sutis."
                            },
                        ),
                )
                put(
                    JSONObject()
                        .put("type", "image")
                        .put("mime_type", imageMimeType)
                        .put("data", Base64.encodeToString(imageBytes, Base64.NO_WRAP)),
                )
            }

            val payload = JSONObject().apply {
                put("model", VIDEO_MODEL)
                put("input", inputArray)
                put("response_modalities", JSONArray().put("video"))
                put(
                    "generation_config",
                    JSONObject().put(
                        "video_config",
                        JSONObject().put("aspect_ratio", aspectRatio.apiValue),
                    ),
                )
                put("background", true)
            }

            val createRequest = Request.Builder()
                .url(INTERACTIONS_BASE_URL)
                .addHeader("x-goog-api-key", apiKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            val initialJson = executeJsonRequest(createRequest)
            val interactionId = initialJson.optString("id", "").ifBlank {
                initialJson.optString("name", "").substringAfterLast("/")
            }
            var finalJson = initialJson
            var status = initialJson.optString("status", "").lowercase()

            if (extractVideoOutput(finalJson) == null && interactionId.isNotBlank()) {
                var attempts = 0
                val maxPolls = 45
                while (attempts < maxPolls && status != "completed" && status != "failed" && status != "cancelled") {
                    attempts++
                    onStatusUpdate("Renderizando vídeo (${aspectRatio.apiValue})… tentativa $attempts/$maxPolls")
                    delay(4000L)

                    val pollRequest = Request.Builder()
                        .url("$INTERACTIONS_BASE_URL/$interactionId")
                        .addHeader("x-goog-api-key", apiKey)
                        .get()
                        .build()

                    finalJson = executeJsonRequest(pollRequest)
                    status = finalJson.optString("status", "").lowercase()
                    if (extractVideoOutput(finalJson) != null) break
                }
            }

            if (status == "failed" || status == "cancelled") {
                val errMsg = finalJson.optJSONObject("error")?.optString("message")
                    ?: "A geração do vídeo foi interrompida pela API (status: $status)."
                throw IOException(errMsg)
            }

            val videoOutput = extractVideoOutput(finalJson)
                ?: throw IOException("A API concluiu a interação, mas nenhum arquivo de vídeo foi retornado.")

            onStatusUpdate("Salvando vídeo localmente para reprodução…")
            val outputFile = File(cacheDir, "bancada_video_${System.currentTimeMillis()}.mp4")
            when {
                !videoOutput.base64Data.isNullOrBlank() -> {
                    val decoded = Base64.decode(videoOutput.base64Data, Base64.DEFAULT)
                    outputFile.writeBytes(decoded)
                }
                !videoOutput.uri.isNullOrBlank() -> {
                    downloadBinaryToFile(videoOutput.uri, apiKey, outputFile)
                }
                else -> throw IOException("Saída de vídeo sem dados ou URI válida.")
            }

            VideoGenerationResult(
                localFilePath = outputFile.absolutePath,
                mimeType = videoOutput.mimeType,
                aspectRatio = aspectRatio,
            )
        }
    }

    private data class ExtractedVideoOutput(
        val base64Data: String?,
        val uri: String?,
        val mimeType: String,
    )

    private fun extractVideoOutput(json: JSONObject): ExtractedVideoOutput? {
        val outputs = json.optJSONArray("outputs") ?: return null
        for (i in 0 until outputs.length()) {
            val item = outputs.optJSONObject(i) ?: continue
            val type = item.optString("type", "").lowercase()
            val mime = item.optString("mime_type", "video/mp4")
            if (type == "video" || mime.startsWith("video/")) {
                val data = item.optString("data", "").ifBlank { null }
                val uri = item.optString("uri", "").ifBlank {
                    item.optString("url", "").ifBlank { null }
                }
                if (data != null || uri != null) {
                    return ExtractedVideoOutput(data, uri, mime)
                }
            }
        }
        return null
    }

    private fun downloadBinaryToFile(url: String, apiKey: String, destination: File) {
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Falha ao baixar o vídeo gerado (HTTP ${response.code}).")
            }
            val bytes = response.body?.bytes()
                ?: throw IOException("Corpo vazio ao baixar o vídeo gerado.")
            destination.writeBytes(bytes)
        }
    }

    private fun executeGenerateContent(apiKey: String, payload: JSONObject): String {
        val request = Request.Builder()
            .url("$GENERATE_CONTENT_URL?key=$apiKey")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val root = executeJsonRequest(request)
        val candidates = root.optJSONArray("candidates")
            ?: throw IOException("Resposta da API Gemini sem candidatos.")
        val firstCandidate = candidates.optJSONObject(0)
            ?: throw IOException("Nenhum candidato retornado pelo Gemini.")
        val parts = firstCandidate.optJSONObject("content")?.optJSONArray("parts")
            ?: throw IOException("Conteúdo vazio na resposta do Gemini.")

        val combinedText = buildString {
            for (i in 0 until parts.length()) {
                val partText = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                if (partText.isNotEmpty()) append(partText)
            }
        }.trim()

        if (combinedText.isBlank()) {
            throw IOException("O Gemini retornou uma resposta de texto vazia.")
        }
        return combinedText
    }

    private fun executeJsonRequest(request: Request): JSONObject {
        httpClient.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiError = try {
                    JSONObject(bodyString).optJSONObject("error")?.optString("message")
                } catch (_: Exception) {
                    null
                }
                val friendly = apiError ?: "Erro HTTP ${response.code} na chamada à API Gemini."
                throw IOException(friendly)
            }
            return JSONObject(bodyString)
        }
    }

    private fun parseStrictJsonObject(rawText: String): JSONObject {
        val fence = "\u0060\u0060\u0060"
        val cleaned = rawText
            .trim()
            .removePrefix("${fence}json")
            .removePrefix(fence)
            .removeSuffix(fence)
            .trim()

        return try {
            JSONObject(cleaned)
        } catch (_: Exception) {
            val start = cleaned.indexOf('{')
            val end = cleaned.lastIndexOf('}')
            if (start >= 0 && end > start) {
                JSONObject(cleaned.substring(start, end + 1))
            } else {
                throw IOException("Resposta fora do padrão JSON esperado pelo BancadaCart.")
            }
        }
    }
}
