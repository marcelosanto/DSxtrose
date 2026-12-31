package com.capixabaapps.dsxtrose.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.capixabaapps.dsxtrose.DsperateApp
import com.capixabaapps.dsxtrose.core.BiosFileState
import com.capixabaapps.dsxtrose.core.BiosFileType
import com.capixabaapps.dsxtrose.core.BiosStatus
import com.capixabaapps.dsxtrose.core.CoreBackendType
import com.capixabaapps.dsxtrose.core.FolderSyncSummary
import com.capixabaapps.dsxtrose.core.UsrCheatParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.capixabaapps.dsxtrose.data.db.CheatEntity
import com.capixabaapps.dsxtrose.data.db.RomEntity
import com.capixabaapps.dsxtrose.data.db.saveKey
import com.capixabaapps.dsxtrose.core.libraryRoms
import kotlinx.coroutines.flow.map
import com.capixabaapps.dsxtrose.data.db.SaveStateEntity
import com.capixabaapps.dsxtrose.data.prefs.EmulatorSettings
import com.capixabaapps.dsxtrose.data.prefs.ScreenFilterMode
import com.capixabaapps.dsxtrose.data.prefs.ScreenLayoutMode
import com.capixabaapps.dsxtrose.data.prefs.VirtualControlGroup
import com.capixabaapps.dsxtrose.data.prefs.VirtualControlTransform
import com.capixabaapps.dsxtrose.data.prefs.VirtualLayoutCodec
import com.capixabaapps.dsxtrose.input.DsLogicalButton
import com.capixabaapps.dsxtrose.input.GamepadPreset
import com.capixabaapps.dsxtrose.ui.skins.ControllerSkin
import com.capixabaapps.dsxtrose.ui.skins.ControllerSkins
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    LIBRARY("Biblioteca"),
    CONTROLLERS("Controles"),
    MANAGER("Gerenciar"),
    SETTINGS("Ajustes"),
}

enum class LibraryFilter(val label: String) {
    ALL("Todos"),
    FAVORITES("Favoritos"),
    RECENT("Recentes"),
    DSI("DSi"),
}

enum class LibrarySort(val label: String) {
    RECENT("Recentes"),
    TITLE("Título A–Z"),
    SIZE("Tamanho"),
}

data class SyncProgressState(
    val isSyncing: Boolean = false,
    val current: Int = 0,
    val total: Int = 0,
    val statusText: String = "",
    val lastSummary: FolderSyncSummary? = null,
)

