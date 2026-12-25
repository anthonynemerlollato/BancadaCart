package com.bancadacart.app

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WorkbenchAmber
import com.example.ui.theme.WorkbenchAmberBorder
import com.example.ui.theme.WorkbenchAmberContainer
import com.example.ui.theme.WorkbenchBg
import com.example.ui.theme.WorkbenchBorder
import com.example.ui.theme.WorkbenchCyan
import com.example.ui.theme.WorkbenchCyanContainer
import com.example.ui.theme.WorkbenchGreen
import com.example.ui.theme.WorkbenchRed
import com.example.ui.theme.WorkbenchRedContainer
import com.example.ui.theme.WorkbenchSurface
import com.example.ui.theme.WorkbenchSurfaceElevated
import com.example.ui.theme.WorkbenchTextPrimary
import com.example.ui.theme.WorkbenchTextSecondary
import com.example.ui.theme.WorkbenchTextTertiary
import java.io.File
import java.util.Locale

@Composable
fun GuideAndPinoutTab(
    project: ProjetoTecnico?,
    onCopyCode: (String) -> Unit,
    onToggleChecklist: (Int) -> Unit,
) {
    if (project == null) {
        EmptyWorkbenchPlaceholder(
            title = "Nenhum plano técnico ativo",
            subtitle = "Descreva seu circuito acima ou anexe uma foto de componentes para gerar alertas de segurança, tabela de pinagem, código e checklist.",
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Highlighted Amber Safety Alert Cards at the top
        if (project.alertasSeguranca.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WorkbenchAmberContainer),
                border = BorderStroke(1.5.dp, WorkbenchAmberBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("safety_alerts_section"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = WorkbenchAmber,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = stringResource(R.string.section_safety_alerts),
                            style = MaterialTheme.typography.titleMedium,
                            color = WorkbenchAmber,
                        )
                    }

                    project.alertasSeguranca.forEachIndexed { idx, alert ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = WorkbenchBg.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, WorkbenchAmber.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "0${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WorkbenchAmber,
                                    fontFamily = JetBrainsMonoFontFamily,
                                )
                                Text(
                                    text = alert,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WorkbenchTextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Project Title & Executive Summary
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = WorkbenchSurface),
            border = BorderStroke(1.dp, WorkbenchBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = project.tituloProjeto,
                    style = MaterialTheme.typography.headlineSmall,
                    color = WorkbenchCyan,
                )
                Text(
                    text = project.resumoExecutivo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WorkbenchTextPrimary,
                )
            }
        }

        // 3. Pin-to-Pin Wiring Table / Cards
        if (project.tabelaPinagem.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WorkbenchSurface),
                border = BorderStroke(1.dp, WorkbenchBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pinout_table_section"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SectionTitleHeader(
                        title = stringResource(R.string.section_pinout_table),
                        trailingBadge = "${project.tabelaPinagem.size} CONEXÕES",
                    )

                    project.tabelaPinagem.forEach { row ->
                        PinoutConnectionCard(row)
                    }
                }
            }
        }

        // 4. Monospace Code Viewer + Copy Button
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = WorkbenchSurface),
            border = BorderStroke(1.dp, WorkbenchBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("base_code_section"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = null,
                            tint = WorkbenchCyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.section_base_code),
                                style = MaterialTheme.typography.titleMedium,
                                color = WorkbenchTextPrimary,
                            )
                            Text(
                                text = if (project.codigoBase.linguagem == "micropython") {
                                    "MicroPython"
                                } else {
                                    "C++ / Arduino"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = WorkbenchCyan,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { onCopyCode(project.codigoBase.codigo) },
                        border = BorderStroke(1.dp, WorkbenchCyan.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WorkbenchCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("copy_code_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_copy_code))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WorkbenchBg,
                    border = BorderStroke(1.dp, WorkbenchBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp),
                    ) {
                        Text(
                            text = project.codigoBase.codigo.ifBlank { "// Código não disponível" },
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = WorkbenchTextPrimary,
                        )
                    }
                }
            }
        }

        // 5. Interactive Bench Test Checklist
        if (project.checklistBancada.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WorkbenchSurface),
                border = BorderStroke(1.dp, WorkbenchBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bench_checklist_section"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionTitleHeader(
                        title = stringResource(R.string.section_bench_checklist),
                        accent = WorkbenchGreen,
                        trailingBadge = "${project.checklistMarcados.size}/${project.checklistBancada.size}",
                    )

                    project.checklistBancada.forEachIndexed { index, step ->
                        val checked = project.checklistMarcados.contains(index)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (checked) WorkbenchBg.copy(alpha = 0.55f) else WorkbenchSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (checked) WorkbenchGreen.copy(alpha = 0.45f) else WorkbenchBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onToggleChecklist(index) }
                                .testTag("checklist_item_$index"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (checked) {
                                        Icons.Filled.CheckBox
                                    } else {
                                        Icons.Filled.CheckBoxOutlineBlank
                                    },
                                    contentDescription = if (checked) "Etapa concluída" else "Etapa pendente",
                                    tint = if (checked) WorkbenchGreen else WorkbenchTextSecondary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (checked) WorkbenchTextSecondary else WorkbenchTextPrimary,
                                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinoutConnectionCard(row: PinagemRow) {
    val wireColor = resolveWireColor(row.fioCorSugerida)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WorkbenchBg,
        border = BorderStroke(1.dp, WorkbenchBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.origem,
                        style = MaterialTheme.typography.bodySmall,
                        color = WorkbenchTextSecondary,
                    )
                    Text(
                        text = row.pinoOrigem,
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = WorkbenchCyan,
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "conecta em",
                    tint = WorkbenchTextTertiary,
                    modifier = Modifier.size(18.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = row.destino,
                        style = MaterialTheme.typography.bodySmall,
                        color = WorkbenchTextSecondary,
                    )
                    Text(
                        text = row.pinoDestino,
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = WorkbenchTextPrimary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = WorkbenchSurfaceElevated,
                    border = BorderStroke(1.dp, WorkbenchBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(wireColor),
                        )
                        Text(
                            text = "Fio ${row.fioCorSugerida}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WorkbenchTextPrimary,
                        )
                    }
                }

                if (row.observacao.isNotBlank()) {
                    Text(
                        text = row.observacao,
                        style = MaterialTheme.typography.bodySmall,
                        color = WorkbenchTextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun resolveWireColor(name: String): Color {
    val lower = name.lowercase()
    return when {
        lower.contains("vermelh") || lower.contains("red") -> Color(0xFFEF4444)
        lower.contains("pret") || lower.contains("black") -> Color(0xFF334155)
        lower.contains("amarel") || lower.contains("yellow") -> Color(0xFFFACC15)
        lower.contains("verd") || lower.contains("green") -> Color(0xFF22C55E)
        lower.contains("azul") || lower.contains("blue") -> Color(0xFF3B82F6)
        lower.contains("laranj") || lower.contains("orange") -> Color(0xFFF97316)
        lower.contains("rox") || lower.contains("violet") -> Color(0xFFA855F7)
        lower.contains("branc") || lower.contains("white") -> Color(0xFFE2E8F0)
        lower.contains("marrom") || lower.contains("brown") -> Color(0xFF92400E)
        else -> WorkbenchCyan
    }
}

@Composable
fun MaterialsAndCartTab(
    project: ProjetoTecnico?,
    selectedMarketplace: Marketplace,
    agentState: AgentRuntimeState,
    onToggleOwned: (String) -> Unit,
    onStartCartAgent: () -> Unit,
    onStopCartAgent: () -> Unit,
) {
    if (project == null) {
        EmptyWorkbenchPlaceholder(
            title = "Lista de materiais vazia",
            subtitle = "Gere um plano técnico para ver os componentes com preço estimado em BRL e montar o carrinho automaticamente.",
        )
        return
    }

    val toBuyCount = project.itensParaComprar.size
    val ownedCount = project.listaCompras.size - toBuyCount
    val formattedTotal = String.format(Locale("pt", "BR"), "R$ %.2f", project.totalEstimadoBrl)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Total Estimator + Primary CTA Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = WorkbenchSurface),
            border = BorderStroke(1.dp, WorkbenchCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.label_estimated_total),
                            style = MaterialTheme.typography.bodySmall,
                            color = WorkbenchTextSecondary,
                        )
                        Text(
                            text = formattedTotal,
                            style = MaterialTheme.typography.displaySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = WorkbenchCyan,
                            modifier = Modifier.testTag("estimated_total_brl"),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WorkbenchCyanContainer,
                        border = BorderStroke(1.dp, WorkbenchCyan.copy(alpha = 0.4f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text = selectedMarketplace.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = WorkbenchCyan,
                            )
                            Text(
                                text = "$toBuyCount comprar • $ownedCount já tenho",
                                style = MaterialTheme.typography.labelSmall,
                                color = WorkbenchTextSecondary,
                            )
                        }
                    }
                }

                if (agentState.isActive) {
                    Button(
                        onClick = onStopCartAgent,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WorkbenchRed,
                            contentColor = WorkbenchTextPrimary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("stop_cart_agent_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.action_stop_agent)} AGENTE",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Button(
                        onClick = onStartCartAgent,
                        enabled = toBuyCount > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WorkbenchCyan,
                            contentColor = WorkbenchBg,
                            disabledContainerColor = WorkbenchBorder,
                            disabledContentColor = WorkbenchTextSecondary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("build_cart_now_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.action_build_cart_now)} ($toBuyCount)",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        // Live Agent Telemetry Card (when agent has run or is running)
        if (agentState.status != AgentRunStatus.IDLE) {
            val isErrorOrBlocked = agentState.status == AgentRunStatus.BLOCKED_SAFETY ||
                agentState.status == AgentRunStatus.ERROR
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isErrorOrBlocked) WorkbenchRedContainer else WorkbenchSurfaceElevated,
                ),
                border = BorderStroke(
                    1.dp,
                    if (isErrorOrBlocked) WorkbenchRed else WorkbenchCyan.copy(alpha = 0.4f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("agent_telemetry_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Agente • ${agentState.status.name} (Passo ${agentState.currentStep}/${agentState.maxStepsPerItem})",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isErrorOrBlocked) WorkbenchRed else WorkbenchCyan,
                    )
                    Text(
                        text = agentState.lastReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = WorkbenchTextPrimary,
                    )
                }
            }
        }

        // Parts list with "Já tenho" toggle
        project.listaCompras.forEach { item ->
            val subtotal = item.precoAlvoBrl * item.quantidade
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (item.jaPossui) WorkbenchSurface.copy(alpha = 0.55f) else WorkbenchSurface,
                ),
                border = BorderStroke(
                    1.dp,
                    if (item.jaPossui) WorkbenchBorder else WorkbenchBorder.copy(alpha = 0.9f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("part_item_card_${item.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.item,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (item.jaPossui) WorkbenchTextSecondary else WorkbenchTextPrimary,
                                textDecoration = if (item.jaPossui) TextDecoration.LineThrough else TextDecoration.None,
                            )
                            if (item.especificacaoExata.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.especificacaoExata,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WorkbenchTextSecondary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = String.format(Locale("pt", "BR"), "R$ %.2f", subtotal),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = if (item.jaPossui) WorkbenchTextTertiary else WorkbenchCyan,
                            )
                            Text(
                                text = "${item.quantidade}x R$ ${String.format(Locale("pt", "BR"), "%.2f", item.precoAlvoBrl)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WorkbenchTextSecondary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = WorkbenchBg,
                            border = BorderStroke(1.dp, WorkbenchBorder),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Busca: ${item.termoBuscaOtimizado}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WorkbenchTextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onToggleOwned(item.id) }
                                .testTag("owned_checkbox_${item.id}"),
                        ) {
                            Checkbox(
                                checked = item.jaPossui,
                                onCheckedChange = { onToggleOwned(item.id) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = WorkbenchGreen,
                                    uncheckedColor = WorkbenchTextSecondary,
                                    checkmarkColor = WorkbenchBg,
                                ),
                            )
                            Text(
                                text = stringResource(R.string.label_already_owned),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (item.jaPossui) WorkbenchGreen else WorkbenchTextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkbenchVideoStudioTab(
    uiState: WorkbenchUiState,
    onPickPhotoClick: () -> Unit,
    onPromptChanged: (String) -> Unit,
    onAspectRatioSelected: (VideoAspectRatio) -> Unit,
    onGenerateVideoClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WorkbenchSurface),
        border = BorderStroke(1.dp, WorkbenchBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_studio_section"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionTitleHeader(
                title = stringResource(R.string.video_title),
                accent = WorkbenchCyan,
                trailingBadge = "OMNI 1.2",
            )
            Text(
                text = stringResource(R.string.video_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = WorkbenchTextSecondary,
            )

            // Photo picker button & preview
            OutlinedButton(
                onClick = onPickPhotoClick,
                border = BorderStroke(1.dp, WorkbenchCyan.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WorkbenchCyan),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("video_pick_photo_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (uiState.videoSourceImageUri == null) {
                        stringResource(R.string.video_select_photo)
                    } else {
                        "Trocar Foto Selecionada"
                    },
                )
            }

            if (uiState.videoSourceImageUri != null) {
                AsyncImage(
                    model = uiState.videoSourceImageUri,
                    contentDescription = "Foto da bancada para animação em vídeo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            }

            OutlinedTextField(
                value = uiState.videoPrompt,
                onValueChange = onPromptChanged,
                label = { Text(stringResource(R.string.video_prompt_label)) },
                placeholder = {
                    Text(
                        text = stringResource(R.string.video_prompt_placeholder),
                        color = WorkbenchTextSecondary.copy(alpha = 0.65f),
                    )
                },
                minLines = 2,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = WorkbenchCyan,
                    unfocusedBorderColor = WorkbenchBorder,
                    focusedContainerColor = WorkbenchBg,
                    unfocusedContainerColor = WorkbenchBg,
                    focusedTextColor = WorkbenchTextPrimary,
                    unfocusedTextColor = WorkbenchTextPrimary,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_prompt_input"),
            )

            Text(
                text = stringResource(R.string.video_aspect_ratio),
                style = MaterialTheme.typography.labelMedium,
                color = WorkbenchTextSecondary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VideoAspectRatio.entries.forEach { ratio ->
                    val selected = uiState.videoAspectRatio == ratio
                    FilterChip(
                        selected = selected,
                        onClick = { onAspectRatioSelected(ratio) },
                        label = { Text(ratio.labelPtBr) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = WorkbenchBg,
                            labelColor = WorkbenchTextSecondary,
                            selectedContainerColor = WorkbenchCyanContainer,
                            selectedLabelColor = WorkbenchCyan,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = WorkbenchBorder,
                            selectedBorderColor = WorkbenchCyan,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("video_ratio_${ratio.apiValue.replace(":", "_")}"),
                    )
                }
            }

            Button(
                onClick = onGenerateVideoClick,
                enabled = !uiState.isGeneratingVideo && uiState.videoSourceImageBytes != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorkbenchCyan,
                    contentColor = WorkbenchBg,
                    disabledContainerColor = WorkbenchBorder,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("generate_video_button"),
            ) {
                if (uiState.isGeneratingVideo) {
                    CircularProgressIndicator(
                        color = WorkbenchBg,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(stringResource(R.string.video_generating_status))
                } else {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.video_generate_action))
                }
            }

            if (uiState.videoStatusMessage.isNotBlank()) {
                Text(
                    text = uiState.videoStatusMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = WorkbenchCyan,
                )
            }

            if (uiState.videoErrorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WorkbenchRedContainer,
                    border = BorderStroke(1.dp, WorkbenchRed.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = uiState.videoErrorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = WorkbenchTextPrimary,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            val video = uiState.generatedVideo
            if (video != null && File(video.localFilePath).exists()) {
                val playerAspect = if (video.aspectRatio == VideoAspectRatio.LANDSCAPE_16_9) {
                    16f / 9f
                } else {
                    9f / 16f
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WorkbenchBg,
                    border = BorderStroke(1.dp, WorkbenchCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setVideoURI(Uri.fromFile(File(video.localFilePath)))
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    start()
                                }
                            }
                        },
                        update = { view ->
                            val targetUri = Uri.fromFile(File(video.localFilePath))
                            if (view.tag != targetUri.toString()) {
                                view.tag = targetUri.toString()
                                view.setVideoURI(targetUri)
                                view.start()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(playerAspect),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyWorkbenchPlaceholder(
    title: String,
    subtitle: String,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WorkbenchSurface),
        border = BorderStroke(1.dp, WorkbenchBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Code,
                contentDescription = null,
                tint = WorkbenchCyan.copy(alpha = 0.7f),
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = WorkbenchTextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = WorkbenchTextSecondary,
            )
        }
    }
}
