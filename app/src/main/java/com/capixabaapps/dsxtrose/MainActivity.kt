package com.capixabaapps.dsxtrose

import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capixabaapps.dsxtrose.ui.MainTab
import com.capixabaapps.dsxtrose.ui.MainViewModel
import com.capixabaapps.dsxtrose.ui.screens.BiosManagerScreen
import com.capixabaapps.dsxtrose.ui.screens.ControllersScreen
import com.capixabaapps.dsxtrose.ui.screens.EmulatorScreen
import com.capixabaapps.dsxtrose.ui.screens.LibraryScreen
import com.capixabaapps.dsxtrose.ui.screens.ManagerScreen
import com.capixabaapps.dsxtrose.ui.screens.RomDetailSheet
import com.capixabaapps.dsxtrose.ui.screens.SettingsScreen
import com.capixabaapps.dsxtrose.ui.theme.CyanPrimary
import com.capixabaapps.dsxtrose.ui.theme.DsperateTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DsperateTheme(darkTheme = true) {
                DsperateAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (viewModel.gamepadManager.handleKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (viewModel.gamepadManager.handleGenericMotionEvent(event)) {
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }
}

private data class NavItem(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val navItems = listOf(
    NavItem(MainTab.LIBRARY, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_library"),
    NavItem(MainTab.CONTROLLERS, Icons.Filled.Gamepad, Icons.Outlined.Gamepad, "nav_controllers"),
    NavItem(MainTab.MANAGER, Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks, "nav_manager"),
    NavItem(MainTab.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
)

@Composable
private fun DsperateAppRoot(viewModel: MainViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val showBiosManager by viewModel.showBiosManager.collectAsStateWithLifecycle()
    val biosStates by viewModel.biosStates.collectAsStateWithLifecycle()
    val biosIniPreview by viewModel.biosIniPreview.collectAsStateWithLifecycle()
    val isVerifyingBios by viewModel.isVerifyingBios.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val filteredRoms by viewModel.filteredRoms.collectAsStateWithLifecycle()
    val allRoms by viewModel.allRoms.collectAsStateWithLifecycle()
    val lastPlayedRom by viewModel.lastPlayedRom.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeFilter by viewModel.activeFilter.collectAsStateWithLifecycle()
    val connectedControllers by viewModel.connectedControllers.collectAsStateWithLifecycle()
    val gamepadButtonMask by viewModel.gamepadButtonMask.collectAsStateWithLifecycle()
    val gamepadAxisState by viewModel.gamepadAxisState.collectAsStateWithLifecycle()
    val lastKeyEventInfo by viewModel.lastKeyEventInfo.collectAsStateWithLifecycle()
    val keyMappings by viewModel.keyMappings.collectAsStateWithLifecycle()
    val activeSkin by viewModel.activeSkin.collectAsStateWithLifecycle()
    val allCheats by viewModel.allCheats.collectAsStateWithLifecycle()
    val allSaveStates by viewModel.allSaveStates.collectAsStateWithLifecycle()
    val totalCheatCount by viewModel.totalCheatCount.collectAsStateWithLifecycle()
    val detailRom by viewModel.selectedRomForDetail.collectAsStateWithLifecycle()
    val detailCheats by viewModel.detailCheats.collectAsStateWithLifecycle()
    val detailSaveStates by viewModel.detailSaveStates.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val sessionCheats by viewModel.sessionCheats.collectAsStateWithLifecycle()
    val sessionSaveStates by viewModel.sessionSaveStates.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // SAF Launchers (zero broad storage permissions — Google Play compliant)
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) viewModel.onRomFolderPicked(uri)
    }

    val singleRomPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importSingleRom(uri)
    }

    val usrCheatPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importUsrCheat(uri, detailRom?.gameCode)
        }
    }

    val skinJsonPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importCustomSkin(uri)
    }

    // Optional auto-sync on startup once folder is configured
    LaunchedEffect(settings.romFolderUri, settings.autoSyncOnLaunch) {
        if (settings.autoSyncOnLaunch && settings.romFolderUri != null && settings.lastSyncTimestamp > 0L) {
            val elapsed = System.currentTimeMillis() - settings.lastSyncTimestamp
            if (elapsed > 60_000L * 10) {
                viewModel.syncCurrentFolder()
            }
        }
    }

    val currentSession = activeSession
    if (currentSession != null) {
        EmulatorScreen(
            session = currentSession,
            repository = viewModel.repository,
            settings = settings,
            activeSkin = activeSkin,
            cheats = sessionCheats,
            saveStates = sessionSaveStates,
            gamepadButtonMask = gamepadButtonMask,
            hasConnectedGamepad = connectedControllers.isNotEmpty(),
            onSelectSkin = viewModel::saveSkinId,
            onLayoutChange = viewModel::saveLayoutMode,
            onSwapScreensChange = viewModel::saveSwapScreens,
            onToggleCheat = viewModel::toggleCheat,
            onAddCheat = { name, code -> viewModel.addCheat(currentSession.rom.gameCode, name, code) },
            onNotify = viewModel::notifyMessage,
            onExit = viewModel::exitEmulator,
        )
        return
    }

    if (selectedTab != MainTab.LIBRARY && !showBiosManager) {
        BackHandler {
            viewModel.selectTab(MainTab.LIBRARY)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        navItems.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label,
                                    )
                                },
                                label = { Text(item.tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanPrimary,
                                    selectedTextColor = CyanPrimary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(item.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navItems.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label,
                                    )
                                },
                                label = { Text(item.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyanPrimary,
                                    selectedTextColor = CyanPrimary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(item.tag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        MainTab.LIBRARY -> {
                            LibraryScreen(
                                roms = filteredRoms,
                                allRomsCount = allRoms.size,
                                lastPlayedRom = lastPlayedRom,
                                settings = settings,
                                syncState = syncState,
                                searchQuery = searchQuery,
                                activeFilter = activeFilter,
                                connectedControllers = connectedControllers,
                                isNativeCoreLoaded = viewModel.isNativeCoreLoaded,
                                onSearchChange = viewModel::setSearchQuery,
                                onFilterChange = viewModel::setFilter,
                                onToggleGridMode = viewModel::saveGridViewMode,
                                onPickFolder = { folderPicker.launch(null) },
                                onSyncFolder = viewModel::syncCurrentFolder,
                                onPickSingleRom = {
                                    singleRomPicker.launch(arrayOf("*/*"))
                                },
                                onLaunchRom = { rom -> viewModel.launchRom(rom) },
                                onOpenRomDetail = viewModel::openRomDetail,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onLaunchBootDiagnostics = viewModel::launchBootDiagnostics,
                            )
                        }

                        MainTab.CONTROLLERS -> {
                            ControllersScreen(
                                settings = settings,
                                activeSkin = activeSkin,
                                connectedControllers = connectedControllers,
                                gamepadButtonMask = gamepadButtonMask,
                                axisState = gamepadAxisState,
                                lastKeyEventInfo = lastKeyEventInfo,
                                keyMappings = keyMappings,
                                onSelectSkin = viewModel::saveSkinId,
                                onImportCustomSkin = { skinJsonPicker.launch(arrayOf("application/json", "*/*")) },
                                onOpacityChange = viewModel::saveOpacity,
                                onScaleChange = viewModel::saveScale,
                                onHapticsChange = viewModel::saveHaptics,
                                onAutoHideChange = viewModel::saveAutoHideTouch,
                                onSaveVirtualTransform = viewModel::saveVirtualTransform,
                                onResetVirtualLayout = viewModel::resetVirtualLayout,
                                onVirtualSwapChange = viewModel::saveVirtualSwapABXY,
                                onVirtualGridSnapChange = viewModel::saveVirtualGridSnap,
                                onBtTuningChange = viewModel::saveBtJoystickTuning,
                                onApplyPreset = viewModel::applyGamepadPreset,
                                onRefreshDevices = { viewModel.gamepadManager.refreshDevices() },
                                onRemapButton = viewModel::remapButton,
                                onResetMappings = viewModel::resetKeyMappings,
                                onSetKeyCaptureListener = { viewModel.gamepadManager.setCaptureKeyListener(it) },
                            )
                        }

                        MainTab.MANAGER -> {
                            ManagerScreen(
                                roms = viewModel.romRecords.collectAsStateWithLifecycle().value,
                                allCheats = allCheats,
                                allStates = allSaveStates,
                                settings = settings,
                                onMasterCheatsChange = viewModel::saveMasterCheats,
                                onImportUsrCheat = { usrCheatPicker.launch(arrayOf("*/*")) },
                                onAddCheat = viewModel::addCheat,
                                onUpdateCheat = viewModel::updateCheat,
                                onToggleCheat = viewModel::toggleCheat,
                                onDeleteCheat = viewModel::deleteCheat,
                                onDisableAllCheats = viewModel::disableAllCheats,
                                onLoadSaveState = viewModel::launchSaveStateByCode,
                                onDeleteSaveState = viewModel::deleteSaveState,
                            )
                        }

                        MainTab.SETTINGS -> {
                            if (showBiosManager) {
                                BiosManagerScreen(
                                    biosStates = biosStates,
                                    iniPreview = biosIniPreview,
                                    isVerifying = isVerifyingBios,
                                    onBack = viewModel::closeBiosManager,
                                    onImportFile = viewModel::importBiosFile,
                                    onVerifyAll = { viewModel.verifyAllBios(silent = false) },
                                    onRemoveFile = viewModel::removeBiosFile,
                                )
                            } else {
                                SettingsScreen(
                                    settings = settings,
                                    coreBackendType = viewModel.coreBackendType,
                                    isNativeCoreLoaded = viewModel.isNativeCoreLoaded,
                                    totalCheatCount = totalCheatCount,
                                    biosStates = biosStates,
                                    onOpenBiosManager = viewModel::openBiosManager,
                                    onPickFolder = { folderPicker.launch(null) },
                                onSyncFolder = viewModel::syncCurrentFolder,
                                onClearFolder = viewModel::clearRomFolder,
                                onAutoSyncChange = viewModel::saveAutoSyncOnLaunch,
                                onImportUsrCheat = { usrCheatPicker.launch(arrayOf("*/*")) },
                                onMasterCheatsChange = viewModel::saveMasterCheats,
                                onAutoSaveChange = viewModel::saveAutoSave,
                                onLayoutChange = viewModel::saveLayoutMode,
                                onFilterChange = viewModel::saveScreenFilter,
                                onShowFpsChange = viewModel::saveShowFps,
                                onFastForwardChange = viewModel::saveFastForward,
                                onLightModeChange = viewModel::setLightMode,
                                onCoreOptionsChange = viewModel::saveCoreOptions,
                                onAudioChange = viewModel::saveAudio,
                                onLaunchBootDiagnostics = viewModel::launchBootDiagnostics,
                            )
                            }
                        }
                    }
                }
            }
        }
    }

    detailRom?.let { rom ->
        RomDetailSheet(
            rom = rom,
            cheats = detailCheats,
            saveStates = detailSaveStates,
            onDismiss = viewModel::closeRomDetail,
            onPlay = { loadSlot -> viewModel.launchRom(rom, loadSlot) },
            onPickCustomCover = { uri -> viewModel.updateCoverForRom(rom, uri) },
            onAddCheat = { name, code -> viewModel.addCheat(rom.gameCode, name, code) },
            onToggleCheat = viewModel::toggleCheat,
            onDeleteCheat = viewModel::deleteCheat,
            onImportUsrCheat = { usrCheatPicker.launch(arrayOf("*/*")) },
            onSavePerGame = { autoSave, jit, frameSkip ->
                viewModel.updatePerGameSettings(
                    romId = rom.id,
                    layout = rom.preferredLayout,
                    skinId = rom.preferredSkinId,
                    autoSave = autoSave,
                    jit = jit,
                    frameSkip = frameSkip,
                )
            },
            onRemoveRom = { viewModel.removeRom(rom) },
        )
    }
}
