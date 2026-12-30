package com.capixabaapps.dsxtrose.input

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.capixabaapps.dsxtrose.core.DsButton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

data class ConnectedController(
    val id: Int,
    val name: String,
    val descriptor: String,
    val isBluetooth: Boolean,
    val hasJoystick: Boolean,
    val vendorId: Int,
    val productId: Int,
)

data class AnalogAxisState(
    val leftX: Float = 0f,
    val leftY: Float = 0f,
    val triggerL: Float = 0f,
    val triggerR: Float = 0f,
)

enum class DsLogicalButton(val label: String, val bit: Int, val defaultKeyCode: Int) {
    A("A", DsButton.A, KeyEvent.KEYCODE_BUTTON_A),
    B("B", DsButton.B, KeyEvent.KEYCODE_BUTTON_B),
    X("X", DsButton.X, KeyEvent.KEYCODE_BUTTON_X),
    Y("Y", DsButton.Y, KeyEvent.KEYCODE_BUTTON_Y),
    L("L", DsButton.L, KeyEvent.KEYCODE_BUTTON_L1),
    R("R", DsButton.R, KeyEvent.KEYCODE_BUTTON_R1),
    START("START", DsButton.START, KeyEvent.KEYCODE_BUTTON_START),
    SELECT("SELECT", DsButton.SELECT, KeyEvent.KEYCODE_BUTTON_SELECT),
    UP("CIMA", DsButton.UP, KeyEvent.KEYCODE_DPAD_UP),
    DOWN("BAIXO", DsButton.DOWN, KeyEvent.KEYCODE_DPAD_DOWN),
    LEFT("ESQ", DsButton.LEFT, KeyEvent.KEYCODE_DPAD_LEFT),
    RIGHT("DIR", DsButton.RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT),
}

enum class GamepadPreset(val label: String) {
    NINTENDO("Layout Nintendo"),
    XBOX_SWAP("Layout Xbox / PC"),
}

class GamepadInputManager(context: Context) {

    private val inputManager = context.getSystemService(Context.INPUT_SERVICE) as InputManager

    private val _connectedDevices = MutableStateFlow<List<ConnectedController>>(emptyList())
    val connectedDevices: StateFlow<List<ConnectedController>> = _connectedDevices.asStateFlow()

    private val _buttonMask = MutableStateFlow(0)
    val buttonMask: StateFlow<Int> = _buttonMask.asStateFlow()

    private val _axisState = MutableStateFlow(AnalogAxisState())
    val axisState: StateFlow<AnalogAxisState> = _axisState.asStateFlow()

    private val _lastKeyEventInfo = MutableStateFlow<String?>(null)
    val lastKeyEventInfo: StateFlow<String?> = _lastKeyEventInfo.asStateFlow()

    private val _keyMappings = MutableStateFlow(defaultMappings())
    val keyMappings: StateFlow<Map<DsLogicalButton, Int>> = _keyMappings.asStateFlow()

    // Live tuning parameters synced from AppPreferences
    var analogDeadZone: Float = 0.35f
    var triggerThreshold: Float = 0.50f
    var analogToDpad: Boolean = true
    var rumbleEnabled: Boolean = true

    private var activeKeyListener: ((KeyEvent) -> Boolean)? = null
    private var dpadKeyMask = 0
    private var analogMask = 0
    private var digitalMask = 0

