package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GamePreferencesRepository
import com.example.data.SavedGameSettings
import com.example.graphics.EngineSoundManager
import com.example.graphics.GameGLRenderer
import com.example.model.AppScreen
import com.example.model.CameraMode
import com.example.model.CarClassId
import com.example.model.CarPaint
import com.example.model.CarSpec
import com.example.model.ControlInputs
import com.example.model.RaceMode
import com.example.model.SteeringMode
import com.example.model.TelemetryState
import com.example.model.WeatherEnvironment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class GameUiState(
    val screen: AppScreen = AppScreen.GARAGE,
    val selectedCar: CarClassId = CarClassId.VELOCE_GT,
    val selectedPaint: CarPaint = CarPaint.CRIMSON,
    val selectedEnvironment: WeatherEnvironment = WeatherEnvironment.SUNSET,
    val selectedRaceMode: RaceMode = RaceMode.RACE_3_LAPS,
    val steeringMode: SteeringMode = SteeringMode.BUTTONS,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val soundEnabled: Boolean = true,
    val bestLapMs: Long? = null,
    val isPaused: Boolean = false,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = GamePreferencesRepository(application.applicationContext)
    val track = TrackSpline()
    val physics = CarPhysicsEngine(track)
    val soundManager = EngineSoundManager()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _telemetry = MutableStateFlow(TelemetryState())
    val telemetry: StateFlow<TelemetryState> = _telemetry.asStateFlow()

    val renderer: GameGLRenderer = GameGLRenderer(
        track = track,
        physics = physics,
        soundManager = soundManager,
        onTelemetryUpdate = { state -> _telemetry.value = state },
    )

    // Multi-touch input accumulators
    private var leftSteerPressed = false
    private var rightSteerPressed = false
    private var analogSteer = 0f
    private var tiltSteer = 0f
    private var gasPressed = false
    private var brakePressed = false
    private var driftPressed = false
    private var nitroPressed = false

    init {
        physics.onLapCompleted = { lapMs ->
            viewModelScope.launch {
                val updated = prefsRepo.updateBestLapIfFaster(lapMs)
                if (updated) {
                    _uiState.value = _uiState.value.copy(bestLapMs = lapMs)
                }
            }
        }

        viewModelScope.launch {
            val saved: SavedGameSettings = prefsRepo.settingsFlow.first()
            _uiState.value = _uiState.value.copy(
                selectedCar = saved.selectedCar,
                selectedPaint = saved.selectedPaint,
                selectedEnvironment = saved.selectedEnvironment,
                selectedRaceMode = saved.selectedRaceMode,
                steeringMode = saved.steeringMode,
                soundEnabled = saved.soundEnabled,
                bestLapMs = saved.bestLapMs,
            )
            renderer.previewCarId = saved.selectedCar
            renderer.previewPaint = saved.selectedPaint
            renderer.environment = saved.selectedEnvironment
            soundManager.setMuted(!saved.soundEnabled || _uiState.value.screen == AppScreen.GARAGE)
        }
    }

    fun selectCar(carId: CarClassId) {
        _uiState.value = _uiState.value.copy(selectedCar = carId)
        renderer.previewCarId = carId
        viewModelScope.launch { prefsRepo.saveCar(carId) }
    }

    fun selectPaint(paint: CarPaint) {
        _uiState.value = _uiState.value.copy(selectedPaint = paint)
        renderer.previewPaint = paint
        viewModelScope.launch { prefsRepo.savePaint(paint) }
    }

    fun selectEnvironment(env: WeatherEnvironment) {
        _uiState.value = _uiState.value.copy(selectedEnvironment = env)
        renderer.environment = env
        viewModelScope.launch { prefsRepo.saveEnvironment(env) }
    }

    fun selectRaceMode(mode: RaceMode) {
        _uiState.value = _uiState.value.copy(selectedRaceMode = mode)
        viewModelScope.launch { prefsRepo.saveRaceMode(mode) }
    }

    fun cycleSteeringMode() {
        val modes = SteeringMode.entries
        val next = modes[(modes.indexOf(_uiState.value.steeringMode) + 1) % modes.size]
        _uiState.value = _uiState.value.copy(steeringMode = next)
        resetControlInputs()
        viewModelScope.launch { prefsRepo.saveSteeringMode(next) }
    }

    fun selectSteeringMode(mode: SteeringMode) {
        _uiState.value = _uiState.value.copy(steeringMode = mode)
        resetControlInputs()
        viewModelScope.launch { prefsRepo.saveSteeringMode(mode) }
    }

    fun cycleCameraMode() {
        val modes = CameraMode.entries
        val next = modes[(modes.indexOf(_uiState.value.cameraMode) + 1) % modes.size]
        _uiState.value = _uiState.value.copy(cameraMode = next)
        renderer.cameraMode = next
    }

    fun toggleSound() {
        val newSound = !_uiState.value.soundEnabled
        _uiState.value = _uiState.value.copy(soundEnabled = newSound)
        soundManager.setMuted(!newSound || _uiState.value.screen == AppScreen.GARAGE || _uiState.value.isPaused)
        viewModelScope.launch { prefsRepo.saveSoundEnabled(newSound) }
    }

    fun startRace() {
        val state = _uiState.value
        resetControlInputs()
        _uiState.value = state.copy(screen = AppScreen.RACING, isPaused = false)
        soundManager.setMuted(!state.soundEnabled)
        renderer.requestRaceStart(
            spec = CarSpec.byId(state.selectedCar),
            paint = state.selectedPaint,
            mode = state.selectedRaceMode,
            savedBestMs = state.bestLapMs,
        )
    }

    fun restartRace() {
        startRace()
    }

    fun repairAndRespawn() {
        resetControlInputs()
        physics.repairAndRespawn()
    }

    fun setPaused(paused: Boolean) {
        _uiState.value = _uiState.value.copy(isPaused = paused)
        renderer.isPaused = paused
        if (paused) resetControlInputs()
        soundManager.setMuted(paused || !_uiState.value.soundEnabled || _uiState.value.screen == AppScreen.GARAGE)
    }

    fun exitToGarage() {
        resetControlInputs()
        _uiState.value = _uiState.value.copy(screen = AppScreen.GARAGE, isPaused = false)
        renderer.returnToGarage()
        soundManager.setMuted(true)
    }

    fun onSteerLeftChanged(pressed: Boolean) {
        leftSteerPressed = pressed
        pushInputs()
    }

    fun onSteerRightChanged(pressed: Boolean) {
        rightSteerPressed = pressed
        pushInputs()
    }

    fun onAnalogSteerChanged(steer: Float) {
        analogSteer = steer.coerceIn(-1f, 1f)
        pushInputs()
    }

    fun onTiltSteerChanged(steer: Float) {
        tiltSteer = steer.coerceIn(-1f, 1f)
        pushInputs()
    }

    fun onGasChanged(pressed: Boolean) {
        gasPressed = pressed
        pushInputs()
    }

    fun onBrakeChanged(pressed: Boolean) {
        brakePressed = pressed
        pushInputs()
    }

    fun onDriftChanged(pressed: Boolean) {
        driftPressed = pressed
        pushInputs()
    }

    fun onNitroChanged(pressed: Boolean) {
        nitroPressed = pressed
        pushInputs()
    }

    private fun resetControlInputs() {
        leftSteerPressed = false
        rightSteerPressed = false
        analogSteer = 0f
        tiltSteer = 0f
        gasPressed = false
        brakePressed = false
        driftPressed = false
        nitroPressed = false
        renderer.controlInputs = ControlInputs()
    }

    private fun pushInputs() {
        val steerVal = when (_uiState.value.steeringMode) {
            SteeringMode.BUTTONS -> (if (rightSteerPressed) 1f else 0f) - (if (leftSteerPressed) 1f else 0f)
            SteeringMode.WHEEL -> analogSteer
            SteeringMode.TILT -> tiltSteer
        }
        renderer.controlInputs = ControlInputs(
            throttle = if (gasPressed) 1f else 0f,
            brake = if (brakePressed) 1f else 0f,
            steer = steerVal.coerceIn(-1f, 1f),
            drift = driftPressed,
            nitro = nitroPressed,
        )
    }

    fun onLifecycleResume() {
        soundManager.start()
        val s = _uiState.value
        soundManager.setMuted(!s.soundEnabled || s.screen == AppScreen.GARAGE || s.isPaused)
    }

    fun onLifecyclePause() {
        soundManager.setMuted(true)
        soundManager.stop()
        if (_uiState.value.screen == AppScreen.RACING && !_telemetry.value.raceFinished) {
            setPaused(true)
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundManager.stop()
    }
}
