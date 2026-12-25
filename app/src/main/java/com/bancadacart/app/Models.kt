package com.bancadacart.app

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class Marketplace(
    val displayName: String,
    val packageName: String,
    val shortBadge: String,
) {
    ALIEXPRESS("AliExpress", "com.alibaba.aliexpresshd", "ALI"),
    MERCADO_LIVRE("Mercado Livre", "com.mercadolibre", "ML"),
    SHOPEE("Shopee", "com.shopee.br", "SHP"),
    AMAZON_BR("Amazon BR", "com.amazon.mShop.android.shopping", "AMZ");

    companion object {
        fun fromName(name: String?): Marketplace {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MERCADO_LIVRE
        }
    }
}

data class PinagemRow(
    val origem: String,
    val pinoOrigem: String,
    val destino: String,
    val pinoDestino: String,
    val fioCorSugerida: String,
    val observacao: String,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("origem", origem)
        put("pino_origem", pinoOrigem)
        put("destino", destino)
        put("pino_destino", pinoDestino)
        put("fio_cor_sugerida", fioCorSugerida)
        put("observacao", observacao)
    }

    companion object {
        fun fromJson(obj: JSONObject): PinagemRow = PinagemRow(
            origem = obj.optString("origem", "").trim(),
            pinoOrigem = obj.optString("pino_origem", "").trim(),
            destino = obj.optString("destino", "").trim(),
            pinoDestino = obj.optString("pino_destino", "").trim(),
            fioCorSugerida = obj.optString("fio_cor_sugerida", "Preto").trim(),
            observacao = obj.optString("observacao", "").trim(),
        )
    }
}

data class CodigoBase(
    val linguagem: String,
    val codigo: String,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("linguagem", linguagem)
        put("codigo", codigo)
    }

    companion object {
        fun fromJson(obj: JSONObject?): CodigoBase {
            if (obj == null) return CodigoBase("cpp", "// Código base não fornecido.")
            val rawLang = obj.optString("linguagem", "cpp").lowercase().trim()
            val normalizedLang = if (rawLang.contains("python")) "micropython" else "cpp"
            return CodigoBase(
                linguagem = normalizedLang,
                codigo = obj.optString("codigo", ""),
            )
        }
    }
}

data class ItemCompra(
    val id: String,
    val item: String,
    val especificacaoExata: String,
    val termoBuscaOtimizado: String,
    val quantidade: Int,
    val precoAlvoBrl: Double,
    val jaPossui: Boolean,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("item", item)
        put("especificacao_exata", especificacaoExata)
        put("termo_busca_otimizado", termoBuscaOtimizado)
        put("quantidade", quantidade)
        put("preco_alvo_brl", precoAlvoBrl)
        put("ja_possui", jaPossui)
    }

    companion object {
        fun fromJson(obj: JSONObject, fallbackIndex: Int): ItemCompra = ItemCompra(
            id = obj.optString("id", "").ifBlank { "item_${fallbackIndex + 1}" },
            item = obj.optString("item", "Componente ${fallbackIndex + 1}").trim(),
            especificacaoExata = obj.optString("especificacao_exata", "").trim(),
            termoBuscaOtimizado = obj.optString("termo_busca_otimizado", obj.optString("item", "")).trim(),
            quantidade = obj.optInt("quantidade", 1).coerceAtLeast(1),
            precoAlvoBrl = obj.optDouble("preco_alvo_brl", 0.0).coerceAtLeast(0.0),
            jaPossui = obj.optBoolean("ja_possui", false),
        )
    }
}