    private val deviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = refreshDevices()
        override fun onInputDeviceRemoved(deviceId: Int) = refreshDevices()
        override fun onInputDeviceChanged(deviceId: Int) = refreshDevices()
    }

    init {
        inputManager.registerInputDeviceListener(deviceListener, null)
        refreshDevices()
    }

    fun unregister() {
        runCatching { inputManager.unregisterInputDeviceListener(deviceListener) }
    }

    fun refreshDevices() {
        val list = mutableListOf<ConnectedController>()
        for (id in inputManager.inputDeviceIds) {
            val device = inputManager.getInputDevice(id) ?: continue
            if (device.isVirtual) continue
            val sources = device.sources
            val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
            val isJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (isGamepad || isJoystick) {
                val lowerName = device.name.lowercase()
                val looksBluetooth = device.isExternal ||
                    lowerName.contains("wireless") ||
                    lowerName.contains("bluetooth") ||
                    lowerName.contains("xbox") ||
                    lowerName.contains("dualsense") ||
                    lowerName.contains("dualshock") ||
                    lowerName.contains("8bitdo") ||
                    lowerName.contains("gamesir") ||
                    lowerName.contains("backbone") ||
                    lowerName.contains("pro controller") ||
                    lowerName.contains("gamepad")
                list.add(
                    ConnectedController(
                        id = device.id,
                        name = device.name.ifBlank { "Controle HID" },
                        descriptor = device.descriptor.take(12),
                        isBluetooth = looksBluetooth,
                        hasJoystick = isJoystick,
                        vendorId = device.vendorId,
                        productId = device.productId,
                    ),
                )
            }
        }
        _connectedDevices.value = list
    }

    fun applyTuning(deadZone: Float, trigger: Float, toDpad: Boolean, rumble: Boolean) {
        analogDeadZone = deadZone.coerceIn(0.10f, 0.75f)
        triggerThreshold = trigger.coerceIn(0.15f, 0.90f)
        analogToDpad = toDpad
        rumbleEnabled = rumble
    }

    fun setCaptureKeyListener(listener: ((KeyEvent) -> Boolean)?) {
        activeKeyListener = listener
    }

    fun applyMappingsFromRaw(raw: String) {
        if (raw.isBlank()) {
            _keyMappings.value = defaultMappings()
            return
        }
        val map = defaultMappings().toMutableMap()
        raw.split(";").forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val button = DsLogicalButton.entries.find { it.name == parts[0] }
                val keyCode = parts[1].toIntOrNull()
                if (button != null && keyCode != null) {
                    map[button] = keyCode
                }
            }
        }
        _keyMappings.value = map
    }

    fun serializeMappings(map: Map<DsLogicalButton, Int>): String =
        map.entries.joinToString(";") { "${it.key.name}=${it.value}" }

    fun updateMapping(button: DsLogicalButton, keyCode: Int): String {
        val updated = _keyMappings.value.toMutableMap().apply { put(button, keyCode) }
        _keyMappings.value = updated
        return serializeMappings(updated)
    }

    fun applyPreset(preset: GamepadPreset): String {
        val map = defaultMappings().toMutableMap()
        if (preset == GamepadPreset.XBOX_SWAP) {
            // Swap A<->B and X<->Y so physical positions match DS face buttons on Xbox pads
            map[DsLogicalButton.A] = KeyEvent.KEYCODE_BUTTON_B
            map[DsLogicalButton.B] = KeyEvent.KEYCODE_BUTTON_A
            map[DsLogicalButton.X] = KeyEvent.KEYCODE_BUTTON_Y
            map[DsLogicalButton.Y] = KeyEvent.KEYCODE_BUTTON_X
        }
        _keyMappings.value = map
        return serializeMappings(map)
    }

    fun resetMappings(): String {
        val defaults = defaultMappings()
        _keyMappings.value = defaults
        return serializeMappings(defaults)
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        val isControllerSource =
            (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (event.source and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD ||
                (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK

        if (!isControllerSource && !isMappedKey(event.keyCode)) {
            return false
        }

        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            _lastKeyEventInfo.value = "${keyCodeDisplayName(event.keyCode)} (${event.device?.name ?: "BT"})"
            activeKeyListener?.let { listener ->
                if (listener(event)) return true
            }
        }

        val mappedButton = _keyMappings.value.entries.find { it.value == event.keyCode }?.key
            ?: return false

        val isDown = event.action == KeyEvent.ACTION_DOWN
        if (mappedButton in setOf(DsLogicalButton.UP, DsLogicalButton.DOWN, DsLogicalButton.LEFT, DsLogicalButton.RIGHT)) {
            dpadKeyMask = if (isDown) dpadKeyMask or mappedButton.bit else dpadKeyMask and mappedButton.bit.inv()
        } else {
            digitalMask = if (isDown) digitalMask or mappedButton.bit else digitalMask and mappedButton.bit.inv()
        }
        recomputeMask()
        return true
    }

    fun handleGenericMotionEvent(event: MotionEvent): Boolean {
        val isJoystick = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (!isJoystick || event.action != MotionEvent.ACTION_MOVE) return false

        val rawX = event.getAxisValue(MotionEvent.AXIS_X)
        val rawY = event.getAxisValue(MotionEvent.AXIS_Y)
        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        val lTrigger = event.getAxisValue(MotionEvent.AXIS_LTRIGGER).coerceIn(0f, 1f)
        val rTrigger = event.getAxisValue(MotionEvent.AXIS_RTRIGGER).coerceIn(0f, 1f)

        _axisState.value = AnalogAxisState(
            leftX = if (abs(rawX) >= analogDeadZone) rawX else 0f,
            leftY = if (abs(rawY) >= analogDeadZone) rawY else 0f,
            triggerL = lTrigger,
            triggerR = rTrigger,
        )

        var newAnalog = 0
        if (analogToDpad) {
            if (rawX < -analogDeadZone) newAnalog = newAnalog or DsButton.LEFT
            if (rawX > analogDeadZone) newAnalog = newAnalog or DsButton.RIGHT
            if (rawY < -analogDeadZone) newAnalog = newAnalog or DsButton.UP
            if (rawY > analogDeadZone) newAnalog = newAnalog or DsButton.DOWN
        }
        if (hatX < -0.5f) newAnalog = newAnalog or DsButton.LEFT
        if (hatX > 0.5f) newAnalog = newAnalog or DsButton.RIGHT
        if (hatY < -0.5f) newAnalog = newAnalog or DsButton.UP
        if (hatY > 0.5f) newAnalog = newAnalog or DsButton.DOWN
        if (lTrigger >= triggerThreshold) newAnalog = newAnalog or DsButton.L
        if (rTrigger >= triggerThreshold) newAnalog = newAnalog or DsButton.R

        if (abs(rawX) > analogDeadZone || abs(rawY) > analogDeadZone || abs(hatX) > 0.5f || abs(hatY) > 0.5f) {
            _lastKeyEventInfo.value = String.format("Eixo X:%.2f Y:%.2f", rawX, rawY)
        } else if (lTrigger >= triggerThreshold || rTrigger >= triggerThreshold) {
            _lastKeyEventInfo.value = String.format("Gatilhos L:%.0f%% R:%.0f%%", lTrigger * 100f, rTrigger * 100f)
        }

        analogMask = newAnalog
        recomputeMask()
        return true
    }

    private fun recomputeMask() {
        _buttonMask.value = digitalMask or dpadKeyMask or analogMask
    }

    private fun isMappedKey(keyCode: Int): Boolean =
        _keyMappings.value.values.contains(keyCode)

    companion object {
        fun defaultMappings(): Map<DsLogicalButton, Int> =
            DsLogicalButton.entries.associateWith { it.defaultKeyCode }

        fun keyCodeDisplayName(keyCode: Int): String = when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> "BTN A"
            KeyEvent.KEYCODE_BUTTON_B -> "BTN B"
            KeyEvent.KEYCODE_BUTTON_X -> "BTN X"
            KeyEvent.KEYCODE_BUTTON_Y -> "BTN Y"
            KeyEvent.KEYCODE_BUTTON_L1 -> "L1 / LB"
            KeyEvent.KEYCODE_BUTTON_R1 -> "R1 / RB"
            KeyEvent.KEYCODE_BUTTON_L2 -> "L2 / LT"
            KeyEvent.KEYCODE_BUTTON_R2 -> "R2 / RT"
            KeyEvent.KEYCODE_BUTTON_START -> "START"
            KeyEvent.KEYCODE_BUTTON_SELECT -> "SELECT"
            KeyEvent.KEYCODE_DPAD_UP -> "D-PAD ▲"
            KeyEvent.KEYCODE_DPAD_DOWN -> "D-PAD ▼"
            KeyEvent.KEYCODE_DPAD_LEFT -> "D-PAD ◄"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "D-PAD ►"
            else -> KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        }
    }
}
