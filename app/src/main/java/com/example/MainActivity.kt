package com.example

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.view.Surface
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.isFirebaseInitialized
import com.example.auth.signOut
import com.example.data.GamePreferencesRepository
import com.example.data.PlayerCloudRepository
import com.example.game.GameViewModel
import com.example.model.AppScreen
import com.example.model.SteeringMode
import com.example.ui.AuthScreen
import com.example.ui.DriverProfileDialog
import com.example.ui.GarageScreen
import com.example.ui.RacingHud
import com.example.ui.TopUpStoreDialog
import com.example.ui.WorldMapOverlay
import com.example.ui.theme.ApexDriveTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            ApexDriveTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val isFirebaseReady = remember(context) { isFirebaseInitialized(context) }
    var offlineModeActive by remember { mutableStateOf(false) }

    if (!isFirebaseReady) {
        if (!offlineModeActive) {
            AuthScreen(
                isCheckingSession = false,
                isFirebaseReady = false,
                onAuthSuccess = {},
                onEnterOfflineMode = { offlineModeActive = true },
            )
        } else {
            OfflineGameSession(
                onExitOfflineMode = { offlineModeActive = false },
            )
        }
        return
    }

    OnlineAppContent()
}

@Composable
private fun OnlineAppContent() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var pendingSignOutNotice by remember { mutableStateOf<String?>(null) }
    var isCheckingSession by remember { mutableStateOf(auth.currentUser == null && pendingSignOutNotice == null) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null && pendingSignOutNotice == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { isCheckingSession = false },
                onUnauthenticated = { isCheckingSession = false },
                scope = scope,
            )
        } else {
            isCheckingSession = false
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            isCheckingSession = isCheckingSession,
            isFirebaseReady = true,
            externalNotice = pendingSignOutNotice,
            onDismissNotice = { pendingSignOutNotice = null },
            onAuthSuccess = {
                pendingSignOutNotice = null
                isCheckingSession = false
            },
        )
    } else {
        key(user.uid) {
            AuthenticatedGameSession(
                user = user,
                credentialManager = credentialManager,
                onForcedSignOut = { reason ->
                    pendingSignOutNotice = reason
                    isCheckingSession = false
                },
            )
        }
    }
}

@Composable
private fun OfflineGameSession(
    onExitOfflineMode: () -> Unit,
) {
    val viewModel: GameViewModel = viewModel(
        key = "offline_local_driver",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                GameViewModel(
                    currentUserId = "offline_local_driver",
                    driverDisplayName = "Offline Racer",
                    driverEmail = "Local Garage Mode",
                    cloudRepo = null,
                    prefsRepo = GamePreferencesRepository(app.applicationContext),
                    authSessionSignInMs = 0L,
                )
            }
        }
    )

    GameSessionContent(
        viewModel = viewModel,
        onPerformSignOut = { done ->
            done()
            onExitOfflineMode()
        },
        onForcedSignOut = { onExitOfflineMode() },
    )
}

@Composable
private fun AuthenticatedGameSession(
    user: FirebaseUser,
    credentialManager: CredentialManager,
    onForcedSignOut: (String) -> Unit,
) {
    val authSignInMs = remember(user.uid) {
        user.metadata?.lastSignInTimestamp?.takeIf { it > 0L } ?: 0L
    }
    val viewModel: GameViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dbResId = app.resources.getIdentifier(
                    "firestore_database_id",
                    "string",
                    app.packageName,
                )
                val db = if (dbResId != 0) {
                    FirebaseFirestore.getInstance(app.getString(dbResId))
                } else {
                    FirebaseFirestore.getInstance()
                }
                GameViewModel(
                    currentUserId = user.uid,
                    driverDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Street Racer",
                    driverEmail = user.email,
                    cloudRepo = PlayerCloudRepository(db),
                    prefsRepo = GamePreferencesRepository(app.applicationContext),
                    authSessionSignInMs = authSignInMs,
                )
            }
        }
    )

    val scope = rememberCoroutineScope()
    GameSessionContent(
        viewModel = viewModel,
        onPerformSignOut = { done ->
            signOut(
                credentialManager = credentialManager,
                scope = scope,
                onSignOutComplete = done,
            )
        },
        onForcedSignOut = onForcedSignOut,
    )
}

