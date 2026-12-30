package com.example.emulator

import android.content.Context
import android.hardware.input.InputManager
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GamepadState(
    val connectedCount: Int = 0,
    val primaryName: String? = null
) {
    val isConnected: Boolean get() = connectedCount > 0
}

class GamepadTracker(context: Context) : InputManager.InputDeviceListener {
    private val inputManager = context.getSystemService(Context.INPUT_SERVICE) as InputManager
    private val _state = MutableStateFlow(scanDevices())
    val state: StateFlow<GamepadState> = _state.asStateFlow()

    fun start() {
        refresh()
        inputManager.registerInputDeviceListener(this, Handler(Looper.getMainLooper()))
    }

    fun stop() {
        runCatching {
            inputManager.unregisterInputDeviceListener(this)
        }
    }

    fun refresh() {
        _state.value = scanDevices()
    }

    override fun onInputDeviceAdded(deviceId: Int) = refresh()
    override fun onInputDeviceRemoved(deviceId: Int) = refresh()
    override fun onInputDeviceChanged(deviceId: Int) = refresh()

    private fun scanDevices(): GamepadState {
        val gamepads = InputDevice.getDeviceIds()
            .toList()
            .mapNotNull { id -> InputDevice.getDevice(id) }
            .filter { device ->
                val sources = device.sources
                val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                val isJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                (isGamepad || isJoystick) && !device.isVirtual
            }
        return GamepadState(
            connectedCount = gamepads.size,
            primaryName = gamepads.firstOrNull()?.name
        )
    }
}
