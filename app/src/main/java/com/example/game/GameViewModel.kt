package com.example.game

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudUiState
import com.example.data.GameLiveStatus
import com.example.data.GamePreferencesRepository
import com.example.data.PlayerCloudRepository
import com.example.data.PlayerPaymentOrder
import com.example.data.RaceRecord
import com.example.data.SavedGameSettings
import com.example.data.TopUpPack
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
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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
    val driverName: String = "Street Racer",
    val driverEmail: String? = null,
    val cloudSyncError: String? = null,
    val isOfflineMode: Boolean = false,
)

class GameViewModel(
    val currentUserId: String,
    driverDisplayName: String,
    driverEmail: String?,
    private val cloudRepo: PlayerCloudRepository?,
    private val prefsRepo: GamePreferencesRepository,
    private val authSessionSignInMs: Long = 0L,
) : ViewModel() {
    val track = TrackSpline()
    val physics = CarPhysicsEngine(track)
    val soundManager = EngineSoundManager()

    private val _uiState = MutableStateFlow(
        GameUiState(
            driverName = driverDisplayName.ifBlank { "Street Racer" },
            driverEmail = driverEmail,
            isOfflineMode = cloudRepo == null,
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _telemetry = MutableStateFlow(TelemetryState())
    val telemetry: StateFlow<TelemetryState> = _telemetry.asStateFlow()

    private val _forceSignOutReason = MutableStateFlow<String?>(null)
    val forceSignOutReason: StateFlow<String?> = _forceSignOutReason.asStateFlow()

    private var latestUserRevokeMs = 0L
    private var latestGlobalRevokeMs = 0L

    private val _liveStatus = MutableStateFlow<GameLiveStatus?>(null)
    val liveStatus: StateFlow<GameLiveStatus?> = _liveStatus.asStateFlow()

    private val _isSubmittingOrder = MutableStateFlow(false)
    val isSubmittingOrder: StateFlow<Boolean> = _isSubmittingOrder.asStateFlow()

    private val _storeFeedback = MutableStateFlow<String?>(null)
    val storeFeedback: StateFlow<String?> = _storeFeedback.asStateFlow()

    val myPaymentOrdersState: StateFlow<CloudUiState<List<PlayerPaymentOrder>>> =
        if (cloudRepo == null) {
            MutableStateFlow<CloudUiState<List<PlayerPaymentOrder>>>(CloudUiState.Success(emptyList())).asStateFlow()
        } else {
            cloudRepo.observeMyPaymentOrders(currentUserId)
                .map<List<PlayerPaymentOrder>, CloudUiState<List<PlayerPaymentOrder>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing payment orders", rootError)
                    emit(CloudUiState.Error(rootError.message ?: "Failed to load orders"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = CloudUiState.Loading,
                )
        }

    val raceHistoryState: StateFlow<CloudUiState<List<RaceRecord>>> =
        if (cloudRepo == null) {
            MutableStateFlow<CloudUiState<List<RaceRecord>>>(CloudUiState.Success(emptyList())).asStateFlow()
        } else {
            cloudRepo.observeRaceHistory(currentUserId)
                .map<List<RaceRecord>, CloudUiState<List<RaceRecord>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing race history", rootError)
                    emit(CloudUiState.Error(rootError.message ?: "Failed to load race history"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = CloudUiState.Loading,
                )
        }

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
                val cur = _uiState.value
                val isFaster = cur.bestLapMs == null || lapMs < cur.bestLapMs
                prefsRepo.updateBestLapIfFaster(lapMs)
                if (isFaster) {
                    val updated = _uiState.value.copy(bestLapMs = lapMs)
                    _uiState.value = updated
                    syncProgressionToCloud(updated)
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

                val updated = cur.copy(
                    coins = newCoins,
                    diamonds = newDiamonds,
                    trophies = newTrophies,
                    wins = newWins,
                    totalRaces = newTotal,
                    lastEarnedCoins = baseCoins,
                    lastEarnedDiamonds = baseDiamonds,
                )
                _uiState.value = updated
                prefsRepo.saveCurrencyAndStats(newCoins, newDiamonds, newTrophies, newWins, newTotal)
                syncProgressionToCloud(updated)

                if (cloudRepo != null) {
                    val trackLabel = if (cur.isPvpDuel) "PvP Rival Duel" else cur.activeCareerEvent.trackTitle
                    val carName = CarSpec.byId(cur.selectedCar).name
                    cloudRepo.recordCompletedRace(
                        userId = currentUserId,
                        trackTitle = trackLabel,
                        raceMode = cur.selectedRaceMode.name,
                        carName = carName,
                        position = position,
                        earnedCoins = baseCoins,
                        earnedDiamonds = baseDiamonds,
                        pvpDuel = cur.isPvpDuel,
                        bestLapMs = _telemetry.value.bestLapTimeMs,
                    ).onFailure { err ->
                        _uiState.value = _uiState.value.copy(
                            cloudSyncError = err.localizedMessage ?: "Failed to save race log"
                        )
                    }
                }
            }
        }

        viewModelScope.launch {
            val saved: SavedGameSettings = prefsRepo.ensureScopedToUser(currentUserId)
            applySavedSettings(saved)

            if (cloudRepo == null) return@launch

            val firebaseUser = runCatching {
                FirebaseApp.getInstance()
                Firebase.auth.currentUser
            }.getOrNull()
            if (firebaseUser != null && firebaseUser.uid == currentUserId) {
                cloudRepo.ensureProfileInitialized(firebaseUser, saved)
                    .onFailure { err ->
                        _uiState.value = _uiState.value.copy(
                            cloudSyncError = err.localizedMessage ?: "Cloud profile sync error"
                        )
                    }
            }

            viewModelScope.launch {
                cloudRepo.observeLiveStatus()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing live status", firestoreError ?: error)
                    }
                    .collect { liveStatus ->
                        _liveStatus.value = liveStatus
                        latestGlobalRevokeMs = liveStatus?.globalSignOutBefore?.toDate()?.time ?: 0L
                        evaluateForcedSignOut()
                    }
            }

            cloudRepo.observeProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing profile", rootError)
                    _uiState.value = _uiState.value.copy(
                        cloudSyncError = rootError.message ?: "Cloud profile listener error"
                    )
                }
                .collect { profile ->
                    if (profile != null) {
                        val cloudSettings = profile.toSavedSettings()
                        applySavedSettings(cloudSettings, clearSyncError = true)
                        _uiState.value = _uiState.value.copy(
                            driverName = profile.displayName.ifBlank { "Street Racer" },
                            driverEmail = profile.email ?: _uiState.value.driverEmail,
                        )
                        latestUserRevokeMs = profile.forceSignOutAt?.toDate()?.time ?: 0L
                        evaluateForcedSignOut()
                    }
                }
        }
    }

    private fun evaluateForcedSignOut() {
        if (_forceSignOutReason.value != null) return
        val revokedAtMs = maxOf(latestUserRevokeMs, latestGlobalRevokeMs)
        if (revokedAtMs > 0L && authSessionSignInMs > 0L && revokedAtMs > authSessionSignInMs + 500L) {
            prepareForSignOut()
            _forceSignOutReason.value = "You were signed out by the Admin Panel. Please sign in with Google again."
        }
    }

    private fun applySavedSettings(
        saved: SavedGameSettings,
        clearSyncError: Boolean = false,
    ) {
        val cur = _uiState.value
        _uiState.value = cur.copy(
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
            cloudSyncError = if (clearSyncError) null else cur.cloudSyncError,
        )
        renderer.previewCarId = saved.selectedCar
        renderer.previewPaint = saved.selectedPaint
        renderer.previewRefit = saved.refit
        renderer.environment = saved.selectedEnvironment
        renderer.autoDayNightCycle = saved.autoDayNightCycle
        soundManager.setMuted(!saved.soundEnabled || _uiState.value.screen == AppScreen.GARAGE)
    }

    private fun syncCustomizationToCloud(state: GameUiState = _uiState.value) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            repo.syncGarageCustomization(
                userId = currentUserId,
                selectedCar = state.selectedCar,
                selectedPaint = state.selectedPaint,
                selectedEnvironment = state.selectedEnvironment,
                selectedRaceMode = state.selectedRaceMode,
                steeringMode = state.steeringMode,
                soundEnabled = state.soundEnabled,
                autoDayNightCycle = state.autoDayNightCycle,
                refit = state.refit,
            ).onSuccess {
                if (_uiState.value.cloudSyncError != null) {
                    _uiState.value = _uiState.value.copy(cloudSyncError = null)
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    cloudSyncError = err.localizedMessage ?: "Failed to sync garage customization"
                )
            }
        }
    }

    private fun syncProgressionToCloud(state: GameUiState = _uiState.value) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            repo.syncProgression(
                userId = currentUserId,
                coins = state.coins,
                diamonds = state.diamonds,
                trophies = state.trophies,
                wins = state.wins,
                totalRaces = state.totalRaces,
                bestLapMs = state.bestLapMs,
                upgrades = state.upgrades,
                selectedEnvironment = state.selectedEnvironment,
                selectedRaceMode = state.selectedRaceMode,
            ).onSuccess {
                if (_uiState.value.cloudSyncError != null) {
                    _uiState.value = _uiState.value.copy(cloudSyncError = null)
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    cloudSyncError = err.localizedMessage ?: "Failed to sync race progress"
                )
            }
        }
    }

    fun setGarageSubScreen(subScreen: GarageSubScreen) {
        _uiState.value = _uiState.value.copy(garageSubScreen = subScreen)
    }

    fun rotateGarage(deltaDeg: Float) {
        renderer.rotateGarageBy(deltaDeg)
    }

    fun selectCar(carId: CarClassId) {
        val updated = _uiState.value.copy(selectedCar = carId)
        _uiState.value = updated
        renderer.previewCarId = carId
        viewModelScope.launch { prefsRepo.saveCar(carId) }
        syncCustomizationToCloud(updated)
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
        val updated = _uiState.value.copy(selectedPaint = paint)
        _uiState.value = updated
        renderer.previewPaint = paint
        viewModelScope.launch { prefsRepo.savePaint(paint) }
        syncCustomizationToCloud(updated)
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
        val updated = _uiState.value.copy(refit = refit)
        _uiState.value = updated
        renderer.previewRefit = refit
        viewModelScope.launch { prefsRepo.saveRefit(refit) }
        syncCustomizationToCloud(updated)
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
        val updated = cur.copy(coins = newCoins, upgrades = updatedUpgrades)
        _uiState.value = updated
        viewModelScope.launch {
            prefsRepo.saveUpgrades(updatedUpgrades)
            prefsRepo.saveCurrencyAndStats(newCoins, cur.diamonds, cur.trophies, cur.wins, cur.totalRaces)
        }
        syncProgressionToCloud(updated)
    }

    fun selectEnvironment(env: WeatherEnvironment) {
        val updated = _uiState.value.copy(selectedEnvironment = env)
        _uiState.value = updated
        renderer.environment = env
        viewModelScope.launch { prefsRepo.saveEnvironment(env) }
        syncCustomizationToCloud(updated)
    }

    fun cycleEnvironment() {
        val envs = WeatherEnvironment.entries
        val next = envs[(envs.indexOf(_uiState.value.selectedEnvironment) + 1) % envs.size]
        selectEnvironment(next)
    }

    fun selectRaceMode(mode: RaceMode) {
        val updated = _uiState.value.copy(selectedRaceMode = mode)
        _uiState.value = updated
        viewModelScope.launch { prefsRepo.saveRaceMode(mode) }
        syncCustomizationToCloud(updated)
    }

    fun cycleSteeringMode() {
        val modes = SteeringMode.entries
        val next = modes[(modes.indexOf(_uiState.value.steeringMode) + 1) % modes.size]
        val updated = _uiState.value.copy(steeringMode = next)
        _uiState.value = updated
        resetControlInputs()
        viewModelScope.launch { prefsRepo.saveSteeringMode(next) }
        syncCustomizationToCloud(updated)
    }

    fun cycleCameraMode() {
        val modes = CameraMode.entries
        val next = modes[(modes.indexOf(_uiState.value.cameraMode) + 1) % modes.size]
        _uiState.value = _uiState.value.copy(cameraMode = next)
        renderer.cameraMode = next
    }

    fun toggleSound() {
        val newSound = !_uiState.value.soundEnabled
        val updated = _uiState.value.copy(soundEnabled = newSound)
        _uiState.value = updated
        soundManager.setMuted(!newSound || updated.screen == AppScreen.GARAGE || updated.isPaused)
        viewModelScope.launch { prefsRepo.saveSoundEnabled(newSound) }
        syncCustomizationToCloud(updated)
    }

    fun toggleAutoDayNight() {
        val next = !_uiState.value.autoDayNightCycle
        val updated = _uiState.value.copy(autoDayNightCycle = next)
        _uiState.value = updated
        renderer.autoDayNightCycle = next
        viewModelScope.launch { prefsRepo.saveAutoDayNight(next) }
        syncCustomizationToCloud(updated)
    }

    fun launchCareerEvent(event: CareerEvent) {
        activeAiPaceScale = event.aiPaceScale
        val updated = _uiState.value.copy(
            activeCareerEvent = event,
            selectedEnvironment = event.environment,
            selectedRaceMode = event.raceMode,
            isPvpDuel = false,
            lastEarnedCoins = 0,
            lastEarnedDiamonds = 0,
        )
        _uiState.value = updated
        renderer.environment = event.environment
        viewModelScope.launch {
            prefsRepo.saveEnvironment(event.environment)
            prefsRepo.saveRaceMode(event.raceMode)
        }
        syncCustomizationToCloud(updated)
        startRaceInternal(isPvp = false, paceScale = event.aiPaceScale)
    }

    fun launchPvpDuel() {
        activeAiPaceScale = 1.04f
        val updated = _uiState.value.copy(
            selectedRaceMode = RaceMode.RACE_3_LAPS,
            isPvpDuel = true,
            lastEarnedCoins = 0,
            lastEarnedDiamonds = 0,
        )
        _uiState.value = updated
        syncCustomizationToCloud(updated)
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

    fun prepareForSignOut() {
        resetControlInputs()
        soundManager.setMuted(true)
        soundManager.stop()
    }

    fun submitTopUpOrder(pack: TopUpPack, transactionRef: String) {
        if (_isSubmittingOrder.value) return
        val repo = cloudRepo
        if (repo == null) {
            _storeFeedback.value = "Top-Up Store is unavailable in Offline Mode."
            return
        }
        val status = _liveStatus.value
        val checkoutUrl = status?.paymentCheckoutUrl?.trim().orEmpty()
        if (status?.paymentEnabled != true || !checkoutUrl.startsWith("https://")) {
            _storeFeedback.value = "Top-Up checkout is not enabled by the Admin yet."
            return
        }
        val channelLabel = status.paymentProviderLabel.ifBlank { "Official Merchant Checkout" }
        val state = _uiState.value
        _isSubmittingOrder.value = true
        _storeFeedback.value = null
        viewModelScope.launch {
            repo.submitPaymentOrder(
                userId = currentUserId,
                playerName = state.driverName,
                playerEmail = state.driverEmail,
                pack = pack,
                transactionRef = transactionRef,
                paymentChannelLabel = channelLabel,
            ).onSuccess {
                _storeFeedback.value = "Order submitted! Coins & diamonds will credit once Admin approves."
            }.onFailure { err ->
                _storeFeedback.value = err.localizedMessage ?: "Failed to submit order."
            }
            _isSubmittingOrder.value = false
        }
    }

    fun clearStoreFeedback() {
        _storeFeedback.value = null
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

    private companion object {
        const val TAG = "GameVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