data class ProjetoTecnico(
    val id: String = UUID.randomUUID().toString(),
    val criadoEmMs: Long = System.currentTimeMillis(),
    val marketplace: Marketplace = Marketplace.MERCADO_LIVRE,
    val tituloProjeto: String,
    val resumoExecutivo: String,
    val alertasSeguranca: List<String>,
    val tabelaPinagem: List<PinagemRow>,
    val codigoBase: CodigoBase,
    val checklistBancada: List<String>,
    val checklistMarcados: Set<Int> = emptySet(),
    val listaCompras: List<ItemCompra>,
) {
    val totalEstimadoBrl: Double
        get() = listaCompras.filterNot { it.jaPossui }.sumOf { it.precoAlvoBrl * it.quantidade }

    val itensParaComprar: List<ItemCompra>
        get() = listaCompras.filterNot { it.jaPossui }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("criado_em_ms", criadoEmMs)
        put("marketplace", marketplace.name)
        put("titulo_projeto", tituloProjeto)
        put("resumo_executivo", resumoExecutivo)
        put("alertas_seguranca", JSONArray(alertasSeguranca))
        put("tabela_pinagem", JSONArray().apply { tabelaPinagem.forEach { put(it.toJson()) } })
        put("codigo_base", codigoBase.toJson())
        put("checklist_bancada", JSONArray(checklistBancada))
        put("checklist_marcados", JSONArray(checklistMarcados.toList()))
        put("lista_compras", JSONArray().apply { listaCompras.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(
            obj: JSONObject,
            defaultMarketplace: Marketplace = Marketplace.MERCADO_LIVRE,
        ): ProjetoTecnico {
            val alertsArray = obj.optJSONArray("alertas_seguranca")
            val alertas = buildList {
                if (alertsArray != null) {
                    for (i in 0 until alertsArray.length()) {
                        val value = alertsArray.optString(i, "").trim()
                        if (value.isNotEmpty()) add(value)
                    }
                }
            }

            val pinArray = obj.optJSONArray("tabela_pinagem")
            val pinagem = buildList {
                if (pinArray != null) {
                    for (i in 0 until pinArray.length()) {
                        pinArray.optJSONObject(i)?.let { add(PinagemRow.fromJson(it)) }
                    }
                }
            }

            val checklistArray = obj.optJSONArray("checklist_bancada")
            val checklist = buildList {
                if (checklistArray != null) {
                    for (i in 0 until checklistArray.length()) {
                        val step = checklistArray.optString(i, "").trim()
                        if (step.isNotEmpty()) add(step)
                    }
                }
            }

            val checkedArray = obj.optJSONArray("checklist_marcados")
            val checkedSet = buildSet {
                if (checkedArray != null) {
                    for (i in 0 until checkedArray.length()) {
                        add(checkedArray.optInt(i))
                    }
                }
            }

            val comprasArray = obj.optJSONArray("lista_compras")
            val compras = buildList {
                if (comprasArray != null) {
                    for (i in 0 until comprasArray.length()) {
                        comprasArray.optJSONObject(i)?.let { add(ItemCompra.fromJson(it, i)) }
                    }
                }
            }

            return ProjetoTecnico(
                id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                criadoEmMs = obj.optLong("criado_em_ms", System.currentTimeMillis()),
                marketplace = if (obj.has("marketplace")) {
                    Marketplace.fromName(obj.optString("marketplace"))
                } else {
                    defaultMarketplace
                },
                tituloProjeto = obj.optString("titulo_projeto", "Projeto de Eletrônica").trim(),
                resumoExecutivo = obj.optString("resumo_executivo", "").trim(),
                alertasSeguranca = alertas,
                tabelaPinagem = pinagem,
                codigoBase = CodigoBase.fromJson(obj.optJSONObject("codigo_base")),
                checklistBancada = checklist,
                checklistMarcados = checkedSet,
                listaCompras = compras,
            )
        }
    }
}

data class ScreenNodeInfo(
    val id: Int,
    val text: String,
    val desc: String,
    val cls: String,
    val clickable: Boolean,
    val editable: Boolean,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    fun toCompactJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("text", text)
        put("desc", desc)
        put("cls", cls)
        put("clickable", clickable)
        put("editable", editable)
        put("bounds", JSONArray().apply {
            put(left)
            put(top)
            put(right)
            put(bottom)
        })
    }
}

enum class AgentActionType {
    CLICK_NODE,
    TAP_NORM,
    TYPE_TEXT,
    SCROLL_DOWN,
    BACK,
    ITEM_ADDED,
    ERROR;

    companion object {
        fun fromWire(value: String?): AgentActionType {
            return entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: ERROR
        }
    }
}

data class AgentAction(
    val acao: AgentActionType,
    val nodeId: Int? = null,
    val x: Int? = null,
    val y: Int? = null,
    val texto: String? = null,
    val motivo: String = "",
) {
    fun toShortHistoryString(): String = when (acao) {
        AgentActionType.CLICK_NODE -> "CLICK_NODE(id=$nodeId): $motivo"
        AgentActionType.TAP_NORM -> "TAP_NORM(x=$x,y=$y): $motivo"
        AgentActionType.TYPE_TEXT -> "TYPE_TEXT(id=$nodeId,texto='$texto'): $motivo"
        AgentActionType.SCROLL_DOWN -> "SCROLL_DOWN: $motivo"
        AgentActionType.BACK -> "BACK: $motivo"
        AgentActionType.ITEM_ADDED -> "ITEM_ADDED: $motivo"
        AgentActionType.ERROR -> "ERROR: $motivo"
    }

    companion object {
        fun fromJson(obj: JSONObject): AgentAction {
            val type = AgentActionType.fromWire(obj.optString("acao", "ERROR"))
            return AgentAction(
                acao = type,
                nodeId = if (obj.has("node_id") && !obj.isNull("node_id")) obj.optInt("node_id") else null,
                x = if (obj.has("x") && !obj.isNull("x")) obj.optInt("x") else null,
                y = if (obj.has("y") && !obj.isNull("y")) obj.optInt("y") else null,
                texto = if (obj.has("texto") && !obj.isNull("texto")) obj.optString("texto") else null,
                motivo = obj.optString("motivo", "Ação executada").trim(),
            )
        }
    }
}

enum class AgentRunStatus {
    IDLE,
    STARTING,
    RUNNING,
    BLOCKED_SAFETY,
    COMPLETED,
    STOPPED,
    ERROR,
}

data class AgentRuntimeState(
    val status: AgentRunStatus = AgentRunStatus.IDLE,
    val marketplace: Marketplace? = null,
    val queue: List<ItemCompra> = emptyList(),
    val currentIndex: Int = 0,
    val currentStep: Int = 0,
    val maxStepsPerItem: Int = 18,
    val lastReason: String = "",
    val addedItemsCount: Int = 0,
    val skippedItemsCount: Int = 0,
    val safetyBlockedTerm: String? = null,
    val eventLog: List<String> = emptyList(),
) {
    val currentItem: ItemCompra?
        get() = queue.getOrNull(currentIndex)

    val isActive: Boolean
        get() = status == AgentRunStatus.STARTING || status == AgentRunStatus.RUNNING
}

enum class VideoAspectRatio(
    val apiValue: String,
    val labelPtBr: String,
) {
    LANDSCAPE_16_9("16:9", "16:9 Paisagem"),
    PORTRAIT_9_16("9:16", "9:16 Retrato"),
}

data class VideoGenerationResult(
    val localFilePath: String,
    val mimeType: String = "video/mp4",
    val aspectRatio: VideoAspectRatio,
)
