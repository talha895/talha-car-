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
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GameViewModel
import com.example.model.AppScreen
import com.example.model.SteeringMode
import com.example.ui.GarageScreen
import com.example.ui.RacingHud
import com.example.ui.WorldMapOverlay
import com.example.ui.theme.ApexDriveTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()
    private var glView: GLSurfaceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            ApexDriveTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
                var showWorldMap by remember { mutableStateOf(false) }

                TiltSteeringObserver(
                    enabled = uiState.screen == AppScreen.RACING &&
                        uiState.steeringMode == SteeringMode.TILT &&
                        !uiState.isPaused &&
                        !showWorldMap,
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
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
        viewModel.onLifecycleResume()
    }

    override fun onPause() {
        viewModel.onLifecyclePause()
        glView?.onPause()
        super.onPause()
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
