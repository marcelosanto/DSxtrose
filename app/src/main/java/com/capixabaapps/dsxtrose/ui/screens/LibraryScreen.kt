package com.capixabaapps.dsxtrose.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.capixabaapps.dsxtrose.R
import com.capixabaapps.dsxtrose.data.db.RomEntity
import com.capixabaapps.dsxtrose.data.prefs.EmulatorSettings
import com.capixabaapps.dsxtrose.input.ConnectedController
import com.capixabaapps.dsxtrose.ui.LibraryFilter
import com.capixabaapps.dsxtrose.ui.SyncProgressState
import com.capixabaapps.dsxtrose.ui.theme.CyanPrimary
import com.capixabaapps.dsxtrose.ui.theme.EmeraldAccent
import com.capixabaapps.dsxtrose.ui.theme.JetBrainsMonoFontFamily
import com.capixabaapps.dsxtrose.ui.theme.SpaceGroteskFontFamily
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    roms: List<RomEntity>,
    allRomsCount: Int,
    lastPlayedRom: RomEntity?,
    settings: EmulatorSettings,
    syncState: SyncProgressState,
    searchQuery: String,
    activeFilter: LibraryFilter,
    connectedControllers: List<ConnectedController>,
    isNativeCoreLoaded: Boolean,
    onSearchChange: (String) -> Unit,
    onFilterChange: (LibraryFilter) -> Unit,
    onToggleGridMode: (Boolean) -> Unit,
    onPickFolder: () -> Unit,
    onSyncFolder: () -> Unit,
    onPickSingleRom: () -> Unit,
    onLaunchRom: (RomEntity) -> Unit,
    onOpenRomDetail: (RomEntity) -> Unit,
    onToggleFavorite: (RomEntity) -> Unit,
    onLaunchBootDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Top Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isNativeCoreLoaded) EmeraldAccent else CyanPrimary),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "DSxtrose",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (connectedControllers.isNotEmpty()) {
                            "BT: ${connectedControllers.first().name.take(20)}"
                        } else {
                            if (isNativeCoreLoaded) "Core nativo ativo" else "Ponte DSperate pronta"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (connectedControllers.isNotEmpty()) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { searchExpanded = !searchExpanded },
                    modifier = Modifier.testTag("library_search_button"),
                ) {
                    Icon(
                        imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = "Buscar ROMs",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(
                    onClick = { onToggleGridMode(!settings.viewGridMode) },
                    modifier = Modifier.testTag("library_view_toggle"),
                ) {
                    Icon(
                        imageVector = if (settings.viewGridMode) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                        contentDescription = "Alternar visualização grade ou lista",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(
                    onClick = {
                        if (settings.romFolderUri != null) onSyncFolder() else onPickFolder()
                    },
                    modifier = Modifier.testTag("library_sync_button"),
                ) {
                    Icon(
                        imageVector = if (settings.romFolderUri != null) Icons.Default.Sync else Icons.Default.FolderOpen,
                        contentDescription = "Sincronizar pasta de ROMs",
                        tint = CyanPrimary,
                    )
                }
            }
        }

        // Expandable search bar
        AnimatedVisibility(visible = searchExpanded || searchQuery.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Buscar por título ou código...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpar busca")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanPrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("library_search_input"),
            )
        }

        // Sync progress indicator
        AnimatedVisibility(visible = syncState.isSyncing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = syncState.statusText.ifBlank { "Sincronizando..." },
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (syncState.total > 0) {
                        Text(
                            text = "${syncState.current}/${syncState.total}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                val progress = if (syncState.total > 0) syncState.current.toFloat() / syncState.total else 0f
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = CyanPrimary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
            }
        }

        if (allRomsCount == 0 && !syncState.isSyncing) {
            // Empty First-Launch Library
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    HeroBannerCard(
                        folderName = settings.romFolderDisplayName,
                        lastSyncTs = settings.lastSyncTimestamp,
                        connectedCount = connectedControllers.size,
                        lastPlayedRom = null,
                        onPrimaryAction = onPickFolder,
                        onSecondaryAction = onPickSingleRom,
                        onResume = {},
                    )
                }
                item {
                    EmptyLibraryCard(
                        onPickFolder = onPickFolder,
                        onPickSingleRom = onPickSingleRom,
                        onLaunchBootDiagnostics = onLaunchBootDiagnostics,
                    )
                }
            }
        } else {
            // Filter Row + ROM Grid / List
            Column(modifier = Modifier.fillMaxSize()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(LibraryFilter.entries) { filter ->
                        val selected = activeFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterChange(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outline,
                                selectedBorderColor = CyanPrimary.copy(alpha = 0.6f),
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                        )
                    }
                }

                if (settings.viewGridMode) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            HeroBannerCard(
                                folderName = settings.romFolderDisplayName,
                                lastSyncTs = settings.lastSyncTimestamp,
                                connectedCount = connectedControllers.size,
                                lastPlayedRom = lastPlayedRom,
                                onPrimaryAction = if (settings.romFolderUri != null) onSyncFolder else onPickFolder,
                                onSecondaryAction = onPickSingleRom,
                                onResume = { rom -> onLaunchRom(rom) },
                            )
                        }
                        if (roms.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Nenhum jogo corresponde ao filtro atual.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            items(roms, key = { it.id }) { rom ->
                                RomGridCard(
                                    rom = rom,
                                    onClick = { onOpenRomDetail(rom) },
                                    onQuickPlay = { onLaunchRom(rom) },
                                    onToggleFavorite = { onToggleFavorite(rom) },
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            HeroBannerCard(
                                folderName = settings.romFolderDisplayName,
                                lastSyncTs = settings.lastSyncTimestamp,
                                connectedCount = connectedControllers.size,
                                lastPlayedRom = lastPlayedRom,
                                onPrimaryAction = if (settings.romFolderUri != null) onSyncFolder else onPickFolder,
                                onSecondaryAction = onPickSingleRom,
                                onResume = { rom -> onLaunchRom(rom) },
                            )
                        }
                        items(roms, key = { it.id }) { rom ->
                            RomListRow(
                                rom = rom,
                                onClick = { onOpenRomDetail(rom) },
                                onQuickPlay = { onLaunchRom(rom) },
                                onToggleFavorite = { onToggleFavorite(rom) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    folderName: String?,
    lastSyncTs: Long,
    connectedCount: Int,
    lastPlayedRom: RomEntity?,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit,
    onResume: (RomEntity) -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_handheld)
    } else null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = R.drawable.img_hero_handheld,
                contentDescription = "Banner de console portátil de tela dupla DSxtrose",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Legible dark directional scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xF00A0E14),
                                0.56f to Color(0xCC0A0E14),
                                1.0f to Color(0x330A0E14),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = if (folderName != null) "PASTA: ${folderName.take(16)}" else "NDS / DSi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    if (connectedCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Default.Gamepad,
                                    contentDescription = "Controle conectado",
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "$connectedCount BT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldAccent,
                                )
                            }
                        }
                    }
                }

                Column {
                    Text(
                        text = lastPlayedRom?.title ?: "Sincronize suas ROMs",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = when {
                        lastPlayedRom != null -> "${lastPlayedRom.gameCode} • Auto-save pronto"
                        lastSyncTs > 0L -> "Sincronizado em ${formatShortDate(lastSyncTs)}"
                        else -> "Suporte a .nds, .zip, capas e usrcheat.dat"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB5C4D6),
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (lastPlayedRom != null) {
                            Button(
                                onClick = { onResume(lastPlayedRom) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF001C24)),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("hero_resume_button"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Retomar", style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Button(
                                onClick = onPrimaryAction,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF001C24)),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("hero_open_folder_button"),
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (folderName != null) "Sincronizar" else "Abrir pasta",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onSecondaryAction,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("hero_open_rom_button"),
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ROM", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    onPickFolder: () -> Unit,
    onPickSingleRom: () -> Unit,
    onLaunchBootDiagnostics: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_cartridge)
    } else null

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AsyncImage(
                model = R.drawable.img_empty_cartridge,
                contentDescription = "Cartucho DS vazio",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Nenhuma ROM sincronizada",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Selecione a pasta onde guarda seus arquivos .nds ou .zip. O DSxtrose lê o ícone interno do cartucho, associa capas da pasta e importa usrcheat.dat automaticamente.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onPickFolder,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_pick_folder_button"),
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Selecionar pasta de ROMs")
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPickSingleRom,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_pick_rom_button"),
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Abrir .nds", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onLaunchBootDiagnostics,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_boot_test_button"),
                ) {
                    Icon(Icons.Default.Memory, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Testar tela", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun RomGridCard(
    rom: RomEntity,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("rom_card_${rom.gameCode}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.92f)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                RomCoverArtwork(
                    rom = rom,
                    modifier = Modifier.fillMaxSize(),
                )
                // Platform badge top-left
                Surface(
                    color = Color(0xCC0A0E14),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = rom.platformBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (rom.isDsiEnhanced) EmeraldAccent else CyanPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                // Favorite icon top-right
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Icon(
                        imageVector = if (rom.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favoritar ${rom.title}",
                        tint = if (rom.isFavorite) CyanPrimary else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                // Quick-play floating badge bottom-right
                Surface(
                    onClick = onQuickPlay,
                    shape = CircleShape,
                    color = CyanPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(48.dp)
                        .testTag("quick_play_${rom.gameCode}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Iniciar ${rom.title} rapidamente",
                            tint = Color(0xFF001C24),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = rom.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = rom.gameCode,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary,
                    )
                    Text(
                        text = formatFileSize(rom.fileSizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun RomListRow(
    rom: RomEntity,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("rom_row_${rom.gameCode}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RomCoverArtwork(
                rom = rom,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rom.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${rom.gameCode} • ${rom.region} • ${rom.platformBadge} • ${formatFileSize(rom.fileSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (rom.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favoritar",
                    tint = if (rom.isFavorite) CyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onQuickPlay) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Jogar ${rom.title}",
                    tint = CyanPrimary,
                )
            }
        }
    }
}

@Composable
fun RomCoverArtwork(
    rom: RomEntity,
    modifier: Modifier = Modifier,
) {
    val coverPath = rom.customCoverPath ?: rom.folderCoverPath
    val iconPath = rom.iconPath
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_cover_placeholder)
    } else null

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (coverPath != null && File(coverPath).exists()) {
            AsyncImage(
                model = File(coverPath),
                contentDescription = "Capa de ${rom.title}",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AsyncImage(
                model = R.drawable.img_cover_placeholder,
                contentDescription = "Capa padrão de ${rom.title}",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (iconPath != null && File(iconPath).exists()) {
                Surface(
                    color = Color(0xCC0D131D),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .size(64.dp)
                        .border(1.dp, CyanPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                ) {
                    AsyncImage(
                        model = File(iconPath),
                        contentDescription = "Ícone do cartucho ${rom.title}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                    )
                }
            }
        }
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.ROOT, "%.1f MB", mb)
    else "${bytes / 1024} KB"
}

fun formatShortDate(timestamp: Long): String {
    if (timestamp <= 0L) return "Nunca"
    return SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(timestamp))
}
