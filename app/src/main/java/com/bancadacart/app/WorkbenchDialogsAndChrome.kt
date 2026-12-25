package com.bancadacart.app

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.ui.theme.WorkbenchGreenContainer
import com.example.ui.theme.WorkbenchRed
import com.example.ui.theme.WorkbenchSurface
import com.example.ui.theme.WorkbenchSurfaceElevated
import com.example.ui.theme.WorkbenchTextPrimary
import com.example.ui.theme.WorkbenchTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WorkbenchTopHeader(
    hasApiKey: Boolean,
    historyCount: Int,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_workbench_hero_1798229896452)
    } else {
        null
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = WorkbenchSurface),
        border = BorderStroke(1.dp, WorkbenchBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_workbench_hero_1798229896452,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                WorkbenchBg.copy(alpha = 0.94f),
                                WorkbenchBg.copy(alpha = 0.78f),
                                WorkbenchBg.copy(alpha = 0.88f),
                            ),
                        ),
                    ),
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(WorkbenchCyan),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = WorkbenchTextPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = WorkbenchTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = if (hasApiKey) WorkbenchCyanContainer else WorkbenchAmberContainer,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hasApiKey) WorkbenchCyan.copy(alpha = 0.45f) else WorkbenchAmberBorder,
                        ),
                    ) {
                        Text(
                            text = if (hasApiKey) "GEMINI API • PRONTA" else "CONFIGURE A CHAVE API",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasApiKey) WorkbenchCyan else WorkbenchAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("history_button"),
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = stringResource(R.string.action_history),
                                tint = WorkbenchTextPrimary,
                            )
                            if (historyCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(WorkbenchCyan),
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_api_key_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                            tint = if (hasApiKey) WorkbenchCyan else WorkbenchAmber,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AccessibilityStatusCard(
    isAccessibilityEnabled: Boolean,
    onOpenAccessibilitySettings: () -> Unit,
) {
    val borderColor = if (isAccessibilityEnabled) {
        WorkbenchGreen.copy(alpha = 0.45f)
    } else {
        WorkbenchAmberBorder
    }
    val containerColor = if (isAccessibilityEnabled) {
        WorkbenchGreenContainer.copy(alpha = 0.55f)
    } else {
        WorkbenchAmberContainer.copy(alpha = 0.7f)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("accessibility_status_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (isAccessibilityEnabled) Icons.Filled.CheckCircle else Icons.Filled.Shield,
                    contentDescription = null,
                    tint = if (isAccessibilityEnabled) WorkbenchGreen else WorkbenchAmber,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (isAccessibilityEnabled) {
                                R.string.status_agent_enabled
                            } else {
                                R.string.status_agent_disabled
                            },
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isAccessibilityEnabled) WorkbenchGreen else WorkbenchAmber,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (isAccessibilityEnabled) {
                                R.string.status_agent_enabled_desc
                            } else {
                                R.string.status_agent_disabled_desc
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = WorkbenchTextSecondary,
                    )
                }
            }

            if (!isAccessibilityEnabled) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onOpenAccessibilitySettings,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WorkbenchAmber,
                        contentColor = WorkbenchBg,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_accessibility_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_enable_accessibility),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun ProjectInputCard(
    uiState: WorkbenchUiState,
    onToggleExpand: () -> Unit,
    onDescriptionChange: (String) -> Unit,
    onOwnedPartsChange: (String) -> Unit,
    onMarketplaceSelected: (Marketplace) -> Unit,
    onVoiceClick: () -> Unit,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onRemoveImage: () -> Unit,
    onGenerateClick: () -> Unit,
) {
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = WorkbenchCyan,
        unfocusedBorderColor = WorkbenchBorder,
        focusedLabelColor = WorkbenchCyan,
        unfocusedLabelColor = WorkbenchTextSecondary,
        cursorColor = WorkbenchCyan,
        focusedContainerColor = WorkbenchBg,
        unfocusedContainerColor = WorkbenchBg,
        focusedTextColor = WorkbenchTextPrimary,
        unfocusedTextColor = WorkbenchTextPrimary,
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WorkbenchSurface),
        border = BorderStroke(1.dp, WorkbenchBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleExpand)
                    .testTag("toggle_input_section_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = WorkbenchCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (uiState.currentProject == null) {
                            "Novo Projeto de Bancada"
                        } else {
                            "Planejar Novo Projeto / Editar Entrada"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = WorkbenchTextPrimary,
                    )
                }
                Icon(
                    imageVector = if (uiState.isInputExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (uiState.isInputExpanded) "Recolher formulário" else "Expandir formulário",
                    tint = WorkbenchTextSecondary,
                )
            }

            AnimatedVisibility(
                visible = uiState.isInputExpanded,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedTextField(
                        value = uiState.projectDescription,
                        onValueChange = onDescriptionChange,
                        label = { Text(stringResource(R.string.input_project_label)) },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.input_project_placeholder),
                                color = WorkbenchTextSecondary.copy(alpha = 0.65f),
                            )
                        },
                        minLines = 3,
                        maxLines = 6,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("project_description_input"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Voice + Camera + Gallery multimodal row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onVoiceClick,
                            border = BorderStroke(
                                1.dp,
                                if (uiState.isListeningVoice) WorkbenchRed else WorkbenchCyan.copy(alpha = 0.55f),
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (uiState.isListeningVoice) WorkbenchRed else WorkbenchCyan,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("voice_input_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = stringResource(R.string.action_voice_input),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.isListeningVoice) "Ouvindo…" else "Voz",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = onCameraClick,
                            border = BorderStroke(1.dp, WorkbenchBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WorkbenchTextPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("camera_input_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = stringResource(R.string.action_camera),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_camera),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = onGalleryClick,
                            border = BorderStroke(1.dp, WorkbenchBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WorkbenchTextPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gallery_input_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = stringResource(R.string.action_gallery),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_gallery),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Attached image preview
                    val attachedBitmap: Bitmap? = uiState.attachedImageBitmap
                    if (attachedBitmap != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WorkbenchBg,
                            border = BorderStroke(1.dp, WorkbenchCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Image(
                                    bitmap = attachedBitmap.asImageBitmap(),
                                    contentDescription = "Prévia da imagem anexada",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Imagem anexada ao prompt",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = WorkbenchCyan,
                                    )
                                    Text(
                                        text = "O Gemini irá ler componentes, listas ou prints desta foto.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WorkbenchTextSecondary,
                                    )
                                }
                                IconButton(
                                    onClick = onRemoveImage,
                                    modifier = Modifier.testTag("remove_attached_image_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.action_remove_image),
                                        tint = WorkbenchRed,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = uiState.ownedParts,
                        onValueChange = onOwnedPartsChange,
                        label = { Text(stringResource(R.string.input_owned_label)) },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.input_owned_placeholder),
                                color = WorkbenchTextSecondary.copy(alpha = 0.65f),
                            )
                        },
                        singleLine = false,
                        maxLines = 2,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owned_parts_input"),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(R.string.label_marketplace),
                        style = MaterialTheme.typography.labelMedium,
                        color = WorkbenchTextSecondary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Marketplace.entries.forEach { market ->
                            val selected = uiState.selectedMarketplace == market
                            FilterChip(
                                selected = selected,
                                onClick = { onMarketplaceSelected(market) },
                                label = {
                                    Text(
                                        text = market.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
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
                                    .heightIn(min = 48.dp)
                                    .testTag("marketplace_chip_${market.name.lowercase()}"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onGenerateClick,
                        enabled = !uiState.isGeneratingPlan,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WorkbenchCyan,
                            contentColor = WorkbenchBg,
                            disabledContainerColor = WorkbenchCyan.copy(alpha = 0.35f),
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("generate_plan_button"),
                    ) {
                        if (uiState.isGeneratingPlan) {
                            CircularProgressIndicator(
                                color = WorkbenchBg,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.action_generating_plan),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_generate_plan),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ApiKeySettingsDialog(
    currentKey: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var keyInput by remember(currentKey) { mutableStateOf(currentKey) }
    var visible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WorkbenchSurface,
        titleContentColor = WorkbenchTextPrimary,
        textContentColor = WorkbenchTextSecondary,
        icon = {
            Icon(
                imageVector = Icons.Filled.Key,
                contentDescription = null,
                tint = WorkbenchCyan,
            )
        },
        title = {
            Text(
                text = stringResource(R.string.dialog_api_key_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dialog_api_key_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = WorkbenchTextSecondary,
                )
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text(stringResource(R.string.dialog_api_key_label)) },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (visible) "Ocultar chave" else "Mostrar chave",
                                tint = WorkbenchTextSecondary,
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WorkbenchCyan,
                        unfocusedBorderColor = WorkbenchBorder,
                        focusedTextColor = WorkbenchTextPrimary,
                        unfocusedTextColor = WorkbenchTextPrimary,
                        focusedContainerColor = WorkbenchBg,
                        unfocusedContainerColor = WorkbenchBg,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_key_text_field"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(keyInput) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorkbenchCyan,
                    contentColor = WorkbenchBg,
                ),
                modifier = Modifier.testTag("save_api_key_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = WorkbenchTextSecondary)
            }
        },
    )
}

@Composable
fun ProjectHistoryDialog(
    history: List<ProjetoTecnico>,
    onSelect: (ProjetoTecnico) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val dateFormatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WorkbenchSurface,
        titleContentColor = WorkbenchTextPrimary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = WorkbenchCyan,
                )
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
        text = {
            if (history.isEmpty()) {
                Text(
                    text = stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WorkbenchTextSecondary,
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                ) {
                    items(history, key = { it.id }) { project ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WorkbenchSurfaceElevated,
                            border = BorderStroke(1.dp, WorkbenchBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(project) }
                                .testTag("history_project_card_${project.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = project.tituloProjeto,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = WorkbenchTextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${project.marketplace.displayName} • ${project.listaCompras.size} itens • R$ ${
                                            String.format(Locale("pt", "BR"), "%.2f", project.totalEstimadoBrl)
                                        }",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = WorkbenchCyan,
                                    )
                                    Text(
                                        text = dateFormatter.format(Date(project.criadoEmMs)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WorkbenchTextSecondary,
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(project.id) },
                                    modifier = Modifier.testTag("delete_history_${project.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.action_delete_project),
                                        tint = WorkbenchRed,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = WorkbenchCyan)
            }
        },
    )
}

@Composable
fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WorkbenchRed.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, WorkbenchRed.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = WorkbenchRed,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = WorkbenchTextPrimary,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Fechar aviso",
                    tint = WorkbenchTextSecondary,
                )
            }
        }
    }
}

@Composable
fun SectionTitleHeader(
    title: String,
    accent: Color = WorkbenchCyan,
    trailingBadge: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = WorkbenchTextPrimary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (trailingBadge != null) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(6.dp))
    HorizontalDivider(color = WorkbenchBorder, thickness = 1.dp)
}