data class EmulatorSession(
    val rom: RomEntity,
    val initialLoadSlot: Int? = null,
    val sessionStartedAt: Long = System.currentTimeMillis(),
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as DsperateApp).container
    val repository = container.repository
    val preferences = container.preferences
    val gamepadManager = container.gamepadManager
    val biosManager = container.biosManager

    val isNativeCoreLoaded: Boolean = true // core DSperate real via JNI (libdsxtrose.so)
    val coreBackendType: CoreBackendType = CoreBackendType.NATIVE_DSPERATE

    private val _selectedTab = MutableStateFlow(MainTab.LIBRARY)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _showBiosManager = MutableStateFlow(false)
    val showBiosManager: StateFlow<Boolean> = _showBiosManager.asStateFlow()

    private val _biosStates = MutableStateFlow<List<BiosFileState>>(emptyList())
    val biosStates: StateFlow<List<BiosFileState>> = _biosStates.asStateFlow()

    private val _biosIniPreview = MutableStateFlow("[paths]")
    val biosIniPreview: StateFlow<String> = _biosIniPreview.asStateFlow()

    private val _isVerifyingBios = MutableStateFlow(false)
    val isVerifyingBios: StateFlow<Boolean> = _isVerifyingBios.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeFilter = MutableStateFlow(LibraryFilter.ALL)
    val activeFilter: StateFlow<LibraryFilter> = _activeFilter.asStateFlow()

    private val _activeSort = MutableStateFlow(LibrarySort.RECENT)
    val activeSort: StateFlow<LibrarySort> = _activeSort.asStateFlow()

    private val _syncState = MutableStateFlow(SyncProgressState())
    val syncState: StateFlow<SyncProgressState> = _syncState.asStateFlow()

    private val _selectedRomForDetail = MutableStateFlow<RomEntity?>(null)
    val selectedRomForDetail: StateFlow<RomEntity?> = _selectedRomForDetail.asStateFlow()

    private val _activeSession = MutableStateFlow<EmulatorSession?>(null)
    val activeSession: StateFlow<EmulatorSession?> = _activeSession.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val settings: StateFlow<EmulatorSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, EmulatorSettings())

    // O gerenciador de estados precisa enxergar também as chaves SAF antigas.
    val romRecords = repository.romRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRoms: StateFlow<List<RomEntity>> = romRecords.map { it.libraryRoms() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredRoms: StateFlow<List<RomEntity>> = combine(
        allRoms,
        _searchQuery,
        _activeFilter,
        _activeSort,
    ) { roms, query, filter, sort ->
        val q = query.trim().lowercase()
        roms.asSequence()
            .filter { rom ->
                when (filter) {
                    LibraryFilter.ALL -> true
                    LibraryFilter.FAVORITES -> rom.isFavorite
                    LibraryFilter.RECENT -> rom.lastPlayedAt > 0L
                    LibraryFilter.DSI -> rom.isDsiEnhanced
                }
            }
            .filter { rom ->
                if (q.isEmpty()) true
                else rom.title.lowercase().contains(q) ||
                    rom.gameCode.lowercase().contains(q) ||
                    rom.internalTitle.lowercase().contains(q)
            }
            .let { seq ->
                when (sort) {
                    LibrarySort.RECENT -> seq.sortedWith(compareByDescending<RomEntity> { it.lastPlayedAt }.thenBy { it.title.lowercase() })
                    LibrarySort.TITLE -> seq.sortedBy { it.title.lowercase() }
                    LibrarySort.SIZE -> seq.sortedByDescending { it.fileSizeBytes }
                }
            }
            .toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lastPlayedRom: StateFlow<RomEntity?> = allRoms.combine(_selectedTab) { roms, _ ->
        roms.filter { it.lastPlayedAt > 0L }.maxByOrNull { it.lastPlayedAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allCheats: StateFlow<List<CheatEntity>> = repository.allCheats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSaveStates: StateFlow<List<SaveStateEntity>> = repository.allStates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalCheatCount: StateFlow<Int> = repository.totalCheatCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val detailCheats: StateFlow<List<CheatEntity>> = _selectedRomForDetail
        .flatMapLatest { rom ->
            if (rom == null) flowOf(emptyList())
            else repository.observeCheatsForGame(rom.gameCode)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val detailSaveStates: StateFlow<List<SaveStateEntity>> = _selectedRomForDetail
        .flatMapLatest { rom ->
            if (rom == null) flowOf(emptyList())
            else repository.observeStatesForGame(rom.saveKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessionCheats: StateFlow<List<CheatEntity>> = _activeSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else repository.observeCheatsForGame(session.rom.gameCode)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessionSaveStates: StateFlow<List<SaveStateEntity>> = _activeSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else repository.observeStatesForGame(session.rom.saveKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val connectedControllers = gamepadManager.connectedDevices
    val gamepadButtonMask = gamepadManager.buttonMask
    val gamepadAxisState = gamepadManager.axisState
    val lastKeyEventInfo = gamepadManager.lastKeyEventInfo
    val keyMappings = gamepadManager.keyMappings

    val activeSkin: StateFlow<ControllerSkin> = settings.combine(_selectedTab) { s, _ ->
        ControllerSkins.resolve(s.activeSkinId, s.customSkinPath)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ControllerSkins.Carbon)

    init {
        viewModelScope.launch {
            settings.collect { s ->
                gamepadManager.applyMappingsFromRaw(s.keyMappingsRaw)
                gamepadManager.applyTuning(
                    deadZone = s.btAnalogDeadZone,
                    trigger = s.btTriggerThreshold,
                    toDpad = s.btAnalogToDpad,
                    rumble = s.btRumbleEnabled,
                )
            }
        }
        // Keep detail ROM entity fresh if updated in Room
        viewModelScope.launch {
            allRoms.collect { list ->
                val current = _selectedRomForDetail.value
                if (current != null) {
                    _selectedRomForDetail.value = list.find { it.id == current.id }
                }
            }
        }
        verifyAllBios(silent = true)
    }

    fun openBiosManager() {
        _showBiosManager.value = true
        verifyAllBios(silent = true)
    }

    fun closeBiosManager() {
        _showBiosManager.value = false
    }

    fun verifyAllBios(silent: Boolean = false) {
        viewModelScope.launch {
            _isVerifyingBios.value = true
            val list = withContext(Dispatchers.IO) { biosManager.inspectAll() }
            _biosStates.value = list
            _biosIniPreview.value = biosManager.buildIniPathsSection(list)
            _isVerifyingBios.value = false
            if (!silent) {
                val okCount = list.count { !it.type.isDsiOptional && it.isUsable }
                _snackbarEvents.tryEmit("Verificação concluída: $okCount/3 arquivos BIOS DS válidos.")
            }
        }
    }

    fun importBiosFile(type: BiosFileType, uri: Uri) {
        viewModelScope.launch {
            _isVerifyingBios.value = true
            runCatching {
                val updated = withContext(Dispatchers.IO) { biosManager.importFile(type, uri) }
                val all = withContext(Dispatchers.IO) { biosManager.inspectAll() }
                _biosStates.value = all
                _biosIniPreview.value = biosManager.buildIniPathsSection(all)
                val msg = when (updated.status) {
                    BiosStatus.VERIFIED -> "${type.fileName} importado e verificado!"
                    BiosStatus.VALID_UNIQUE -> "${type.fileName} importado (tamanho válido)."
                    BiosStatus.SIZE_WARNING -> "${type.fileName} importado, mas hash diverge do padrão."
                    BiosStatus.INVALID_SIZE -> "${type.fileName} importado com tamanho inválido!"
                    BiosStatus.MISSING -> "${type.fileName} não pôde ser lido."
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { e ->
                _snackbarEvents.tryEmit("Erro ao importar ${type.fileName}: ${e.message}")
            }
            _isVerifyingBios.value = false
        }
    }

    fun removeBiosFile(type: BiosFileType) {
        viewModelScope.launch {
            val all = withContext(Dispatchers.IO) {
                biosManager.removeFile(type)
                biosManager.inspectAll()
            }
            _biosStates.value = all
            _biosIniPreview.value = biosManager.buildIniPathsSection(all)
            _snackbarEvents.tryEmit("${type.fileName} removido (usando fallback interno).")
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: LibraryFilter) {
        _activeFilter.value = filter
    }

    fun setSort(sort: LibrarySort) {
        _activeSort.value = sort
    }

    fun openRomDetail(rom: RomEntity) {
        _selectedRomForDetail.value = rom
    }

    fun closeRomDetail() {
        _selectedRomForDetail.value = null
    }

    fun launchRom(rom: RomEntity, loadSlot: Int? = null) {
        _selectedRomForDetail.value = null
        _activeSession.value = EmulatorSession(rom = rom, initialLoadSlot = loadSlot)
    }

    fun launchBootDiagnostics() {
        val bootRom = RomEntity(
            id = -1L,
            title = "DSperate Boot & Diagnóstico",
            internalTitle = "DSPERATE BOOT",
            fileName = "bios_boot.nds",
            uri = "internal://dsperate_boot",
            gameCode = "DSPR",
            makerCode = "DS",
            unitCode = 2,
            headerCrc16 = 0x5A1C,
            fileSizeBytes = 0L,
            isZipArchive = false,
            region = "ALL",
            saveType = "SRAM 256KB",
        )
        _activeSession.value = EmulatorSession(rom = bootRom)
    }

    fun exitEmulator(elapsedSeconds: Long) {
        val session = _activeSession.value
        _activeSession.value = null
        if (session != null && session.rom.id > 0L && elapsedSeconds > 0L) {
            viewModelScope.launch {
                repository.recordPlaySession(session.rom.id, elapsedSeconds)
            }
        }
    }

    fun onRomFolderPicked(treeUri: Uri) {
        val resolver = getApplication<Application>().contentResolver
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            resolver.takePersistableUriPermission(treeUri, flags)
        }.onFailure {
            runCatching {
                resolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        val displayName = docId?.substringAfterLast(':', docId)?.substringAfterLast('/')?.ifBlank { "Pasta de ROMs" }
            ?: "Pasta de ROMs"

        viewModelScope.launch {
            preferences.setRomFolder(treeUri.toString(), displayName)
            syncCurrentFolder()
        }
    }

    fun syncCurrentFolder() {
        val uriStr = settings.value.romFolderUri
        if (uriStr.isNullOrBlank()) {
            _snackbarEvents.tryEmit("Selecione uma pasta de ROMs primeiro.")
            return
        }
        if (_syncState.value.isSyncing) return
        val uri = Uri.parse(uriStr)

        viewModelScope.launch {
            _syncState.value = SyncProgressState(isSyncing = true, statusText = "Iniciando sincronização...")
            runCatching {
                val summary = repository.syncRomFolder(uri) { cur, total, status ->
                    _syncState.value = SyncProgressState(
                        isSyncing = true,
                        current = cur,
                        total = total,
                        statusText = status,
                    )
                }
                preferences.setLastSyncTimestamp(System.currentTimeMillis())
                _syncState.value = SyncProgressState(isSyncing = false, lastSummary = summary)
                val extras = buildList {
                    if (summary.addedCount > 0) add("${summary.addedCount} novo(s)")
                    if (summary.coversMatched > 0) add("${summary.coversMatched} capa(s)")
                    if (summary.cheatsImported > 0) add("${summary.cheatsImported} cheat(s)")
                }
                val suffix = if (extras.isEmpty()) "tudo atualizado" else extras.joinToString(", ")
                _snackbarEvents.tryEmit("Pasta sincronizada: ${summary.totalRoms} ROMs ($suffix)")
            }.onFailure { e ->
                _syncState.value = SyncProgressState(isSyncing = false)
                _snackbarEvents.tryEmit("Erro ao sincronizar pasta: ${e.message ?: "permissão negada"}")
            }
        }
    }

    fun clearRomFolder() {
        viewModelScope.launch {
            preferences.setRomFolder(null, null)
            _snackbarEvents.tryEmit("Vínculo da pasta de ROMs removido.")
        }
    }

    fun importSingleRom(uri: Uri) {
        viewModelScope.launch {
            val resolver = getApplication<Application>().contentResolver
            runCatching {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val imported = repository.importSingleRom(uri)
            if (imported != null) {
                _snackbarEvents.tryEmit("ROM carregada: ${imported.title} (${imported.gameCode})")
            } else {
                _snackbarEvents.tryEmit("Não foi possível ler o cabeçalho .nds / .zip.")
            }
        }
    }

    fun toggleFavorite(rom: RomEntity) {
        viewModelScope.launch {
            repository.setFavorite(rom.id, !rom.isFavorite)
        }
    }

    fun removeRom(rom: RomEntity) {
        viewModelScope.launch {
            repository.removeRomFromLibrary(rom.id)
            _selectedRomForDetail.value = null
            _snackbarEvents.tryEmit("${rom.title} removido da biblioteca.")
        }
    }

    fun updateCoverForRom(rom: RomEntity, imageUri: Uri) {
        viewModelScope.launch {
            val saved = repository.setCustomCoverFromUri(rom.id, rom.gameCode, imageUri)
            if (saved != null) {
                _snackbarEvents.tryEmit("Capa atualizada para ${rom.title}.")
            } else {
                _snackbarEvents.tryEmit("Falha ao importar imagem de capa.")
            }
        }
    }

    fun updatePerGameSettings(
        romId: Long,
        layout: String?,
        skinId: String?,
        autoSave: Boolean,
        jit: Boolean,
        frameSkip: Int,
    ) {
        viewModelScope.launch {
            repository.updatePerGameSettings(romId, layout, skinId, autoSave, jit, frameSkip)
            _snackbarEvents.tryEmit("Configurações do jogo salvas (INI atualizado).")
        }
    }

    fun addCheat(gameCode: String, name: String, rawCode: String, folder: String = "Manual") {
        val normalized = UsrCheatParser.normalizeActionReplayCode(rawCode)
        if (!UsrCheatParser.isValidActionReplayCode(normalized)) {
            _snackbarEvents.tryEmit("Código inválido. Use formato XXXXXXXX YYYYYYYY (hex).")
            return
        }
        viewModelScope.launch {
            repository.addCheat(
                CheatEntity(
                    gameCode = gameCode,
                    folderName = folder.ifBlank { "Manual" },
                    name = name.trim().ifBlank { "Cheat Personalizado" },
                    code = normalized,
                    enabled = true,
                    source = "manual",
                ),
            )
            _snackbarEvents.tryEmit("Cheat adicionado para $gameCode.")
        }
    }

    fun toggleCheat(cheat: CheatEntity) {
        viewModelScope.launch {
            repository.setCheatEnabled(cheat.id, !cheat.enabled)
        }
    }

    fun deleteCheat(cheat: CheatEntity) {
        viewModelScope.launch {
            repository.deleteCheat(cheat.id)
        }
    }

    fun disableAllCheats(gameCode: String) {
        viewModelScope.launch {
            repository.disableAllCheats(gameCode)
            _snackbarEvents.tryEmit("Todos os cheats desativados.")
        }
    }

    fun importUsrCheat(uri: Uri, targetGameCode: String? = null) {
        viewModelScope.launch {
            val codes = if (!targetGameCode.isNullOrBlank()) {
                setOf(targetGameCode)
            } else {
                allRoms.value.map { it.gameCode }.toSet()
            }
            runCatching {
                val res = repository.importUsrCheat(uri, codes)
                _snackbarEvents.tryEmit(
                    "usrcheat.dat: ${res.matchedCheats.size} cheat(s) importado(s) de ${res.gamesScanned} jogos.",
                )
            }.onFailure { e ->
                _snackbarEvents.tryEmit("Erro ao ler usrcheat.dat: ${e.message}")
            }
        }
    }

    fun importCustomSkin(uri: Uri) {
        viewModelScope.launch {
            val imported = ControllerSkins.importCustomSkinJson(getApplication(), uri)
            if (imported != null) {
                preferences.setCustomSkin(imported.first, imported.second.name)
                _snackbarEvents.tryEmit("Skin importada: ${imported.second.name}")
            } else {
                _snackbarEvents.tryEmit("Arquivo JSON de skin inválido.")
            }
        }
    }

    fun saveSkinId(id: String) = viewModelScope.launch { preferences.setActiveSkinId(id) }
    fun saveOpacity(value: Float) = viewModelScope.launch { preferences.setControllerOpacity(value) }
    fun saveScale(value: Float) = viewModelScope.launch { preferences.setControllerScale(value) }
    fun saveHaptics(enabled: Boolean) = viewModelScope.launch { preferences.setHapticFeedback(enabled) }
    fun saveAutoHideTouch(enabled: Boolean) = viewModelScope.launch { preferences.setAutoHideTouchOnGamepad(enabled) }
    fun saveLayoutMode(mode: ScreenLayoutMode) = viewModelScope.launch { preferences.setLayoutMode(mode) }
    fun saveSwapScreens(swap: Boolean) = viewModelScope.launch { preferences.setSwapScreens(swap) }
    fun saveScreenFilter(filter: ScreenFilterMode) = viewModelScope.launch { preferences.setScreenFilter(filter) }
    fun saveAutoSave(enabled: Boolean, minutes: Int) = viewModelScope.launch { preferences.setAutoSave(enabled, minutes) }
    fun saveAudio(enabled: Boolean, volume: Float) = viewModelScope.launch { preferences.setAudio(enabled, volume) }
    fun saveShowFps(show: Boolean) = viewModelScope.launch { preferences.setShowFps(show) }
    fun saveFastForward(mult: Int) = viewModelScope.launch { preferences.setFastForwardMultiplier(mult) }
    fun setLightMode(on: Boolean) = viewModelScope.launch { preferences.setLightMode(on) }
    fun saveCoreOptions(jit: Boolean, frameSkip: Int) = viewModelScope.launch { preferences.setCoreOptions(jit, frameSkip) }
    fun saveMasterCheats(enabled: Boolean) = viewModelScope.launch { preferences.setMasterCheatsEnabled(enabled) }
    fun saveAutoSyncOnLaunch(enabled: Boolean) = viewModelScope.launch { preferences.setAutoSyncOnLaunch(enabled) }
    fun saveGridViewMode(grid: Boolean) = viewModelScope.launch { preferences.setViewGridMode(grid) }

    fun updateCheat(cheat: CheatEntity, newName: String, newRawCode: String, newFolder: String) {
        val normalized = UsrCheatParser.normalizeActionReplayCode(newRawCode)
        if (!UsrCheatParser.isValidActionReplayCode(normalized)) {
            _snackbarEvents.tryEmit("Código inválido. Use formato XXXXXXXX YYYYYYYY (hex).")
            return
        }
        viewModelScope.launch {
            repository.updateCheat(
                cheat.copy(
                    name = newName.trim().ifBlank { cheat.name },
                    folderName = newFolder.trim().ifBlank { cheat.folderName },
                    code = normalized,
                ),
            )
            _snackbarEvents.tryEmit("Cheat atualizado.")
        }
    }

    fun deleteSaveState(state: SaveStateEntity) {
        viewModelScope.launch {
            repository.deleteSaveState(state)
            _snackbarEvents.tryEmit("${state.label} (${state.gameCode}) excluído.")
        }
    }

    fun launchSaveStateByCode(state: SaveStateEntity) {
        val matchingRom = romRecords.value.find { it.saveKey == state.saveKey }
        if (matchingRom != null) {
            launchRom(matchingRom, loadSlot = state.slot)
        } else {
            _snackbarEvents.tryEmit("Estado sem ROM identificada com segurança (${state.gameCode}).")
        }
    }

    fun saveVirtualTransform(group: VirtualControlGroup, transform: VirtualControlTransform) {
        viewModelScope.launch {
            val current = VirtualLayoutCodec.decode(settings.value.virtualLayoutRaw).toMutableMap()
            current[group] = transform
            preferences.setVirtualLayoutRaw(VirtualLayoutCodec.encode(current))
        }
    }

    fun resetVirtualLayout() {
        viewModelScope.launch {
            preferences.setVirtualLayoutRaw("")
            preferences.setVirtualSwapABXY(false)
            _snackbarEvents.tryEmit("Posição dos botões virtuais restaurada.")
        }
    }

    fun saveVirtualSwapABXY(swap: Boolean) = viewModelScope.launch {
        preferences.setVirtualSwapABXY(swap)
    }

    fun saveVirtualGridSnap(snap: Boolean) = viewModelScope.launch {
        preferences.setVirtualGridSnap(snap)
    }

    fun saveBtJoystickTuning(
        deadZone: Float,
        triggerThreshold: Float,
        analogToDpad: Boolean,
        rumbleEnabled: Boolean,
    ) {
        viewModelScope.launch {
            preferences.setBtJoystickTuning(deadZone, triggerThreshold, analogToDpad, rumbleEnabled)
        }
    }

    fun applyGamepadPreset(preset: GamepadPreset) {
        viewModelScope.launch {
            val serialized = gamepadManager.applyPreset(preset)
            preferences.setKeyMappingsRaw(serialized)
            _snackbarEvents.tryEmit("Preset aplicado: ${preset.label}")
        }
    }

    fun remapButton(button: DsLogicalButton, keyCode: Int) {
        viewModelScope.launch {
            val serialized = gamepadManager.updateMapping(button, keyCode)
            preferences.setKeyMappingsRaw(serialized)
        }
    }

    fun resetKeyMappings() {
        viewModelScope.launch {
            val serialized = gamepadManager.resetMappings()
            preferences.setKeyMappingsRaw(serialized)
            _snackbarEvents.tryEmit("Mapeamento Bluetooth restaurado.")
        }
    }

    fun notifyMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        gamepadManager.unregister()
    }
}
