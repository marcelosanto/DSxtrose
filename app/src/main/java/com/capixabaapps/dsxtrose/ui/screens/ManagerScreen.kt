package com.capixabaapps.dsxtrose.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.capixabaapps.dsxtrose.data.db.saveKey
import com.capixabaapps.dsxtrose.data.db.SaveStateEntity
import com.capixabaapps.dsxtrose.data.prefs.EmulatorSettings
import com.capixabaapps.dsxtrose.ui.theme.AmberAccent
import com.capixabaapps.dsxtrose.ui.theme.CyanPrimary
import com.capixabaapps.dsxtrose.ui.theme.EmeraldAccent
import com.capixabaapps.dsxtrose.ui.theme.JetBrainsMonoFontFamily
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerScreen(
    roms: List<RomEntity>,
    allCheats: List<CheatEntity>,
    allStates: List<SaveStateEntity>,
    settings: EmulatorSettings,
    onMasterCheatsChange: (Boolean) -> Unit,
    onImportUsrCheat: () -> Unit,
    onAddCheat: (gameCode: String, name: String, code: String, folder: String) -> Unit,
    onUpdateCheat: (CheatEntity, name: String, code: String, folder: String) -> Unit,
    onToggleCheat: (CheatEntity) -> Unit,
    onDeleteCheat: (CheatEntity) -> Unit,
    onDisableAllCheats: (gameCode: String) -> Unit,
    onLoadSaveState: (SaveStateEntity) -> Unit,
    onDeleteSaveState: (SaveStateEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedGameFilter by remember { mutableStateOf<String?>(null) }
    var cheatSearch by remember { mutableStateOf("") }
    var showAddCheatDialog by remember { mutableStateOf(false) }
    var editingCheat by remember { mutableStateOf<CheatEntity?>(null) }
    var pendingDeleteState by remember { mutableStateOf<SaveStateEntity?>(null) }

    val romTitlesByKey = remember(roms) {
        roms.associate { it.saveKey to it.title }
    }

    val stateGameCodes = remember(allStates) {
        allStates.map { it.gameCode }.distinct().sorted()
    }
    val cheatGameCodes = remember(allCheats, roms) {
        (allCheats.map { it.gameCode } + roms.map { it.gameCode }).distinct().sorted()
    }

    val visibleStates = remember(allStates, selectedGameFilter) {
        if (selectedGameFilter == null) allStates
        else allStates.filter { it.gameCode == selectedGameFilter }
    }

    val visibleCheats = remember(allCheats, selectedGameFilter, cheatSearch) {
        val q = cheatSearch.trim().lowercase()
        allCheats.filter { cheat ->
            val matchGame = selectedGameFilter == null || cheat.gameCode == selectedGameFilter
            val matchQuery = q.isEmpty() ||
                cheat.name.lowercase().contains(q) ||
                cheat.gameCode.lowercase().contains(q) ||
                cheat.folderName.lowercase().contains(q)
            matchGame && matchQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Gerenciador",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Save states com miniaturas e banco de cheats Action Replay",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = {
                    selectedTab = 0
                    selectedGameFilter = null
                },
                text = { Text("Save States (${allStates.size})") },
                modifier = Modifier.testTag("manager_tab_states"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = {
                    selectedTab = 1
                    selectedGameFilter = null
                },
                text = { Text("Cheats (${allCheats.count { it.enabled }}/${allCheats.size})") },
                modifier = Modifier.testTag("manager_tab_cheats"),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (selectedTab) {
                0 -> {
                    // Save States Summary KPIs
                    item {
                        val totalBytes = allStates.sumOf { it.sizeBytes }
                        val autoCount = allStates.count { it.isAutoSave }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ManagerStatCard(
                                label = "Total",
                                value = "${allStates.size}",
                                accent = CyanPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            ManagerStatCard(
                                label = "Auto-Saves",
                                value = "$autoCount",
                                accent = AmberAccent,
                                modifier = Modifier.weight(1f),
                            )
                            ManagerStatCard(
                                label = "Espaço",
                                value = formatFileSize(totalBytes),
                                accent = EmeraldAccent,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (stateGameCodes.isNotEmpty()) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedGameFilter == null,
                                        onClick = { selectedGameFilter = null },
                                        label = { Text("Todos") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = CyanPrimary,
                                        ),
                                    )
                                }
                                items(stateGameCodes) { code ->
                                    FilterChip(
                                        selected = selectedGameFilter == code,
                                        onClick = { selectedGameFilter = code },
                                        label = { Text(code, fontFamily = JetBrainsMonoFontFamily) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = CyanPrimary,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    if (visibleStates.isEmpty()) {
                        item {
                            ManagerEmptyCard(
                                icon = { Icon(Icons.Default.Save, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(36.dp)) },
                                title = "Nenhum save state ainda",
                                message = "Inicie qualquer jogo e use o Salvamento Rápido ou aguarde o Auto-Save automático para gerenciar seus slots aqui.",
                            )
                        }
                    } else {
                        items(visibleStates, key = { it.id }) { state ->
                            val romTitle = romTitlesByKey[state.saveKey] ?: "${state.gameCode} • sem vínculo"
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 80.dp, height = 60.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF070A0F))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (state.thumbnailPath != null && File(state.thumbnailPath).exists()) {
                                            AsyncImage(
                                                model = File(state.thumbnailPath),
                                                contentDescription = "Miniatura ${state.label}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.matchParentSize(),
                                            )
                                        } else {
                                            Text(
                                                text = if (state.isAutoSave) "AUTO" else "S${state.slot}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (state.isAutoSave) AmberAccent else CyanPrimary,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Surface(
                                                color = if (state.isAutoSave) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(6.dp),
                                            ) {
                                                Text(
                                                    text = if (state.isAutoSave) "AUTO" else "SLOT ${state.slot}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (state.isAutoSave) AmberAccent else CyanPrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                            Text(
                                                text = state.gameCode,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = romTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${formatShortDate(state.updatedAt)} • ${state.layoutMode} • ${formatFileSize(state.sizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { pendingDeleteState = state }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Excluir save state", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onLoadSaveState(state) }) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Carregar save state", tint = CyanPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Cheats Master Bar + Actions
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Cheats ativos globalmente", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${allCheats.count { it.enabled }} ativado(s) de ${allCheats.size}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(checked = settings.masterCheatsEnabled, onCheckedChange = onMasterCheatsChange)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { showAddCheatDialog = true },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("manager_add_cheat_button"),
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Novo cheat")
                                    }
                                    OutlinedButton(
                                        onClick = onImportUsrCheat,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("manager_import_usrcheat_button"),
                                    ) {
                                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("usrcheat.dat")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = cheatSearch,
                            onValueChange = { cheatSearch = it },
                            placeholder = { Text("Buscar cheat por nome, pasta ou código...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (cheatSearch.isNotEmpty()) {
                                    IconButton(onClick = { cheatSearch = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Limpar")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (cheatGameCodes.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                LazyRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    item {
                                        FilterChip(
                                            selected = selectedGameFilter == null,
                                            onClick = { selectedGameFilter = null },
                                            label = { Text("Todos") },
                                        )
                                    }
                                    items(cheatGameCodes) { code ->
                                        FilterChip(
                                            selected = selectedGameFilter == code,
                                            onClick = { selectedGameFilter = code },
                                            label = { Text(code, fontFamily = JetBrainsMonoFontFamily) },
                                        )
                                    }
                                }
                                if (selectedGameFilter != null) {
                                    TextButton(onClick = { onDisableAllCheats(selectedGameFilter!!) }) {
                                        Text("Desativar")
                                    }
                                }
                            }
                        }
                    }

                    if (visibleCheats.isEmpty()) {
                        item {
                            ManagerEmptyCard(
                                icon = { Icon(Icons.Default.Code, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(36.dp)) },
                                title = "Nenhum cheat cadastrado",
                                message = "Adicione códigos Action Replay DS manualmente ou importe um arquivo usrcheat.dat compatível.",
                            )
                        }
                    } else {
                        items(visibleCheats, key = { it.id }) { cheat ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (cheat.enabled) EmeraldAccent.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = cheat.gameCode,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyanPrimary,
                                            )
                                            Text(
                                                text = "• ${cheat.folderName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = cheat.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (cheat.enabled) EmeraldAccent else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = cheat.code.lines().firstOrNull().orEmpty(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { editingCheat = cheat }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar cheat", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteCheat(cheat) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Excluir cheat", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = cheat.enabled, onCheckedChange = { onToggleCheat(cheat) })
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddCheatDialog) {
        FullCheatEditorDialog(
            title = "Novo Cheat Action Replay",
            initialGameCode = selectedGameFilter ?: roms.firstOrNull()?.gameCode ?: "DSPR",
            initialName = "",
            initialFolder = "Manual",
            initialCode = "",
            allowEditGameCode = true,
            onDismiss = { showAddCheatDialog = false },
            onConfirm = { code, name, arCode, folder ->
                onAddCheat(code.uppercase(), name, arCode, folder)
                showAddCheatDialog = false
            },
        )
    }

    editingCheat?.let { cheat ->
        FullCheatEditorDialog(
            title = "Editar Cheat (${cheat.gameCode})",
            initialGameCode = cheat.gameCode,
            initialName = cheat.name,
            initialFolder = cheat.folderName,
            initialCode = cheat.code,
            allowEditGameCode = false,
            onDismiss = { editingCheat = null },
            onConfirm = { _, name, arCode, folder ->
                onUpdateCheat(cheat, name, arCode, folder)
                editingCheat = null
            },
        )
    }

    pendingDeleteState?.let { state ->
        AlertDialog(
            onDismissRequest = { pendingDeleteState = null },
            title = { Text("Excluir save state?") },
            text = { Text("Isso removerá ${state.label} do jogo ${state.gameCode} permanentemente.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteSaveState(state)
                    pendingDeleteState = null
                }) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteState = null }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun ManagerStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(value, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.titleMedium, color = accent)
        }
    }
}

@Composable
private fun ManagerEmptyCard(
    icon: @Composable () -> Unit,
    title: String,
    message: String,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            icon()
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FullCheatEditorDialog(
    title: String,
    initialGameCode: String,
    initialName: String,
    initialFolder: String,
    initialCode: String,
    allowEditGameCode: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (gameCode: String, name: String, arCode: String, folder: String) -> Unit,
) {
    var gameCode by remember { mutableStateOf(initialGameCode) }
    var name by remember { mutableStateOf(initialName) }
    var folder by remember { mutableStateOf(initialFolder) }
    var code by remember { mutableStateOf(initialCode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (allowEditGameCode) {
                    OutlinedTextField(
                        value = gameCode,
                        onValueChange = { gameCode = it.take(4).uppercase() },
                        label = { Text("Código do Jogo (4 letras)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do cheat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = folder,
                    onValueChange = { folder = it },
                    label = { Text("Categoria / Pasta") },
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
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(gameCode.ifBlank { "DSPR" }, name, code, folder) }) {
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
