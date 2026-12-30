package com.capixabaapps.dsxtrose.ui.screens

import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.capixabaapps.dsxtrose.data.prefs.EmulatorSettings
import com.capixabaapps.dsxtrose.data.prefs.VirtualControlGroup
import com.capixabaapps.dsxtrose.data.prefs.VirtualControlTransform
import com.capixabaapps.dsxtrose.data.prefs.VirtualLayoutCodec
import com.capixabaapps.dsxtrose.input.AnalogAxisState
import com.capixabaapps.dsxtrose.input.ConnectedController
import com.capixabaapps.dsxtrose.input.DsLogicalButton
import com.capixabaapps.dsxtrose.input.GamepadInputManager
import com.capixabaapps.dsxtrose.input.GamepadPreset
import com.capixabaapps.dsxtrose.ui.skins.ControllerSkin
import com.capixabaapps.dsxtrose.ui.skins.ControllerSkins
import com.capixabaapps.dsxtrose.ui.skins.PortraitControllerDeck
import com.capixabaapps.dsxtrose.ui.skins.VirtualGamepadEditorCanvas
import com.capixabaapps.dsxtrose.ui.theme.CyanPrimary
import com.capixabaapps.dsxtrose.ui.theme.EmeraldAccent
import com.capixabaapps.dsxtrose.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControllersScreen(
    settings: EmulatorSettings,
    activeSkin: ControllerSkin,
    connectedControllers: List<ConnectedController>,
    gamepadButtonMask: Int,
    axisState: AnalogAxisState,
    lastKeyEventInfo: String?,
    keyMappings: Map<DsLogicalButton, Int>,
    onSelectSkin: (String) -> Unit,
    onImportCustomSkin: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onScaleChange: (Float) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onAutoHideChange: (Boolean) -> Unit,
    onSaveVirtualTransform: (VirtualControlGroup, VirtualControlTransform) -> Unit,
    onResetVirtualLayout: () -> Unit,
    onVirtualSwapChange: (Boolean) -> Unit,
    onVirtualGridSnapChange: (Boolean) -> Unit,
    onBtTuningChange: (deadZone: Float, trigger: Float, analogToDpad: Boolean, rumble: Boolean) -> Unit,
    onApplyPreset: (GamepadPreset) -> Unit,
    onRefreshDevices: () -> Unit,
    onRemapButton: (DsLogicalButton, Int) -> Unit,
    onResetMappings: () -> Unit,
    onSetKeyCaptureListener: (((KeyEvent) -> Boolean)?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var selectedGroup by remember { mutableStateOf(VirtualControlGroup.DPAD) }
    var remappingTarget by remember { mutableStateOf<DsLogicalButton?>(null) }

    val transforms = remember(settings.virtualLayoutRaw) {
        VirtualLayoutCodec.decode(settings.virtualLayoutRaw)
    }

    val availableSkins = remember(settings.customSkinPath, settings.customSkinName) {
        if (settings.customSkinPath != null) {
            ControllerSkins.builtIn + ControllerSkins.resolve("custom", settings.customSkinPath)
        } else {
            ControllerSkins.builtIn
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Controles & Skins",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Remapeamento virtual na tela, Bluetooth e skins",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SecondaryTabRow(selectedTabIndex = selectedSubTab) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text("Virtual") },
                modifier = Modifier.testTag("controllers_tab_virtual"),
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = {
                    Text(
                        if (connectedControllers.isNotEmpty()) "BT (${connectedControllers.size})" else "Bluetooth",
                    )
                },
                modifier = Modifier.testTag("controllers_tab_bt"),
            )
            Tab(
                selected = selectedSubTab == 2,
                onClick = { selectedSubTab = 2 },
                text = { Text("Skins") },
                modifier = Modifier.testTag("controllers_tab_skins"),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (selectedSubTab) {
                0 -> {
                    // Virtual On-Screen Gamepad Remapper
                    item {
                        VirtualGamepadEditorCanvas(
                            skin = activeSkin,
                            transforms = transforms,
                            selectedGroup = selectedGroup,
                            snapToGrid = settings.virtualGridSnap,
                            swapABXY = settings.virtualSwapABXY,
                            onSelectGroup = { selectedGroup = it },
                            onUpdateTransform = onSaveVirtualTransform,
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(VirtualControlGroup.entries) { group ->
                                val selected = selectedGroup == group
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedGroup = group },
                                    label = { Text(group.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = CyanPrimary,
                                    ),
                                )
                            }
                        }
                    }

                    item {
                        val tf = transforms[selectedGroup] ?: VirtualControlTransform()
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = "Editando: ${selectedGroup.label}",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = "Desloc. X:${tf.offsetX.toInt()}dp  Y:${tf.offsetY.toInt()}dp",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanPrimary,
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            onSaveVirtualTransform(
                                                selectedGroup,
                                                VirtualControlTransform(),
                                            )
                                        },
                                    ) {
                                        Text("Centralizar")
                                    }
                                }

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Escala individual", style = MaterialTheme.typography.titleSmall)
                                    Text("${(tf.scale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = CyanPrimary)
                                }
                                Slider(
                                    value = tf.scale,
                                    onValueChange = { s ->
                                        onSaveVirtualTransform(selectedGroup, tf.copy(scale = s))
                                    },
                                    valueRange = 0.7f..1.35f,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Visível na tela", style = MaterialTheme.typography.titleSmall)
                                        Text("Oculta este controle durante o jogo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = tf.visible,
                                        onCheckedChange = { vis ->
                                            onSaveVirtualTransform(selectedGroup, tf.copy(visible = vis))
                                        },
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Inverter A↔B e X↔Y", style = MaterialTheme.typography.titleSmall)
                                        Text("Alterna layout Nintendo DS para estilo Xbox", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = settings.virtualSwapABXY,
                                        onCheckedChange = onVirtualSwapChange,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Alinhar à grade (8 dp)", style = MaterialTheme.typography.titleSmall)
                                    Switch(
                                        checked = settings.virtualGridSnap,
                                        onCheckedChange = onVirtualGridSnapChange,
                                    )
                                }

                                Spacer(Modifier.height(4.dp))
                                OutlinedButton(
                                    onClick = onResetVirtualLayout,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("reset_virtual_layout_button"),
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Restaurar posições padrão")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Bluetooth Joystick Config & Diagnostics
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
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
                                        Icon(
                                            imageVector = if (connectedControllers.isNotEmpty()) Icons.Default.BluetoothConnected else Icons.Default.BluetoothSearching,
                                            contentDescription = null,
                                            tint = if (connectedControllers.isNotEmpty()) EmeraldAccent else CyanPrimary,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text("Joysticks Bluetooth / USB", style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = if (connectedControllers.isNotEmpty()) "${connectedControllers.size} conectado(s)" else "Nenhum controle detectado",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    IconButton(onClick = onRefreshDevices) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Atualizar dispositivos")
                                    }
                                }

                                if (connectedControllers.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    connectedControllers.forEach { dev ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(dev.name, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "ID ${dev.id} • VID:${dev.vendorId.toString(16)} PID:${dev.productId.toString(16)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    text = if (dev.isBluetooth) "BT ATIVO" else "USB ATIVO",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldAccent,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                if (lastKeyEventInfo != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Último sinal: $lastKeyEventInfo",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // Live Analog & Trigger Telemetry Visualizer
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("Calibração de Analógico & Gatilhos", style = MaterialTheme.typography.titleMedium)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // Live analog stick crosshair
                                    Box(
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0A0E14))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val r = size.minDimension / 2f
                                            // Deadzone circle
                                            drawCircle(
                                                color = CyanPrimary.copy(alpha = 0.25f),
                                                radius = r * settings.btAnalogDeadZone,
                                                style = Stroke(width = 1.5f),
                                            )
                                            drawLine(Color(0xFF233043), Offset(r, 0f), Offset(r, size.height))
                                            drawLine(Color(0xFF233043), Offset(0f, r), Offset(size.width, r))
                                            // Live dot
                                            val px = r + (axisState.leftX * (r - 8f))
                                            val py = r + (axisState.leftY * (r - 8f))
                                            drawCircle(
                                                color = if (axisState.leftX != 0f || axisState.leftY != 0f) EmeraldAccent else CyanPrimary,
                                                radius = 7f,
                                                center = Offset(px, py),
                                            )
                                        }
                                    }

                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Gatilho L2 (${(axisState.triggerL * 100).toInt()}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        LinearProgressIndicator(
                                            progress = { axisState.triggerL },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                            color = if (axisState.triggerL >= settings.btTriggerThreshold) EmeraldAccent else CyanPrimary,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        )
                                        Text(
                                            text = "Gatilho R2 (${(axisState.triggerR * 100).toInt()}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        LinearProgressIndicator(
                                            progress = { axisState.triggerR },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                            color = if (axisState.triggerR >= settings.btTriggerThreshold) EmeraldAccent else CyanPrimary,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        )
                                    }
                                }

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Zona morta do analógico", style = MaterialTheme.typography.titleSmall)
                                    Text("${(settings.btAnalogDeadZone * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = CyanPrimary)
                                }
                                Slider(
                                    value = settings.btAnalogDeadZone,
                                    onValueChange = { dz ->
                                        onBtTuningChange(dz, settings.btTriggerThreshold, settings.btAnalogToDpad, settings.btRumbleEnabled)
                                    },
                                    valueRange = 0.10f..0.70f,
                                )

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Sensibilidade dos gatilhos L2/R2", style = MaterialTheme.typography.titleSmall)
                                    Text("${(settings.btTriggerThreshold * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = CyanPrimary)
                                }
                                Slider(
                                    value = settings.btTriggerThreshold,
                                    onValueChange = { th ->
                                        onBtTuningChange(settings.btAnalogDeadZone, th, settings.btAnalogToDpad, settings.btRumbleEnabled)
                                    },
                                    valueRange = 0.15f..0.85f,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Usar analógico esquerdo como D-Pad", style = MaterialTheme.typography.titleSmall)
                                        Text("Converte movimento do stick em direções DS", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = settings.btAnalogToDpad,
                                        onCheckedChange = { v ->
                                            onBtTuningChange(settings.btAnalogDeadZone, settings.btTriggerThreshold, v, settings.btRumbleEnabled)
                                        },
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Ocultar controles virtuais com BT", style = MaterialTheme.typography.titleSmall)
                                        Text("Mostra somente as telas DS quando pareado", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = settings.autoHideTouchOnGamepad, onCheckedChange = onAutoHideChange)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Vibração do joystick (Rumble)", style = MaterialTheme.typography.titleSmall)
                                    Switch(
                                        checked = settings.btRumbleEnabled,
                                        onCheckedChange = { v ->
                                            onBtTuningChange(settings.btAnalogDeadZone, settings.btTriggerThreshold, settings.btAnalogToDpad, v)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Key Remapping Table + Quick Presets
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Mapeamento de Botões", style = MaterialTheme.typography.titleMedium)
                                    TextButton(onClick = onResetMappings) {
                                        Text("Restaurar")
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    GamepadPreset.entries.forEach { preset ->
                                        OutlinedButton(
                                            onClick = { onApplyPreset(preset) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).height(48.dp),
                                        ) {
                                            Text(preset.label, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                DsLogicalButton.entries.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        pair.forEach { button ->
                                            val keyCode = keyMappings[button] ?: button.defaultKeyCode
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                                    .clickable { remappingTarget = button }
                                                    .padding(horizontal = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(button.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = GamepadInputManager.keyCodeDisplayName(keyCode),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CyanPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Skins Studio
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(modifier = Modifier.padding(top = 14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text("Prévia: ${activeSkin.name}", style = MaterialTheme.typography.titleMedium)
                                        Text(activeSkin.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Default.Palette, contentDescription = null, tint = CyanPrimary)
                                }
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                                        .background(Color(0xFF070A0F)),
                                ) {
                                    PortraitControllerDeck(
                                        skin = activeSkin,
                                        opacity = settings.controllerOpacity,
                                        scale = settings.controllerScale,
                                        hapticsEnabled = settings.hapticFeedback,
                                        externalButtonMask = gamepadButtonMask,
                                        onTouchMaskChange = {},
                                        transforms = transforms,
                                        swapABXY = settings.virtualSwapABXY,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Skins Disponíveis", style = MaterialTheme.typography.titleLarge)
                            OutlinedButton(
                                onClick = onImportCustomSkin,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(48.dp).testTag("import_skin_json_button"),
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Importar JSON", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(availableSkins, key = { it.id }) { skin ->
                                val selected = activeSkin.id == skin.id
                                Surface(
                                    onClick = { onSelectSkin(skin.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) CyanPrimary else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier.width(152.dp).testTag("skin_card_${skin.id}"),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Box(Modifier.size(14.dp).clip(CircleShape).background(skin.dpadFill).border(1.dp, skin.dpadBorder, CircleShape))
                                                Box(Modifier.size(14.dp).clip(CircleShape).background(skin.deckAccentLine))
                                                Box(Modifier.size(14.dp).clip(CircleShape).background(skin.buttonAFill).border(1.dp, skin.dpadBorder, CircleShape))
                                            }
                                            if (selected) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = "Skin ativa", tint = CyanPrimary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(skin.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(skin.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Opacidade da skin", style = MaterialTheme.typography.titleSmall)
                                    Text("${(settings.controllerOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = CyanPrimary)
                                }
                                Slider(
                                    value = settings.controllerOpacity,
                                    onValueChange = onOpacityChange,
                                    valueRange = 0.25f..1.0f,
                                )

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Escala global dos botões", style = MaterialTheme.typography.titleSmall)
                                    Text("${(settings.controllerScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = CyanPrimary)
                                }
                                Slider(
                                    value = settings.controllerScale,
                                    onValueChange = onScaleChange,
                                    valueRange = 0.8f..1.25f,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Vibração tátil (Háptica)", style = MaterialTheme.typography.titleSmall)
                                        Text("Pulso curto ao tocar nos botões", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = settings.hapticFeedback, onCheckedChange = onHapticsChange)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    remappingTarget?.let { target ->
        DisposableEffect(target) {
            onSetKeyCaptureListener { event ->
                onRemapButton(target, event.keyCode)
                remappingTarget = null
                true
            }
            onDispose {
                onSetKeyCaptureListener(null)
            }
        }
        AlertDialog(
            onDismissRequest = { remappingTarget = null },
            title = { Text("Mapear botão ${target.label}") },
            text = {
                Text("Pressione qualquer botão no seu controle Bluetooth ou teclado para associar ao botão ${target.label} do Nintendo DS.")
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { remappingTarget = null }) {
                    Text("Cancelar")
                }
            },
        )
    }
}
