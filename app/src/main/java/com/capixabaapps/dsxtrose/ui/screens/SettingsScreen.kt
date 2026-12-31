package com.capixabaapps.dsxtrose.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.capixabaapps.dsxtrose.core.BiosFileState
import com.capixabaapps.dsxtrose.core.BiosStatus
import com.capixabaapps.dsxtrose.core.CoreBackendType
import com.capixabaapps.dsxtrose.data.prefs.EmulatorSettings
import com.capixabaapps.dsxtrose.data.prefs.ScreenFilterMode
import com.capixabaapps.dsxtrose.data.prefs.ScreenLayoutMode
import com.capixabaapps.dsxtrose.ui.theme.AmberAccent
import com.capixabaapps.dsxtrose.ui.theme.CrimsonError
import com.capixabaapps.dsxtrose.ui.theme.CyanPrimary
import com.capixabaapps.dsxtrose.ui.theme.EmeraldAccent
import com.capixabaapps.dsxtrose.ui.theme.JetBrainsMonoFontFamily

@Composable
fun SettingsScreen(
    settings: EmulatorSettings,
    coreBackendType: CoreBackendType,
    isNativeCoreLoaded: Boolean,
    totalCheatCount: Int,
    biosStates: List<BiosFileState>,
    onOpenBiosManager: () -> Unit,
    onPickFolder: () -> Unit,
    onSyncFolder: () -> Unit,
    onClearFolder: () -> Unit,
    onAutoSyncChange: (Boolean) -> Unit,
    onImportUsrCheat: () -> Unit,
    onMasterCheatsChange: (Boolean) -> Unit,
    onAutoSaveChange: (enabled: Boolean, minutes: Int) -> Unit,
    onLayoutChange: (ScreenLayoutMode) -> Unit,
    onFilterChange: (ScreenFilterMode) -> Unit,
    onShowFpsChange: (Boolean) -> Unit,
    onFastForwardChange: (Int) -> Unit,
    onLightModeChange: (Boolean) -> Unit,
    onCoreOptionsChange: (jit: Boolean, frameSkip: Int) -> Unit,
    onAudioChange: (enabled: Boolean, volume: Float) -> Unit,
    onLaunchBootDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Ajustes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Core DSperate, sincronização de pasta, auto-save e vídeo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Core Bridge Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = null,
                            tint = if (isNativeCoreLoaded) EmeraldAccent else CyanPrimary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Núcleo DSperate", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = coreBackendType.label,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isNativeCoreLoaded) EmeraldAccent else AmberAccent,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isNativeCoreLoaded) {
                            "Biblioteca nativa libdsperate.so carregada com sucesso. Emulação ARM9/ARM7 pronta."
                        } else {
                            "Usando ponte DSperate em Kotlin neste APK (o core C++ beebono/DSperate exige compilação com Android NDK/CMake para gerar libdsperate.so em jniLibs/arm64-v8a). Todas as funções de biblioteca, capas, SAF, cheats usrcheat.dat, save states, skins e Bluetooth estão ativas."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Permitir JIT ao abrir jogos", style = MaterialTheme.typography.titleSmall)
                        Switch(
                            checked = settings.jitEnabled,
                            onCheckedChange = { onCoreOptionsChange(it, settings.frameSkip) },
                        )
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Modo leve", style = MaterialTheme.typography.titleSmall)
                            Text("Usa pixels nítidos e exibe cerca de 30 FPS sem reduzir a velocidade do jogo.",
                                style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = settings.lightMode, onCheckedChange = onLightModeChange)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Frameskip: ${if (settings.frameSkip < 0) "Auto" else settings.frameSkip}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(-1 to "Auto", 0 to "0", 1 to "1", 2 to "2", 3 to "3").forEach { (v, label) ->
                            val selected = settings.frameSkip == v
                            Surface(
                                onClick = { onCoreOptionsChange(settings.jitEnabled, v) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) CyanPrimary else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onLaunchBootDiagnostics,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Abrir teste de tela dupla e controles")
                    }
                }
            }
        }

        // BIOS & Firmware Manager Card
        item {
            val coreBios = biosStates.filter { !it.type.isDsiOptional }
            val validCount = coreBios.count { it.isUsable }
            Card(
                onClick = onOpenBiosManager,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (validCount == 3) EmeraldAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier.fillMaxWidth().testTag("settings_open_bios_manager"),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = if (validCount == 3) EmeraldAccent else CyanPrimary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("BIOS & Firmware", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (validCount == 3) {
                                        "3/3 verificados • BIOS real ativa"
                                    } else {
                                        "$validCount/3 verificados • Opcional (FreeBIOS ativo)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (validCount == 3) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Abrir gerenciador de BIOS",
                            tint = CyanPrimary,
                        )
                    }
                    if (coreBios.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            coreBios.forEach { st ->
                                val color = when (st.status) {
                                    BiosStatus.VERIFIED, BiosStatus.VALID_UNIQUE -> EmeraldAccent
                                    BiosStatus.SIZE_WARNING -> AmberAccent
                                    BiosStatus.INVALID_SIZE -> CrimsonError
                                    BiosStatus.MISSING -> CyanPrimary
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(Modifier.size(7.dp).clip(CircleShape).background(color))
                                    Text(
                                        text = st.type.fileName,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = color,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ROM Folder & Sync
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, tint = CyanPrimary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Pasta de ROMs (SAF)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = settings.romFolderDisplayName ?: "Nenhuma pasta vinculada",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (settings.romFolderUri != null) {
                            IconButton(onClick = onClearFolder) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Desvincular pasta", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Coloque capas com o mesmo nome da ROM ou código do jogo (ex.: covers/NTRJ.png). Um arquivo usrcheat.dat na pasta é sincronizado automaticamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPickFolder,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_pick_folder"),
                        ) {
                            Text(if (settings.romFolderUri != null) "Trocar pasta" else "Abrir pasta")
                        }
                        if (settings.romFolderUri != null) {
                            OutlinedButton(
                                onClick = onSyncFolder,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("settings_sync_folder"),
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sincronizar")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Sincronizar ao abrir o app", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = settings.autoSyncOnLaunch, onCheckedChange = onAutoSyncChange)
                    }
                }
            }
        }

        // Auto-Save Settings
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = EmeraldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("Salvamento Automático", style = MaterialTheme.typography.titleMedium)
                        }
                        Switch(
                            checked = settings.autoSaveEnabled,
                            onCheckedChange = { onAutoSaveChange(it, settings.autoSaveIntervalMinutes) },
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Intervalo periódico durante a sessão (além de salvar automaticamente ao pausar ou minimizar).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Ao sair", 1 to "1 min", 3 to "3 min", 5 to "5 min").forEach { (mins, label) ->
                            val selected = settings.autoSaveIntervalMinutes == mins
                            Surface(
                                onClick = { onAutoSaveChange(settings.autoSaveEnabled, mins) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) CyanPrimary else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cheats Database
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Cheats Action Replay DS", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "$totalCheatCount cheat(s) no banco local",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = settings.masterCheatsEnabled, onCheckedChange = onMasterCheatsChange)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onImportUsrCheat,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_import_usrcheat"),
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Importar banco usrcheat.dat")
                    }
                }
            }
        }

        // Video & Audio
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tela & Vídeo", style = MaterialTheme.typography.titleMedium)
                    Text("Layout padrão", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ScreenLayoutMode.entries.forEach { mode ->
                            val selected = settings.layoutMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                                    .clickable { onLayoutChange(mode) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(mode.label, style = MaterialTheme.typography.bodyMedium, color = if (selected) CyanPrimary else MaterialTheme.colorScheme.onSurface)
                                if (selected) {
                                    Text("ATIVO", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Filtro de tela DS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScreenFilterMode.entries.forEach { filter ->
                            val selected = settings.screenFilter == filter
                            Surface(
                                onClick = { onFilterChange(filter) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        text = when (filter) {
                                            ScreenFilterMode.PIXEL_SHARP -> "Pixel"
                                            ScreenFilterMode.BILINEAR -> "Suave"
                                            ScreenFilterMode.LCD_GRID -> "LCD DS"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) CyanPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Mostrar contador de FPS", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = settings.showFps, onCheckedChange = onShowFpsChange)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Velocidade do Avanço Rápido", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(2, 3, 4).forEach { mult ->
                                val selected = settings.fastForwardMultiplier == mult
                                Surface(
                                    onClick = { onFastForwardChange(mult) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        Text("${mult}x", style = MaterialTheme.typography.labelLarge, color = if (selected) CyanPrimary else MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Áudio da emulação", style = MaterialTheme.typography.titleSmall)
                        Switch(
                            checked = settings.audioEnabled,
                            onCheckedChange = { onAudioChange(it, settings.audioVolume) },
                        )
                    }
                    Slider(
                        value = settings.audioVolume,
                        onValueChange = { onAudioChange(settings.audioEnabled, it) },
                        enabled = settings.audioEnabled,
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
