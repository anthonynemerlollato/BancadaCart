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
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"
        private const val INTERACTIONS_BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/interactions"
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
                3. ALERTAS DE SEGURANÇA OBRIGATÓRIOS: inclua
