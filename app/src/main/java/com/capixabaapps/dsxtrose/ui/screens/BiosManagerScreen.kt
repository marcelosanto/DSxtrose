package com.capixabaapps.dsxtrose.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capixabaapps.dsxtrose.core.BiosFileState
import com.capixabaapps.dsxtrose.core.BiosFileType
import com.capixabaapps.dsxtrose.core.BiosManager
import com.capixabaapps.dsxtrose.core.BiosStatus
import com.capixabaapps.dsxtrose.ui.theme.AmberAccent
import com.capixabaapps.dsxtrose.ui.theme.CrimsonError
import com.capixabaapps.dsxtrose.ui.theme.CyanPrimary
import com.capixabaapps.dsxtrose.ui.theme.EmeraldAccent
import com.capixabaapps.dsxtrose.ui.theme.JetBrainsMonoFontFamily

@Composable
fun BiosManagerScreen(
    biosStates: List<BiosFileState>,
    iniPreview: String,
    isVerifying: Boolean,
    onBack: () -> Unit,
    onImportFile: (BiosFileType, android.net.Uri) -> Unit,
    onVerifyAll: () -> Unit,
    onRemoveFile: (BiosFileType) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var pendingImportType by remember { mutableStateOf<BiosFileType?>(null) }
    var showDsiSection by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val target = pendingImportType
        pendingImportType = null
        if (uri != null && target != null) {
            onImportFile(target, uri)
        }
    }

    val coreStates = remember(biosStates) { biosStates.filter { !it.type.isDsiOptional } }
    val dsiStates = remember(biosStates) { biosStates.filter { it.type.isDsiOptional } }
    val verifiedCount = coreStates.count { it.isUsable }
    val hasInvalid = biosStates.any { it.status == BiosStatus.INVALID_SIZE || it.status == BiosStatus.SIZE_WARNING }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("bios_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar para Ajustes",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column {
                    Text(
                        text = "BIOS & Firmware",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Verificação MD5 / SHA-1 e caminhos DSperate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onVerifyAll,
                enabled = !isVerifying,
                modifier = Modifier.testTag("bios_verify_all_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Verificar todos os arquivos BIOS",
                    tint = CyanPrimary,
                )
            }
        }

        AnimatedVisibility(visible = isVerifying) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = CyanPrimary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Overall Status Summary Card
            item {
                val (headline, accent, desc) = when {
                    verifiedCount == 3 -> Triple(
                        "BIOS DS completa e verificada",
                        EmeraldAccent,
                        "Os 3 arquivos reais (bios7, bios9 e firmware) estão prontos e mapeados no default.ini do DSperate.",
                    )
                    hasInvalid -> Triple(
                        "Atenção nos arquivos importados",
                        AmberAccent,
                        "Um ou mais arquivos apresentam tamanho ou hash divergente. Verifique os alertas abaixo ou remova para usar FreeBIOS.",
                    )
                    verifiedCount > 0 -> Triple(
                        "$verifiedCount de 3 arquivos verificados",
                        CyanPrimary,
                        "Arquivos ausentes usam automaticamente o FreeBIOS e firmware temporário embutidos do DSperate.",
                    )
                    else -> Triple(
                        "Modo FreeBIOS embutido ativo",
                        CyanPrimary,
                        "A BIOS original é opcional no DSperate. Importe bios7.bin, bios9.bin e firmware.bin para máxima fidelidade e menu original do DS.",
                    )
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = when {
                                        verifiedCount == 3 -> Icons.Default.VerifiedUser
                                        hasInvalid -> Icons.Default.WarningAmber
                                        else -> Icons.Default.Memory
                                    },
                                    contentDescription = null,
                                    tint = accent,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(headline, style = MaterialTheme.typography.titleMedium, color = accent)
                                Text(
                                    text = "DS Core: ${verifiedCount}/3 arquivos reais",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            coreStates.forEach { st ->
                                val dotColor = statusColor(st.status)
                                Surface(
                                    color = dotColor.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(dotColor),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = st.type.fileName.substringBefore('.'),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = dotColor,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Nintendo DS Core BIOS Files
            item {
                Text(
                    text = "Arquivos Nintendo DS (Opcionais)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            items(coreStates, key = { it.type.name }) { state ->
                BiosFileCard(
                    state = state,
                    onImport = {
                        pendingImportType = state.type
                        filePicker.launch(arrayOf("*/*"))
                    },
                    onRemove = { onRemoveFile(state.type) },
                )
            }

            // Optional DSi BIOS Section
            item {
                Surface(
                    onClick = { showDsiSection = !showDsiSection },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().testTag("bios_toggle_dsi_section"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Arquivos Nintendo DSi (${dsiStates.count { it.isUsable }}/3)",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "biosdsi7.bin, biosdsi9.bin e dsinand.bin para DSiWare",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = if (showDsiSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showDsiSection) "Recolher DSi" else "Expandir DSi",
                            tint = CyanPrimary,
                        )
                    }
                }
            }

            if (showDsiSection) {
                items(dsiStates, key = { it.type.name }) { state ->
                    BiosFileCard(
                        state = state,
                        onImport = {
                            pendingImportType = state.type
                            filePicker.launch(arrayOf("*/*"))
                        },
                        onRemove = { onRemoveFile(state.type) },
                    )
                }
            }

            // DSperate default.ini [paths] Preview
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Configuração DSperate (default.ini)", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF070A0F))
                                .border(1.dp, Color(0xFF1F2A38), RoundedCornerShape(10.dp))
                                .padding(12.dp),
                        ) {
                            Text(
                                text = iniPreview,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9AD9EB),
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun BiosFileCard(
    state: BiosFileState,
    onImport: () -> Unit,
    onRemove: () -> Unit,
) {
    val accent = statusColor(state.status)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (state.isPresent) accent.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bios_card_${state.type.fileName}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = when (state.status) {
                            BiosStatus.VERIFIED, BiosStatus.VALID_UNIQUE -> Icons.Default.CheckCircle
                            BiosStatus.SIZE_WARNING -> Icons.Default.WarningAmber
                            BiosStatus.INVALID_SIZE -> Icons.Default.ErrorOutline
                            BiosStatus.MISSING -> Icons.Default.Memory
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = state.type.fileName,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = state.type.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = state.status.label,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = state.type.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Expected vs Actual Size / Hashes
            if (state.isPresent) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val expectedLabel = if (state.type.expectedSizes.isNotEmpty()) {
                        state.type.expectedSizes.joinToString(" / ") { BiosManager.formatBytes(it) }
                    } else {
                        ">= 100 MB"
                    }
                    BiosMetaRow("Tamanho", "${BiosManager.formatBytes(state.actualSizeBytes)} (esp.: $expectedLabel)")
                    state.md5?.let { BiosMetaRow("MD5", it) }
                    state.sha1?.let { BiosMetaRow("SHA-1", it.take(24) + "…") }
                    state.extraDetail?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldAccent,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (state.status == BiosStatus.SIZE_WARNING && state.type.expectedMd5 != null) {
                        Text(
                            text = "MD5 esperado: ${state.type.expectedMd5}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberAccent,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.isPresent) {
                    OutlinedButton(
                        onClick = onImport,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bios_import_${state.type.fileName}"),
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Substituir", maxLines = 1)
                    }
                    TextButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("bios_remove_${state.type.fileName}"),
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Remover ${state.type.fileName}",
                            tint = CrimsonError,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Remover", color = CrimsonError)
                    }
                } else {
                    Button(
                        onClick = onImport,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanPrimary,
                            contentColor = Color(0xFF001C24),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("bios_import_${state.type.fileName}"),
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Importar ${state.type.fileName}")
                    }
                }
            }
        }
    }
}

@Composable
private fun BiosMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(62.dp),
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun statusColor(status: BiosStatus): Color = when (status) {
    BiosStatus.VERIFIED, BiosStatus.VALID_UNIQUE -> EmeraldAccent
    BiosStatus.SIZE_WARNING -> AmberAccent
    BiosStatus.INVALID_SIZE -> CrimsonError
    BiosStatus.MISSING -> CyanPrimary
}
