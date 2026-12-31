package com.capixabaapps.dsxtrose.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dsperate_prefs")

enum class ScreenLayoutMode(val label: String, val shortLabel: String) {
    VERTICAL("Vertical (Empilhado)", "Vertical"),
    SIDE_BY_SIDE("Lado a Lado", "Lado a lado"),
    HYBRID_TOP("Híbrido (Topo Maior)", "Híbrido Top"),
    HYBRID_BOTTOM("Híbrido (Toque Maior)", "Híbrido Touch"),
    SINGLE_MAIN("Tela Única Principal", "Tela Única"),
}

enum class ScreenFilterMode(val label: String) {
    PIXEL_SHARP("Pixel Nítido (Nearest)"),
    BILINEAR("Suave (Bilinear)"),
    LCD_GRID("Grade LCD DS"),
}

enum class VirtualControlGroup(val id: String, val label: String) {
    DPAD("dpad", "Direcional D-Pad"),
    ABXY("abxy", "Botões A/B/X/Y"),
    L_SHOULDER("l", "Ombro L"),
    R_SHOULDER("r", "Ombro R"),
    SELECT("select", "SELECT"),
    START("start", "START"),
}

data class VirtualControlTransform(
    val offsetX: Float = 0f, // in dp offset relative to default anchor
    val offsetY: Float = 0f, // in dp offset relative to default anchor
    val scale: Float = 1.0f,
    val visible: Boolean = true,
)

data class EmulatorSettings(
    val romFolderUri: String? = null,
    val romFolderDisplayName: String? = null,
    val lastSyncTimestamp: Long = 0L,
    val autoSyncOnLaunch: Boolean = true,
    val activeSkinId: String = "carbon",
    val controllerOpacity: Float = 0.85f,
    val controllerScale: Float = 1.0f,
    val hapticFeedback: Boolean = true,
    val autoHideTouchOnGamepad: Boolean = true,
    val layoutMode: ScreenLayoutMode = ScreenLayoutMode.VERTICAL,
    val swapScreens: Boolean = false,
    val screenFilter: ScreenFilterMode = ScreenFilterMode.LCD_GRID,
    val autoSaveIntervalMinutes: Int = 3,
    val autoSaveEnabled: Boolean = true,
    val audioEnabled: Boolean = true,
    val audioVolume: Float = 0.85f,
    val showFps: Boolean = true,
    val fastForwardMultiplier: Int = 2,
    val jitEnabled: Boolean = true,
    val frameSkip: Int = -1,
    val lightMode: Boolean = false,
    val masterCheatsEnabled: Boolean = true,
    val customSkinPath: String? = null,
    val customSkinName: String? = null,
    val keyMappingsRaw: String = "",
    val viewGridMode: Boolean = true,
    // Virtual on-screen gamepad remapping & layout
    val virtualLayoutRaw: String = "",
    val virtualSwapABXY: Boolean = false,
    val virtualGridSnap: Boolean = true,
    // Bluetooth joystick tuning
    val btAnalogDeadZone: Float = 0.35f,
    val btTriggerThreshold: Float = 0.50f,
    val btAnalogToDpad: Boolean = true,
    val btRumbleEnabled: Boolean = true,
) {
    fun virtualTransform(group: VirtualControlGroup): VirtualControlTransform =
        VirtualLayoutCodec.decode(virtualLayoutRaw)[group] ?: VirtualControlTransform()
}

