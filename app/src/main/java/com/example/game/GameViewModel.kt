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
import com.example.model.CarRefit
import com.example.model.CarSpec
import com.example.model.CarUpgrades
import com.example.model.CareerEvent
import com.example.model.ControlInputs
import com.example.model.ExhaustStyle
import com.example.model.GarageSubScreen
import com.example.model.LiveryStyle
import com.example.model.PerformanceTier
import com.example.model.RaceMode
import com.example.model.SpoilerStyle
import com.example.model.SteeringMode
import com.example.model.TelemetryState
import com.example.model.WeatherEnvironment
import com.example.model.WheelStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class GameUiState(
    val screen: AppScreen = AppScreen.GARAGE,
    val garageSubScreen: GarageSubScreen = GarageSubScreen.MAIN,
    val selectedCar: CarClassId = CarClassId.VELOCE_GT,
    val selectedPaint: CarPaint = CarPaint.CRIMSON,
    val selectedEnvironment: WeatherEnvironment = WeatherEnvironment.ALPINE_DAY,
    val selectedRaceMode: RaceMode = RaceMode.RACE_3_LAPS,
    val steeringMode: SteeringMode = SteeringMode.BUTTONS,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val soundEnabled: Boolean = true,
    val autoDayNightCycle: Boolean = false,
    val bestLapMs: Long? = null,
    val isPaused: Boolean = false,
    val coins: Int = 48500,
    val diamonds: Int = 120,
    val trophies: Int = 1450,
    val wins: Int = 3,
    val totalRaces: Int = 5,
    val upgrades: CarUpgrades = CarUpgrades(),
    val refit: CarRefit = CarRefit(),
    val activeCareerEvent: CareerEvent = CareerEvent.ALL.first(),
    val isPvpDuel: Boolean = false,
    val lastEarnedCoins: Int = 0,
    val lastEarnedDiamonds: Int = 0,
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

    private var activeAiPaceScale = 1.0f

    init {
        physics.onLapCompleted = { lapMs ->
            viewModelScope.launch {
                val updated = prefsRepo.updateBestLapIfFaster(lapMs)
                if (updated) {
                    _uiState.value = _uiState.value.copy(bestLapMs = lapMs)
                }
            }
        }

        physics.onRaceFinished = { position, hasAi ->
            viewModelScope.launch {
                val cur = _uiState.value
                val baseCoins = if (cur.isPvpDuel) {
                    if (position == 1) 7500 else 2200
                } else {
                    val ev = cur.activeCareerEvent
                    when (position) {
                        1 -> ev.rewardCoins
                        2 -> (ev.rewardCoins * 0.65f).toInt()
                        3 -> (ev.rewardCoins * 0.42f).toInt()
                        else -> (ev.rewardCoins * 0.25f).toInt()
                    }
                }
                val baseDiamonds = when {
                    cur.isPvpDuel && position == 1 -> 25
                    !hasAi -> 10
                    position == 1 -> cur.activeCareerEvent.rewardDiamonds
                    position == 2 -> (cur.activeCareerEvent.rewardDiamonds * 0.5f).toInt()
                    else -> 5
                }
                val trophyDelta = if (hasAi && position == 1) 45 else if (hasAi && position == 2) 18 else 5
                val won = !hasAi || position == 1
                val newCoins = cur.coins + baseCoins
                val newDiamonds = cur.diamonds + baseDiamonds
                val newTrophies = cur.trophies + trophyDelta
                val newWins = cur.wins + if (won) 1 else 0
                val newTotal = cur.totalRaces + 1

                _uiState.value = cur.copy(
                    coins = newCoins,
                    diamonds = newDiamonds,
                    trophies = newTrophies,
                    wins = newWins,
                    totalRaces = newTotal,
                    lastEarnedCoins = baseCoins,
                    lastEarnedDiamonds = baseDiamonds,
                )
                prefsRepo.saveCurrencyAndStats(newCoins, newDiamonds, newTrophies, newWins, newTotal)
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
                autoDayNightCycle = saved.autoDayNightCycle,
                bestLapMs = saved.bestLapMs,
                coins = saved.coins,
                diamonds = saved.diamonds,
                trophies = saved.trophies,
                wins = saved.wins,
                totalRaces = saved.totalRaces,
                upgrades = saved.upgrades,
                refit = saved.refit,
            )
            renderer.previewCarId = saved.selectedCar
            renderer.previewPaint = saved.selectedPaint
            renderer.previewRefit = saved.refit
            renderer.environment = saved.selectedEnvironment
            renderer.autoDayNightCycle = saved.autoDayNightCycle
            soundManager.setMuted(!saved.soundEnabled || _uiState.value.screen == AppScreen.GARAGE)
        }
    }

    fun setGarageSubScreen(subScreen: GarageSubScreen) {
        _uiState.value = _uiState.value.copy(garageSubScreen = subScreen)
    }

    fun rotateGarage(deltaDeg: Float) {
        renderer.rotateGarageBy(deltaDeg)
    }

    fun selectCar(carId: CarClassId) {
        _uiState.value = _uiState.value.copy(selectedCar = carId)
        renderer.previewCarId = carId
        viewModelScope.launch { prefsRepo.saveCar(carId) }
    }

    fun selectTier(tier: PerformanceTier) {
        val match = CarSpec.GARAGE_ORDER.firstOrNull { it.id.tier == tier } ?: return
        selectCar(match.id)
    }

    fun cycleCar(delta: Int) {
        val list = CarSpec.GARAGE_ORDER
        val idx = list.indexOfFirst { it.id == _uiState.value.selectedCar }.coerceAtLeast(0)
        val nextIdx = (idx + delta + list.size) % list.size
        selectCar(list[nextIdx].id)
    }

    fun selectPaint(paint: CarPaint) {
        _uiState.value = _uiState.value.copy(selectedPaint = paint)
        renderer.previewPaint = paint
        viewModelScope.launch { prefsRepo.savePaint(paint) }
    }

    fun selectSpoiler(style: SpoilerStyle) {
        val newRefit = _uiState.value.refit.copy(spoiler = style)
        updateRefit(newRefit)
    }

    fun selectWheels(style: WheelStyle) {
        val newRefit = _uiState.value.refit.copy(wheels = style)
        updateRefit(newRefit)
    }

    fun selectExhaust(style: ExhaustStyle) {
        val newRefit = _uiState.value.refit.copy(exhaust = style)
        updateRefit(newRefit)
    }

    fun selectLivery(style: LiveryStyle) {
        val newRefit = _uiState.value.refit.copy(livery = style)
        updateRefit(newRefit)
    }

    private fun updateRefit(refit: CarRefit) {
        _uiState.value = _uiState.value.copy(refit = refit)
        renderer.previewRefit = refit
        viewModelScope.launch { prefsRepo.saveRefit(refit) }
    }

    fun upgradePart(part: String) {
        val cur = _uiState.value
        val u = cur.upgrades
        val currentLevel = when (part) {
            "ENGINE" -> u.engineLevel
            "TURBO" -> u.turboLevel
            "TIRES" -> u.tiresLevel
            "NITRO" -> u.nitroLevel
            else -> CarUpgrades.MAX_LEVEL
        }
        if (currentLevel >= CarUpgrades.MAX_LEVEL) return
        val cost = CarUpgrades.costForNextLevel(currentLevel)
        if (cur.coins < cost) return

        val updatedUpgrades = when (part) {
            "ENGINE" -> u.copy(engineLevel = u.engineLevel + 1)
            "TURBO" -> u.copy(turboLevel = u.turboLevel + 1)
            "TIRES" -> u.copy(tiresLevel = u.tiresLevel + 1)
            "NITRO" -> u.copy(nitroLevel = u.nitroLevel + 1)
            else -> u
        }
        val newCoins = cur.coins - cost
        _uiState.value = cur.copy(coins = newCoins, upgrades = updatedUpgrades)
        viewModelScope.launch {
            prefsRepo.saveUpgrades(updatedUpgrades)
            prefsRepo.saveCurrencyAndStats(newCoins, cur.diamonds, cur.trophies, cur.wins, cur.totalRaces)
        }
    }

    fun selectEnvironment(env: WeatherEnvironment) {
        _uiState.value = _uiState.value.copy(selectedEnvironment = env)
        renderer.environment = env
        viewModelScope.launch { prefsRepo.saveEnvironment(env) }
    }

    fun cycleEnvironment() {
        val envs = WeatherEnvironment.entries
        val next = envs[(envs.indexOf(_uiState.value.selectedEnvironment) + 1) % envs.size]
        selectEnvironment(next)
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

    fun toggleAutoDayNight() {
        val next = !_uiState.value.autoDayNightCycle
        _uiState.value = _uiState.value.copy(autoDayNightCycle = next)
        renderer.autoDayNightCycle = next
        viewModelScope.launch { prefsRepo.saveAutoDayNight(next) }
    }

    fun launchCareerEvent(event: CareerEvent) {
        activeAiPaceScale = event.aiPaceScale
        _uiState.value = _uiState.value.copy(
            activeCareerEvent = event,
            selectedEnvironment = event.environment,
            selectedRaceMode = event.raceMode,
            isPvpDuel = false,
            lastEarnedCoins = 0,
            lastEarnedDiamonds = 0,
        )
        renderer.environment = event.environment
        viewModelScope.launch {
            prefsRepo.saveEnvironment(event.environment)
            prefsRepo.saveRaceMode(event.raceMode)
        }
        startRaceInternal(isPvp = false, paceScale = event.aiPaceScale)
    }

    fun launchPvpDuel() {
        activeAiPaceScale = 1.04f
        _uiState.value = _uiState.value.copy(
            selectedRaceMode = RaceMode.RACE_3_LAPS,
            isPvpDuel = true,
            lastEarnedCoins = 0,
            lastEarnedDiamonds = 0,
        )
        startRaceInternal(isPvp = true, paceScale = 1.04f)
    }

    fun startRace() {
        activeAiPaceScale = 1.0f
        _uiState.value = _uiState.value.copy(
            isPvpDuel = false,
            lastEarnedCoins = 0,
            lastEarnedDiamonds = 0,
        )
        startRaceInternal(isPvp = false, paceScale = 1.0f)
    }

    private fun startRaceInternal(isPvp: Boolean, paceScale: Float) {
        val state = _uiState.value
        val tunedSpec = state.upgrades.applyTo(CarSpec.byId(state.selectedCar))
        resetControlInputs()
        _uiState.value = state.copy(
            screen = AppScreen.RACING,
            garageSubScreen = GarageSubScreen.MAIN,
            isPaused = false,
        )
        soundManager.start()
        soundManager.setMuted(!state.soundEnabled)
        renderer.autoDayNightCycle = state.autoDayNightCycle
        renderer.requestRaceStart(
            spec = tunedSpec,
            paint = state.selectedPaint,
            mode = state.selectedRaceMode,
            savedBestMs = state.bestLapMs,
            refit = state.refit,
            aiPaceScale = paceScale,
            isPvpDuel = isPvp,
        )
    }

    fun restartRace() {
        startRaceInternal(_uiState.value.isPvpDuel, activeAiPaceScale)
    }

    fun repairAndRespawn() {
        resetControlInputs()
        physics.repairAndRespawn()
    }

    fun teleportToSample(sampleIdx: Int) {
        resetControlInputs()
        val cur = _uiState.value
        if (cur.screen == AppScreen.GARAGE) {
            _uiState.value = cur.copy(
                selectedRaceMode = RaceMode.FREE_DRIVE,
                isPvpDuel = false,
                lastEarnedCoins = 0,
                lastEarnedDiamonds = 0,
            )
            startRaceInternal(isPvp = false, paceScale = 1.0f)
        } else {
            setPaused(false)
        }
        renderer.requestTeleportToSample(sampleIdx)
    }

    fun setPaused(paused: Boolean) {
        _uiState.value = _uiState.value.copy(isPaused = paused)
        renderer.isPaused = paused
        if (paused) resetControlInputs()
        soundManager.setMuted(paused || !_uiState.value.soundEnabled || _uiState.value.screen == AppScreen.GARAGE)
    }

    fun exitToGarage() {
        resetControlInputs()
        _uiState.value = _uiState.value.copy(
            screen = AppScreen.GARAGE,
            garageSubScreen = GarageSubScreen.MAIN,
            isPaused = false,
        )
        renderer.returnToGarage()
        soundManager.setMuted(true)
        soundManager.stop()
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
        val s = _uiState.value
        if (s.screen == AppScreen.RACING) {
            soundManager.start()
            soundManager.setMuted(!s.soundEnabled || s.isPaused)
        } else {
            soundManager.setMuted(true)
        }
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
