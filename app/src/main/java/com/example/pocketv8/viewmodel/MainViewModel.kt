package com.example.pocketv8.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.pocketv8.audio.AudioEngine
import com.example.pocketv8.sensor.MotionSensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Immutable UI state, driven through a single StateFlow. */
data class UiState(
    val presetId: Int = 0,      // 0..4
    val isRunning: Boolean = false,
    val speed: Float = 0f,      // m/s, 0..20
    val throttle: Float = 0f,   // 0..1
)

/**
 * Owns the sensor estimator and the native audio engine, and exposes one [UiState]
 * stream to the Compose UI. All cross-thread updates go through StateFlow (thread-safe)
 * and the atomic setters on the native side.
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val audioEngine = AudioEngine()
    private var sensorManager: MotionSensorManager? = null

    init {
        audioEngine.create()   // build the native engine (stream opened lazily on start)
    }

    fun selectPreset(id: Int) {
        val target = ((id % PRESET_COUNT) + PRESET_COUNT) % PRESET_COUNT
        _uiState.update { it.copy(presetId = target) }
        // Lock-free on the native side: the audio callback picks this up via atomic,
        // so switching presets never restarts the audio stream.
        audioEngine.setPreset(target)
    }

    fun start() {
        if (_uiState.value.isRunning) return
        audioEngine.setPreset(_uiState.value.presetId)
        audioEngine.start()

        sensorManager = MotionSensorManager(getApplication()) { speed, throttle ->
            // SensorManager thread (~50 Hz): push to native + reflect in UI.
            audioEngine.setSpeedThrottle(speed, throttle)
            _uiState.update { it.copy(speed = speed, throttle = throttle) }
        }.also { it.start() }

        _uiState.update { it.copy(isRunning = true, speed = 0f, throttle = 0f) }
    }

    fun stop() {
        sensorManager?.stop()
        sensorManager = null
        audioEngine.stop()
        _uiState.update { it.copy(isRunning = false, speed = 0f, throttle = 0f) }
    }

    /** Explicit teardown (also called from onCleared if used via the viewModel() delegate). */
    fun destroy() {
        stop()
        audioEngine.destroy()
    }

    override fun onCleared() {
        super.onCleared()
        destroy()
    }

    companion object {
        const val PRESET_COUNT = 5
    }
}
