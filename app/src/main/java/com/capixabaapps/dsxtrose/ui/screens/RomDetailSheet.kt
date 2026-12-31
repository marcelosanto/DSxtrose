package com.capixabaapps.dsxtrose.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.capixabaapps.dsxtrose.data.db.CheatEntity
import com.capixabaapps.dsxtrose.data.db.RomEntity
import com.capixabaapps.dsxtrose.data.db.SaveStateEntity
import com.capixabaapps.dsxtrose.ui.theme.AmberAccent
import com.capixabaapps.dsxtrose.ui.theme.CyanPrimary
import com.capixabaapps.dsxtrose.ui.theme.EmeraldAccent
import com.capixabaapps.dsxtrose.ui.theme.JetBrainsMonoFontFamily
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RomDetailSheet(
    rom: RomEntity,
    cheats: List<CheatEntity>,
    saveStates: List<SaveStateEntity>,
    onDismiss: () -> Unit,
    onPlay: (loadSlot: Int?) -> Unit,
    onPickCustomCover: (android.net.Uri) -> Unit,
    onAddCheat: (name: String, code: String) -> Unit,
    onToggleCheat: (CheatEntity) -> Unit,
    onDeleteCheat: (CheatEntity) -> Unit,
    onImportUsrCheat: () -> Unit,
    onSavePerGame: (autoSave: Boolean, jit: Boolean, frameSkip: Int) -> Unit,
    onRemoveRom: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddCheatDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onPickCustomCover(uri)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            // Header: Cover + Metadata
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 86.dp, height = 104.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .clickable {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                ) {
                    RomCoverArtwork(rom = rom, modifier = Modifier.matchParentSize())
                    Surface(
                        color = Color(0xBB0A0E14),
                        shape = RoundedCornerShape(topStart = 8.dp),
                        modifier = Modifier.align(Alignment.BottomEnd),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "Trocar capa",
                            tint = CyanPrimary,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rom.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${rom.gameCode} • ${rom.region} • ${rom.platformBadge}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "CRC16: ${String.format("%04X", rom.headerCrc16)} • ${formatFileSize(rom.fileSizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Save: ${rom.saveType}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Primary Launch Actions
            val autoSaveState = saveStates.find { it.slot == 0 }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onPlay(null) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF001C24)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_play_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Jogar")
                }
                if (autoSaveState != null) {
                    OutlinedButton(
                        onClick = { onPlay(0) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_load_autosave_button"),
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Auto-Save", maxLines = 1)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            SecondaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("States (${saveStates.size})") },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Cheats (${cheats.count { it.enabled }})") },
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Ajustes INI") },
                )
            }

            Spacer(Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    if (saveStates.isEmpty()) {
                        Text(
                            text = "Nenhum save state salvo ainda para ${rom.gameCode}. Use o menu de pausa ou o salvamento automático durante o jogo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    } else {
                        saveStates.forEach { state ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .clickable { onPlay(state.slot) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 64.dp, height = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0A0E14)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (state.thumbnailPath != null && File(state.thumbnailPath).exists()) {
                                        AsyncImage(
                                            model = File(state.thumbnailPath),
                                            contentDescription = "Miniatura do slot ${state.slot}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.matchParentSize(),
                                        )
                                    } else {
                                        Text(
                                            text = if (state.isAutoSave) "AUTO" else "S${state.slot}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (state.isAutoSave) AmberAccent else CyanPrimary,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${formatShortDate(state.updatedAt)} • ${state.layoutMode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(Icons.Default.PlayArrow, contentDescription = "Carregar slot", tint = CyanPrimary)
                            }
                        }
                    }
                }

                1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showAddCheatDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Novo cheat")
                        }
                        OutlinedButton(
                            onClick = onImportUsrCheat,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("usrcheat.dat")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (cheats.isEmpty()) {
                        Text(
                            text = "Nenhum cheat cadastrado para ${rom.gameCode}. Adicione códigos Action Replay DS ou importe usrcheat.dat.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    } else {
                        cheats.forEach { cheat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cheat.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (cheat.enabled) EmeraldAccent else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = cheat.code.lines().firstOrNull().orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onDeleteCheat(cheat) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Excluir cheat", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = cheat.enabled, onCheckedChange = { onToggleCheat(cheat) })
                            }
                        }
                    }
                }

                2 -> {
                    var autoSave by remember(rom.id) { mutableStateOf(rom.autoSaveEnabled) }
                    var jit by remember(rom.id) { mutableStateOf(rom.jitEnabled) }
                    var frameSkip by remember(rom.id) { mutableIntStateOf(rom.frameSkip) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Salvamento automático", style = MaterialTheme.typography.titleSmall)
                            Text("Cria Auto-Save ao pausar ou sair do jogo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = autoSave, onCheckedChange = { autoSave = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Recompilador JIT (ARM9/ARM7)", style = MaterialTheme.typography.titleSmall)
                            Text("Requer JIT global ativo. Aplicado ao abrir o jogo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = jit, onCheckedChange = { jit = it })
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Frameskip: ${if (frameSkip == -1) "Global" else if (frameSkip == -2) "Automático" else "$frameSkip"}", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 6.dp)) {
                        listOf(-1 to "Global", -2 to "Auto", 0 to "0", 1 to "1", 2 to "2", 3 to "3").forEach { (value, label) ->
                            val selected = frameSkip == value
                            Surface(
                                onClick = { frameSkip = value },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) CyanPrimary else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onSavePerGame(autoSave, jit, frameSkip) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Salvar configuração do jogo")
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))
                    TextButton(
                        onClick = onRemoveRom,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(6.dp))
                        Text("Remover da biblioteca (não apaga arquivo)", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showAddCheatDialog) {
        AddCheatDialog(
            gameCode = rom.gameCode,
            onDismiss = { showAddCheatDialog = false },
            onConfirm = { name, code ->
                onAddCheat(name, code)
                showAddCheatDialog = false
            },
        )
    }
}

@Composable
fun AddCheatDialog(
    gameCode: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, code: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Cheat ($gameCode)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do cheat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Código Action Replay DS") },
                    placeholder = { Text("02000000 00000063") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Formato hexadecimal: XXXXXXXX YYYYYYYY (uma ou mais linhas).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name, code) }) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}