@Composable
private fun GameSessionContent(
    viewModel: GameViewModel,
    onPerformSignOut: (onComplete: () -> Unit) -> Unit,
    onForcedSignOut: (String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val raceHistoryState by viewModel.raceHistoryState.collectAsStateWithLifecycle()
    val liveStatus by viewModel.liveStatus.collectAsStateWithLifecycle()
    val myPaymentOrdersState by viewModel.myPaymentOrdersState.collectAsStateWithLifecycle()
    val isSubmittingOrder by viewModel.isSubmittingOrder.collectAsStateWithLifecycle()
    val storeFeedback by viewModel.storeFeedback.collectAsStateWithLifecycle()
    val forceSignOutReason by viewModel.forceSignOutReason.collectAsStateWithLifecycle()

    var showWorldMap by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showTopUpStore by remember { mutableStateOf(false) }
    var isSigningOut by remember { mutableStateOf(false) }
    var glView by remember { mutableStateOf<GLSurfaceView?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(forceSignOutReason) {
        val reason = forceSignOutReason
        if (reason != null && !isSigningOut) {
            isSigningOut = true
            viewModel.prepareForSignOut()
            onPerformSignOut {
                isSigningOut = false
                showProfileDialog = false
                showTopUpStore = false
                showWorldMap = false
                onForcedSignOut(reason)
            }
        }
    }

    DisposableEffect(lifecycleOwner, glView, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glView?.onResume()
                    viewModel.onLifecycleResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.onLifecyclePause()
                    glView?.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView?.onPause()
            viewModel.onLifecyclePause()
        }
    }

    TiltSteeringObserver(
        enabled = uiState.screen == AppScreen.RACING &&
            uiState.steeringMode == SteeringMode.TILT &&
            !uiState.isPaused &&
            !showWorldMap &&
            !showProfileDialog &&
            !showTopUpStore,
        onTiltChanged = viewModel::onTiltSteerChanged,
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent full-bleed OpenGL ES 3D Viewport
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    preserveEGLContextOnPause = true
                    setRenderer(viewModel.renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glView = this
                }
            },
        )

        when (uiState.screen) {
            AppScreen.GARAGE -> {
                GarageScreen(
                    uiState = uiState,
                    onSelectTier = viewModel::selectTier,
                    onCycleCar = viewModel::cycleCar,
                    onRotateGarage = viewModel::rotateGarage,
                    onSelectSubScreen = viewModel::setGarageSubScreen,
                    onSelectPaint = viewModel::selectPaint,
                    onSelectWheels = viewModel::selectWheels,
                    onSelectSpoiler = viewModel::selectSpoiler,
                    onSelectExhaust = viewModel::selectExhaust,
                    onSelectLivery = viewModel::selectLivery,
                    onUpgradePart = viewModel::upgradePart,
                    onSelectEnvironment = viewModel::selectEnvironment,
                    onToggleAutoDayNight = viewModel::toggleAutoDayNight,
                    onSelectRaceMode = viewModel::selectRaceMode,
                    onCycleSteeringMode = viewModel::cycleSteeringMode,
                    onToggleSound = viewModel::toggleSound,
                    onLaunchCareerEvent = viewModel::launchCareerEvent,
                    onLaunchPvpDuel = viewModel::launchPvpDuel,
                    onOpenWorldMap = { showWorldMap = true },
                    onOpenProfile = { showProfileDialog = true },
                    onOpenStore = {
                        viewModel.clearStoreFeedback()
                        showTopUpStore = true
                    },
                    onStartRace = viewModel::startRace,
                )
            }
            AppScreen.RACING -> {
                RacingHud(
                    uiState = uiState,
                    telemetry = telemetry,
                    miniMapPoints = viewModel.track.miniMapPoints,
                    miniMapSegments = viewModel.track.miniMapSegments,
                    shortcutMapPoints = viewModel.track.shortcutMiniMapPoints,
                    connectorMapPoints = viewModel.track.connectorMiniMapPoints,
                    expresswayMapPoints = viewModel.track.expresswayMiniMapPoints,
                    onOpenWorldMap = {
                        viewModel.setPaused(true)
                        showWorldMap = true
                    },
                    onSteerLeftChanged = viewModel::onSteerLeftChanged,
                    onSteerRightChanged = viewModel::onSteerRightChanged,
                    onAnalogSteerChanged = viewModel::onAnalogSteerChanged,
                    onGasChanged = viewModel::onGasChanged,
                    onBrakeChanged = viewModel::onBrakeChanged,
                    onDriftChanged = viewModel::onDriftChanged,
                    onNitroChanged = viewModel::onNitroChanged,
                    onCycleCamera = viewModel::cycleCameraMode,
                    onCycleWeather = viewModel::cycleEnvironment,
                    onToggleAutoDayNight = viewModel::toggleAutoDayNight,
                    onCycleSteeringMode = viewModel::cycleSteeringMode,
                    onToggleSound = viewModel::toggleSound,
                    onPauseToggle = { viewModel.setPaused(!uiState.isPaused) },
                    onRepairRespawn = viewModel::repairAndRespawn,
                    onRestart = viewModel::restartRace,
                    onExitToGarage = viewModel::exitToGarage,
                )
            }
        }

        if (showWorldMap) {
            WorldMapOverlay(
                miniMapSegments = viewModel.track.miniMapSegments,
                shortcutPoints = viewModel.track.shortcutMiniMapPoints,
                connectorPoints = viewModel.track.connectorMiniMapPoints,
                expresswayPoints = viewModel.track.expresswayMiniMapPoints,
                regionAnchors = viewModel.track.regionAnchors,
                worldPois = viewModel.track.worldPois,
                telemetry = telemetry,
                isFromGarage = uiState.screen == AppScreen.GARAGE,
                onTeleportToSample = { sampleIdx ->
                    showWorldMap = false
                    viewModel.teleportToSample(sampleIdx)
                },
                onClose = {
                    showWorldMap = false
                    if (uiState.screen == AppScreen.RACING) {
                        viewModel.setPaused(false)
                    }
                },
            )
        }

        if (showProfileDialog) {
            DriverProfileDialog(
                uiState = uiState,
                raceHistoryState = raceHistoryState,
                isSigningOut = isSigningOut,
                onDismiss = {
                    if (!isSigningOut) showProfileDialog = false
                },
                onSignOut = {
                    isSigningOut = true
                    viewModel.prepareForSignOut()
                    onPerformSignOut {
                        isSigningOut = false
                        showProfileDialog = false
                    }
                },
            )
        }

        if (showTopUpStore) {
            TopUpStoreDialog(
                liveStatus = liveStatus,
                ordersState = myPaymentOrdersState,
                isSubmitting = isSubmittingOrder,
                feedbackMessage = storeFeedback,
                isOfflineMode = uiState.isOfflineMode,
                onSubmitOrder = viewModel::submitTopUpOrder,
                onClearFeedback = viewModel::clearStoreFeedback,
                onDismiss = {
                    viewModel.clearStoreFeedback()
                    showTopUpStore = false
                },
            )
        }
    }
}

@Composable
private fun TiltSteeringObserver(
    enabled: Boolean,
    onTiltChanged: (Float) -> Unit,
) {
    val context = LocalContext.current

    DisposableEffect(enabled) {
        if (!enabled) {
            onTiltChanged(0f)
            return@DisposableEffect onDispose { }
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accel == null) {
            return@DisposableEffect onDispose { }
        }

        var filtered = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    context.display?.rotation ?: Surface.ROTATION_0
                } else {
                    @Suppress("DEPRECATION")
                    (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
                }

                val rawLateral = when (rotation) {
                    Surface.ROTATION_90 -> event.values[1]
                    Surface.ROTATION_270 -> -event.values[1]
                    Surface.ROTATION_180 -> event.values[0]
                    else -> -event.values[0]
                }

                // Deadzone + smooth low-pass filter
                val normalized = (rawLateral / 4.8f).coerceIn(-1f, 1f)
                val deadzoned = if (kotlin.math.abs(normalized) < 0.08f) 0f else normalized
                filtered += (deadzoned - filtered) * 0.28f
                onTiltChanged(filtered)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            sensorManager.unregisterListener(listener)
            onTiltChanged(0f)
        }
    }
}