object VirtualLayoutCodec {
    fun decode(raw: String): Map<VirtualControlGroup, VirtualControlTransform> {
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<VirtualControlGroup, VirtualControlTransform>()
        raw.split(";").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val group = VirtualControlGroup.entries.find { it.id == parts[0] } ?: return@forEach
                val vals = parts[1].split(",")
                if (vals.size >= 4) {
                    val ox = vals[0].toFloatOrNull() ?: 0f
                    val oy = vals[1].toFloatOrNull() ?: 0f
                    val sc = vals[2].toFloatOrNull()?.coerceIn(0.65f, 1.45f) ?: 1.0f
                    val vis = vals[3] != "0"
                    result[group] = VirtualControlTransform(ox, oy, sc, vis)
                }
            }
        }
        return result
    }

    fun encode(map: Map<VirtualControlGroup, VirtualControlTransform>): String =
        map.entries.joinToString(";") { (group, t) ->
            "${group.id}:${t.offsetX},${t.offsetY},${t.scale},${if (t.visible) "1" else "0"}"
        }
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val ROM_FOLDER_URI = stringPreferencesKey("rom_folder_uri")
        val ROM_FOLDER_NAME = stringPreferencesKey("rom_folder_name")
        val LAST_SYNC_TS = longPreferencesKey("last_sync_ts")
        val AUTO_SYNC_ON_LAUNCH = booleanPreferencesKey("auto_sync_on_launch")
        val ACTIVE_SKIN_ID = stringPreferencesKey("active_skin_id")
        val CONTROLLER_OPACITY = floatPreferencesKey("controller_opacity")
        val CONTROLLER_SCALE = floatPreferencesKey("controller_scale")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val AUTO_HIDE_TOUCH = booleanPreferencesKey("auto_hide_touch")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val SWAP_SCREENS = booleanPreferencesKey("swap_screens")
        val SCREEN_FILTER = stringPreferencesKey("screen_filter")
        val AUTO_SAVE_INTERVAL = intPreferencesKey("auto_save_interval")
        val AUTO_SAVE_ENABLED = booleanPreferencesKey("auto_save_enabled")
        val AUDIO_ENABLED = booleanPreferencesKey("audio_enabled")
        val AUDIO_VOLUME = floatPreferencesKey("audio_volume")
        val SHOW_FPS = booleanPreferencesKey("show_fps")
        val FAST_FORWARD_MULT = intPreferencesKey("fast_forward_mult")
        val JIT_ENABLED = booleanPreferencesKey("jit_enabled")
        val LIGHT_MODE = booleanPreferencesKey("light_mode")
        val FRAME_SKIP = intPreferencesKey("frame_skip")
        val MASTER_CHEATS_ENABLED = booleanPreferencesKey("master_cheats_enabled")
        val CUSTOM_SKIN_PATH = stringPreferencesKey("custom_skin_path")
        val CUSTOM_SKIN_NAME = stringPreferencesKey("custom_skin_name")
        val KEY_MAPPINGS_RAW = stringPreferencesKey("key_mappings_raw")
        val VIEW_GRID_MODE = booleanPreferencesKey("view_grid_mode")
        val VIRTUAL_LAYOUT_RAW = stringPreferencesKey("virtual_layout_raw")
        val VIRTUAL_SWAP_ABXY = booleanPreferencesKey("virtual_swap_abxy")
        val VIRTUAL_GRID_SNAP = booleanPreferencesKey("virtual_grid_snap")
        val BT_ANALOG_DEADZONE = floatPreferencesKey("bt_analog_deadzone")
        val BT_TRIGGER_THRESHOLD = floatPreferencesKey("bt_trigger_threshold")
        val BT_ANALOG_TO_DPAD = booleanPreferencesKey("bt_analog_to_dpad")
        val BT_RUMBLE_ENABLED = booleanPreferencesKey("bt_rumble_enabled")
    }

    val settingsFlow: Flow<EmulatorSettings> = context.dataStore.data.map { prefs ->
        val layout = prefs[Keys.LAYOUT_MODE]?.let { name ->
            ScreenLayoutMode.entries.find { it.name == name }
        } ?: ScreenLayoutMode.VERTICAL
        val filter = prefs[Keys.SCREEN_FILTER]?.let { name ->
            ScreenFilterMode.entries.find { it.name == name }
        } ?: ScreenFilterMode.LCD_GRID

        EmulatorSettings(
            romFolderUri = prefs[Keys.ROM_FOLDER_URI],
            romFolderDisplayName = prefs[Keys.ROM_FOLDER_NAME],
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TS] ?: 0L,
            autoSyncOnLaunch = prefs[Keys.AUTO_SYNC_ON_LAUNCH] ?: true,
            activeSkinId = prefs[Keys.ACTIVE_SKIN_ID] ?: "carbon",
            controllerOpacity = prefs[Keys.CONTROLLER_OPACITY] ?: 0.85f,
            controllerScale = prefs[Keys.CONTROLLER_SCALE] ?: 1.0f,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            autoHideTouchOnGamepad = prefs[Keys.AUTO_HIDE_TOUCH] ?: true,
            layoutMode = layout,
            swapScreens = prefs[Keys.SWAP_SCREENS] ?: false,
            screenFilter = filter,
            autoSaveIntervalMinutes = prefs[Keys.AUTO_SAVE_INTERVAL] ?: 3,
            autoSaveEnabled = prefs[Keys.AUTO_SAVE_ENABLED] ?: true,
            audioEnabled = prefs[Keys.AUDIO_ENABLED] ?: true,
            audioVolume = prefs[Keys.AUDIO_VOLUME] ?: 0.85f,
            showFps = prefs[Keys.SHOW_FPS] ?: true,
            fastForwardMultiplier = prefs[Keys.FAST_FORWARD_MULT] ?: 2,
            jitEnabled = prefs[Keys.JIT_ENABLED] ?: true,
            lightMode = prefs[Keys.LIGHT_MODE] ?: false,
            frameSkip = prefs[Keys.FRAME_SKIP] ?: -1,
            masterCheatsEnabled = prefs[Keys.MASTER_CHEATS_ENABLED] ?: true,
            customSkinPath = prefs[Keys.CUSTOM_SKIN_PATH],
            customSkinName = prefs[Keys.CUSTOM_SKIN_NAME],
            keyMappingsRaw = prefs[Keys.KEY_MAPPINGS_RAW] ?: "",
            viewGridMode = prefs[Keys.VIEW_GRID_MODE] ?: true,
            virtualLayoutRaw = prefs[Keys.VIRTUAL_LAYOUT_RAW] ?: "",
            virtualSwapABXY = prefs[Keys.VIRTUAL_SWAP_ABXY] ?: false,
            virtualGridSnap = prefs[Keys.VIRTUAL_GRID_SNAP] ?: true,
            btAnalogDeadZone = prefs[Keys.BT_ANALOG_DEADZONE] ?: 0.35f,
            btTriggerThreshold = prefs[Keys.BT_TRIGGER_THRESHOLD] ?: 0.50f,
            btAnalogToDpad = prefs[Keys.BT_ANALOG_TO_DPAD] ?: true,
            btRumbleEnabled = prefs[Keys.BT_RUMBLE_ENABLED] ?: true,
        )
    }

    suspend fun setRomFolder(uri: String?, displayName: String?) {
        context.dataStore.edit { prefs ->
            if (uri == null) {
                prefs.remove(Keys.ROM_FOLDER_URI)
                prefs.remove(Keys.ROM_FOLDER_NAME)
            } else {
                prefs[Keys.ROM_FOLDER_URI] = uri
                prefs[Keys.ROM_FOLDER_NAME] = displayName ?: "Pasta de ROMs"
            }
        }
    }

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_TS] = timestamp }
    }

    suspend fun setAutoSyncOnLaunch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SYNC_ON_LAUNCH] = enabled }
    }

    suspend fun setActiveSkinId(skinId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_SKIN_ID] = skinId }
    }

    suspend fun setCustomSkin(path: String?, name: String?) {
        context.dataStore.edit { prefs ->
            if (path == null) {
                prefs.remove(Keys.CUSTOM_SKIN_PATH)
                prefs.remove(Keys.CUSTOM_SKIN_NAME)
            } else {
                prefs[Keys.CUSTOM_SKIN_PATH] = path
                prefs[Keys.CUSTOM_SKIN_NAME] = name ?: "Skin Customizada"
                prefs[Keys.ACTIVE_SKIN_ID] = "custom"
            }
        }
    }

    suspend fun setControllerOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.CONTROLLER_OPACITY] = opacity.coerceIn(0.2f, 1.0f) }
    }

    suspend fun setControllerScale(scale: Float) {
        context.dataStore.edit { it[Keys.CONTROLLER_SCALE] = scale.coerceIn(0.75f, 1.3f) }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setAutoHideTouchOnGamepad(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_HIDE_TOUCH] = enabled }
    }

    suspend fun setLayoutMode(mode: ScreenLayoutMode) {
        context.dataStore.edit { it[Keys.LAYOUT_MODE] = mode.name }
    }

    suspend fun setSwapScreens(swap: Boolean) {
        context.dataStore.edit { it[Keys.SWAP_SCREENS] = swap }
    }

    suspend fun setScreenFilter(filter: ScreenFilterMode) {
        context.dataStore.edit { it[Keys.SCREEN_FILTER] = filter.name }
    }

    suspend fun setAutoSave(enabled: Boolean, intervalMinutes: Int) {
        context.dataStore.edit {
            it[Keys.AUTO_SAVE_ENABLED] = enabled
            it[Keys.AUTO_SAVE_INTERVAL] = intervalMinutes
        }
    }

    suspend fun setAudio(enabled: Boolean, volume: Float) {
        context.dataStore.edit {
            it[Keys.AUDIO_ENABLED] = enabled
            it[Keys.AUDIO_VOLUME] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun setShowFps(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_FPS] = show }
    }

    suspend fun setFastForwardMultiplier(mult: Int) {
        context.dataStore.edit { it[Keys.FAST_FORWARD_MULT] = mult.coerceIn(2, 4) }
    }

    suspend fun setLightMode(on: Boolean) { context.dataStore.edit { it[Keys.LIGHT_MODE] = on } }

    suspend fun setCoreOptions(jitEnabled: Boolean, frameSkip: Int) {
        context.dataStore.edit {
            it[Keys.JIT_ENABLED] = jitEnabled
            it[Keys.FRAME_SKIP] = frameSkip
        }
    }

    suspend fun setMasterCheatsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MASTER_CHEATS_ENABLED] = enabled }
    }

    suspend fun setKeyMappingsRaw(raw: String) {
        context.dataStore.edit { it[Keys.KEY_MAPPINGS_RAW] = raw }
    }

    suspend fun setViewGridMode(grid: Boolean) {
        context.dataStore.edit { it[Keys.VIEW_GRID_MODE] = grid }
    }

    suspend fun setVirtualLayoutRaw(raw: String) {
        context.dataStore.edit { it[Keys.VIRTUAL_LAYOUT_RAW] = raw }
    }

    suspend fun setVirtualSwapABXY(swap: Boolean) {
        context.dataStore.edit { it[Keys.VIRTUAL_SWAP_ABXY] = swap }
    }

    suspend fun setVirtualGridSnap(snap: Boolean) {
        context.dataStore.edit { it[Keys.VIRTUAL_GRID_SNAP] = snap }
    }

    suspend fun setBtJoystickTuning(
        deadZone: Float,
        triggerThreshold: Float,
        analogToDpad: Boolean,
        rumbleEnabled: Boolean,
    ) {
        context.dataStore.edit {
            it[Keys.BT_ANALOG_DEADZONE] = deadZone.coerceIn(0.10f, 0.75f)
            it[Keys.BT_TRIGGER_THRESHOLD] = triggerThreshold.coerceIn(0.15f, 0.90f)
            it[Keys.BT_ANALOG_TO_DPAD] = analogToDpad
            it[Keys.BT_RUMBLE_ENABLED] = rumbleEnabled
        }
    }
}
