package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameUiState
import com.example.game.MiniMapSegment
import com.example.model.RaceMode
import com.example.model.SteeringMode
import com.example.model.TelemetryState
import com.example.model.WeatherEnvironment
import com.example.model.WorldZone
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.NitroEmerald
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI

@Composable
fun RacingHud(
    uiState: GameUiState,
    telemetry: TelemetryState,
    miniMapPoints: List<Pair<Float, Float>>,
    miniMapSegments: List<MiniMapSegment>,
    shortcutMapPoints: List<Pair<Float, Float>>,
    connectorMapPoints: List<Pair<Float, Float>>,
    expresswayMapPoints: List<Pair<Float, Float>> = emptyList(),
    onOpenWorldMap: () -> Unit,
    onSteerLeftChanged: (Boolean) -> Unit,
    onSteerRightChanged: (Boolean) -> Unit,
    onAnalogSteerChanged: (Float) -> Unit,
    onGasChanged: (Boolean) -> Unit,
    onBrakeChanged: (Boolean) -> Unit,
    onDriftChanged: (Boolean) -> Unit,
    onNitroChanged: (Boolean) -> Unit,
    onCycleCamera: () -> Unit,
    onCycleWeather: () -> Unit,
    onToggleAutoDayNight: () -> Unit,
    onCycleSteeringMode: () -> Unit,
    onToggleSound: () -> Unit,
    onPauseToggle: () -> Unit,
    onRepairRespawn: () -> Unit,
    onRestart: () -> Unit,
    onExitToGarage: () -> Unit,
) {
    BackHandler {
        if (!telemetry.raceFinished) {
            onPauseToggle()
        } else {
            onExitToGarage()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val isCompactPortrait = maxWidth < 520.dp
        val isCompactHeight = maxHeight < 430.dp
        val useCompactControls = isCompactPortrait || isCompactHeight

        // Top HUD Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 6.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Left: Position & Lap Pill + Mini-map
            Column(verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 5.dp else 8.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonVoid.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, CarbonBorder.copy(alpha = 0.8f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (uiState.selectedRaceMode.hasAi) {
                            Column {
                                Text(
                                    text = "POS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = TextSecondary,
                                )
                                Text(
                                    text = "${formatPositionOrdinal(telemetry.position)}/${telemetry.totalRacers}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (telemetry.position == 1) SolarAmber else TextPrimary,
                                )
                            }
                        }
                        Column {
                            Text(
                                text = when {
                                    uiState.selectedRaceMode == RaceMode.FREE_DRIVE -> "MODE"
                                    uiState.selectedRaceMode.isSectorMission && telemetry.totalCheckpoints > 0 -> "CP"
                                    else -> "LAP"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = TextSecondary,
                            )
                            Text(
                                text = when {
                                    uiState.selectedRaceMode == RaceMode.FREE_DRIVE -> "FREE"
                                    uiState.selectedRaceMode.isSectorMission && telemetry.totalCheckpoints > 0 ->
                                        "${telemetry.checkpointIndex}/${telemetry.totalCheckpoints}"
                                    else -> "${telemetry.currentLap}/${telemetry.totalLaps}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                    }
                }

                // Current Open-World Zone & Day/Night Phase Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CarbonVoid.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "World zone",
                            tint = TelemetryCyan,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = telemetry.currentZoneName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                    }
                }

                TrackMiniMap(
                    trackPoints = miniMapPoints,
                    miniMapSegments = miniMapSegments,
                    shortcutPoints = shortcutMapPoints,
                    connectorPoints = connectorMapPoints,
                    expresswayPoints = expresswayMapPoints,
                    playerX = telemetry.playerNormX,
                    playerZ = telemetry.playerNormZ,
                    playerHeadingRad = telemetry.playerHeadingRad,
                    rivalDots = telemetry.rivalMapDots,
                    trafficDots = telemetry.trafficMapDots,
                    nextCheckpointDot = telemetry.nextCheckpointMapDot,
                    onClick = onOpenWorldMap,
                    modifier = Modifier.size(if (useCompactControls) 82.dp else 106.dp),
                )
            }

            // Center: Live Lap Timer & Best Lap + Day/Night Indicator
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggleAutoDayNight),
                shape = RoundedCornerShape(14.dp),
                color = CarbonVoid.copy(alpha = 0.72f),
                border = BorderStroke(
                    1.dp,
                    if (telemetry.isAutoDayNight) TelemetryCyan.copy(alpha = 0.7f) else CarbonBorder.copy(alpha = 0.8f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = formatLapTime(telemetry.currentLapTimeMs),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = if (isCompactPortrait) 17.sp else 20.sp,
                        ),
                        color = TextPrimary,
                    )
                    Text(
                        text = if (isCompactPortrait) {
                            telemetry.dayTimeLabel.uppercase()
                        } else {
                            "BEST ${formatLapTime(telemetry.bestLapTimeMs)} • ${telemetry.dayTimeLabel.uppercase()}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (telemetry.isAutoDayNight) TelemetryCyan else SolarAmber,
                    )
                }
            }

            // Right: Quick Action Controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val weatherIcon = when (uiState.selectedEnvironment) {
                    WeatherEnvironment.SUNSET -> Icons.Default.WbTwilight
                    WeatherEnvironment.ALPINE_DAY -> Icons.Default.WbSunny
                    WeatherEnvironment.NIGHT_NEON -> Icons.Default.NightlightRound
                    WeatherEnvironment.RAINY_CITY -> Icons.Default.WaterDrop
                    WeatherEnvironment.THUNDER_STORM -> Icons.Default.Thunderstorm
                }
                if (!isCompactPortrait) {
                    HudIconButton(
                        icon = Icons.Default.Autorenew,
                        contentDescription = "Toggle dynamic Day/Night cycle (${telemetry.dayTimeLabel})",
                        tint = if (telemetry.isAutoDayNight) TelemetryCyan else TextSecondary,
                        onClick = onToggleAutoDayNight,
                        tag = "hud_day_night_button",
                    )
                }
                HudIconButton(
                    icon = weatherIcon,
                    contentDescription = "Switch weather (${uiState.selectedEnvironment.displayName})",
                    tint = SolarAmber,
                    onClick = onCycleWeather,
                    tag = "hud_weather_button",
                )
                HudIconButton(
                    icon = Icons.Default.Videocam,
                    contentDescription = "Switch camera (${uiState.cameraMode.displayName})",
                    tint = TelemetryCyan,
                    onClick = onCycleCamera,
                    tag = "hud_camera_button",
                )
                HudIconButton(
                    icon = if (uiState.steeringMode == SteeringMode.TILT) Icons.Default.ScreenRotation else Icons.Default.SportsEsports,
                    contentDescription = "Switch steering mode (${uiState.steeringMode.displayName})",
                    tint = TextPrimary,
                    onClick = onCycleSteeringMode,
                    tag = "hud_steering_button",
                )
                if (!isCompactPortrait) {
                    HudIconButton(
                        icon = if (uiState.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Toggle audio",
                        tint = if (uiState.soundEnabled) TextPrimary else TextSecondary,
                        onClick = onToggleSound,
                        tag = "hud_sound_button",
                    )
                }
                HudIconButton(
                    icon = Icons.Default.Pause,
                    contentDescription = "Pause game",
                    tint = RacingCrimson,
                    onClick = onPauseToggle,
                    tag = "hud_pause_button",
                )
            }
        }

        // Center Warnings & Race Countdown
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(
                visible = telemetry.countdownValue >= 0 && !uiState.isPaused,
                enter = scaleIn() + fadeIn(),
                exit = fadeOut(),
            ) {
                val cdText = if (telemetry.countdownValue == 0) "GO!" else telemetry.countdownValue.toString()
                val cdColor = if (telemetry.countdownValue == 0) NitroEmerald else SolarAmber
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CarbonVoid.copy(alpha = 0.78f),
                    border = BorderStroke(2.dp, cdColor),
                ) {
                    Text(
                        text = cdText,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp),
                        color = cdColor,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp),
                    )
                }
            }

            AnimatedVisibility(
                visible = telemetry.isWrongWay && !uiState.isPaused,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RacingCrimson.copy(alpha = 0.9f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "WRONG WAY",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = telemetry.isDrifting && !telemetry.isWrongWay && !uiState.isPaused,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SolarAmber.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, SolarAmber),
                ) {
                    Text(
                        text = "DRIFT +NITRO",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            AnimatedVisibility(
                visible = telemetry.isAirborne && !telemetry.isExploded && !uiState.isPaused,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TelemetryCyan.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, TelemetryCyan),
                ) {
                    Text(
                        text = "AIRBORNE JUMP!",
                        style = MaterialTheme.typography.labelLarge,
                        color = TelemetryCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            val alertText = telemetry.recentAlert
            AnimatedVisibility(
                visible = alertText != null && !telemetry.isExploded && !uiState.isPaused,
                enter = scaleIn() + fadeIn(),
                exit = fadeOut(),
            ) {
                val msg = alertText.orEmpty()
                val alertColor = when {
                    msg.contains("BOMB") || msg.contains("WALL") || msg.contains("EXPLODED") -> RacingCrimson
                    msg.contains("SHORTCUT") || msg.contains("REPAIRED") -> TelemetryCyan
                    else -> SolarAmber
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonVoid.copy(alpha = 0.85f),
                    border = BorderStroke(1.5.dp, alertColor),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = alertColor,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            AnimatedVisibility(
                visible = telemetry.isOnFire && !telemetry.isExploded && alertText == null && !uiState.isPaused,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RacingCrimson.copy(alpha = 0.85f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = SolarAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "ENGINE ON FIRE!",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        // Bottom Controls & Speedometer Cluster
        if (!telemetry.raceFinished && !telemetry.isExploded && !uiState.isPaused) {
            if (isCompactPortrait) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SpeedometerCluster(
                        telemetry = telemetry,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        SteeringControlCluster(
                            steeringMode = uiState.steeringMode,
                            onSteerLeftChanged = onSteerLeftChanged,
                            onSteerRightChanged = onSteerRightChanged,
                            onAnalogSteerChanged = onAnalogSteerChanged,
                            compact = true,
                        )
                        PedalControlCluster(
                            nitroLevel = telemetry.nitroNormalized,
                            onGasChanged = onGasChanged,
                            onBrakeChanged = onBrakeChanged,
                            onDriftChanged = onDriftChanged,
                            onNitroChanged = onNitroChanged,
                            compact = true,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 8.dp else 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    SteeringControlCluster(
                        steeringMode = uiState.steeringMode,
                        onSteerLeftChanged = onSteerLeftChanged,
                        onSteerRightChanged = onSteerRightChanged,
                        onAnalogSteerChanged = onAnalogSteerChanged,
                        compact = useCompactControls,
                    )
                    SpeedometerCluster(telemetry = telemetry)
                    PedalControlCluster(
                        nitroLevel = telemetry.nitroNormalized,
                        onGasChanged = onGasChanged,
                        onBrakeChanged = onBrakeChanged,
                        onDriftChanged = onDriftChanged,
                        onNitroChanged = onNitroChanged,
                        compact = useCompactControls,
                    )
                }
            }
        }

        // Pause Overlay
        if (uiState.isPaused && !telemetry.raceFinished) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonVoid.copy(alpha = 0.74f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth()
                        .widthIn(max = 340.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = CarbonSurface,
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .padding(if (isCompactHeight) 16.dp else 22.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 12.dp),
                    ) {
                        Text(
                            text = "RACE PAUSED",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Steering: ${uiState.steeringMode.displayName} • Cam: ${uiState.cameraMode.displayName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Button(
                            onClick = onPauseToggle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("resume_race_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = RacingCrimson),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("RESUME", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("restart_race_button"),
                            border = BorderStroke(1.dp, CarbonBorder),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("RESTART", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onExitToGarage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("exit_garage_button"),
                            border = BorderStroke(1.dp, CarbonBorder),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Home, contentDescription = null, tint = TextSecondary)
                            Spacer(Modifier.width(6.dp))
                            Text("GARAGE", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Car Exploded Overlay
        if (telemetry.isExploded && !telemetry.raceFinished && !uiState.isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonVoid.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth()
                        .widthIn(max = 340.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = CarbonSurface,
                    border = BorderStroke(1.5.dp, RacingCrimson),
                ) {
                    Column(
                        modifier = Modifier
                            .padding(if (isCompactHeight) 16.dp else 22.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = RacingCrimson,
                            modifier = Modifier.size(if (isCompactHeight) 32.dp else 44.dp),
                        )
                        Text(
                            text = "CAR EXPLODED!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = RacingCrimson,
                        )
                        Text(
                            text = "Damage reached 100%. Repair your car to get back into the race.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Button(
                            onClick = onRepairRespawn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("respawn_car_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NitroEmerald),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = CarbonVoid)
                            Spacer(Modifier.width(6.dp))
                            Text("REPAIR & RESPAWN", style = MaterialTheme.typography.labelLarge, color = CarbonVoid)
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("exploded_restart_button"),
                            border = BorderStroke(1.dp, CarbonBorder),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("RESTART RACE", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onExitToGarage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("exploded_garage_button"),
                            border = BorderStroke(1.dp, CarbonBorder),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Home, contentDescription = null, tint = TextSecondary)
                            Spacer(Modifier.width(6.dp))
                            Text("GARAGE", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Race Finish Podium Overlay
        if (telemetry.raceFinished) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonVoid.copy(alpha = 0.80f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth()
                        .widthIn(max = 360.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = CarbonSurface,
                    border = BorderStroke(1.5.dp, if (telemetry.finishPosition == 1) SolarAmber else RacingCrimson),
                ) {
                    Column(
                        modifier = Modifier
                            .padding(if (isCompactHeight) 16.dp else 24.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = if (telemetry.finishPosition == 1) SolarAmber else TelemetryCyan,
                            modifier = Modifier.size(if (isCompactHeight) 34.dp else 44.dp),
                        )
                        Text(
                            text = if (uiState.selectedRaceMode.hasAi) {
                                if (telemetry.finishPosition == 1) "YOU WIN! 1ST PLACE" else "${formatPositionOrdinal(telemetry.finishPosition)} PLACE"
                            } else {
                                "SESSION COMPLETE"
                            },
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp),
                            color = if (telemetry.finishPosition == 1) SolarAmber else TextPrimary,
                        )
                        if (uiState.selectedRaceMode.isSectorMission) {
                            Text(
                                text = "${uiState.selectedRaceMode.displayName.uppercase()} FINISHED",
                                style = MaterialTheme.typography.labelSmall,
                                color = TelemetryCyan,
                            )
                        }
                        if (telemetry.isNewRecord) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SolarAmber.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, SolarAmber),
                            ) {
                                Text(
                                    text = "NEW TRACK RECORD!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SolarAmber,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        // Earned Coins & Gems Reward Strip
                        if (uiState.lastEarnedCoins > 0 || uiState.lastEarnedDiamonds > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = SolarAmber.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.6f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("+%,d".format(uiState.lastEarnedCoins), style = MaterialTheme.typography.labelLarge, color = SolarAmber)
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = TelemetryCyan.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.6f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Default.Diamond, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("+${uiState.lastEarnedDiamonds}", style = MaterialTheme.typography.labelLarge, color = TelemetryCyan)
                                    }
                                }
                            }
                        }

                        // Career Win Streak Strip (matching Page 4 progression bar)
                        val winInSeries = ((uiState.wins - 1).coerceAtLeast(0) % 9) + 1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            for (step in 1..9) {
                                val lit = step <= winInSeries && uiState.wins > 0
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (lit) NitroEmerald.copy(alpha = 0.28f) else CarbonElevated),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (lit) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = NitroEmerald, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CarbonElevated,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ResultRow("TOTAL TIME", formatLapTime(telemetry.totalRaceTimeMs))
                                ResultRow("BEST LAP", formatLapTime(telemetry.bestLapTimeMs))
                                ResultRow("LAST LAP", formatLapTime(telemetry.lastLapTimeMs))
                            }
                        }

                        Button(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("finish_race_again_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = RacingCrimson),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("RACE AGAIN", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onExitToGarage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("finish_garage_button"),
                            border = BorderStroke(1.dp, CarbonBorder),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Home, contentDescription = null, tint = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("BACK TO GARAGE", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    }
}

@Composable
private fun HudIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        shape = CircleShape,
        color = CarbonVoid.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, CarbonBorder.copy(alpha = 0.85f)),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(42.dp)
                .testTag(tag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun TrackMiniMap(
    trackPoints: List<Pair<Float, Float>>,
    miniMapSegments: List<MiniMapSegment>,
    shortcutPoints: List<Pair<Float, Float>>,
    connectorPoints: List<Pair<Float, Float>>,
    expresswayPoints: List<Pair<Float, Float>> = emptyList(),
    playerX: Float,
    playerZ: Float,
    playerHeadingRad: Float,
    rivalDots: List<Pair<Float, Float>>,
    trafficDots: List<Pair<Float, Float>>,
    nextCheckpointDot: Pair<Float, Float>?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("hud_world_map_button"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF08395C).copy(alpha = 0.85f),
        border = BorderStroke(1.2.dp, TelemetryCyan.copy(alpha = 0.65f)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(7.dp),
            ) {
                if (trackPoints.size < 3) return@Canvas
                val w = size.width
                val h = size.height

                // Island green mass inside the ocean frame
                val islandPath = Path()
                trackPoints.forEachIndexed { idx, (nx, nz) ->
                    val px = nx * w
                    val py = nz * h
                    if (idx == 0) islandPath.moveTo(px, py) else islandPath.lineTo(px, py)
                }
                islandPath.close()
                drawPath(path = islandPath, color = Color(0xFF1D4ED8).copy(alpha = 0.14f))
                drawPath(path = islandPath, color = Color(0xFF166534).copy(alpha = 0.55f))

                // Zone-colored road segments matching the Grand Island Map Legend
                if (miniMapSegments.isNotEmpty()) {
                    miniMapSegments.forEach { seg ->
                        if (seg.points.size < 2) return@forEach
                        val p = Path()
                        seg.points.forEachIndexed { idx, (nx, nz) ->
                            val px = nx * w
                            val py = nz * h
                            if (idx == 0) p.moveTo(px, py) else p.lineTo(px, py)
                        }
                        val col = when (seg.zone) {
                            WorldZone.HIGHWAY -> Color(0xFFFB923C)
                            WorldZone.VALLEY_BRIDGE, WorldZone.COASTAL_BRIDGE -> Color(0xFF38BDF8)
                            WorldZone.TUNNEL -> Color(0xFF94A3B8)
                            else -> Color(0xFFFACC15)
                        }
                        drawPath(
                            path = p,
                            color = Color(0xFF0F172A),
                            style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawPath(
                            path = p,
                            color = col,
                            style = Stroke(
                                width = 1.7.dp.toPx(),
                                cap = if (seg.zone == WorldZone.TUNNEL) StrokeCap.Butt else StrokeCap.Round,
                                pathEffect = if (seg.zone == WorldZone.TUNNEL) {
                                    PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                                } else null,
                            ),
                        )
                    }
                } else {
                    drawPath(
                        path = islandPath,
                        color = Color(0xFFFACC15),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Cross-Island Express Branches (Orange)
                listOf(shortcutPoints, connectorPoints, expresswayPoints).forEach { branch ->
                    if (branch.size >= 2) {
                        val bPath = Path()
                        branch.forEachIndexed { idx, (nx, nz) ->
                            val px = nx * w
                            val py = nz * h
                            if (idx == 0) bPath.moveTo(px, py) else bPath.lineTo(px, py)
                        }
                        drawPath(
                            path = bPath,
                            color = Color(0xFFFB923C).copy(alpha = 0.9f),
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }

                // Active Next Checkpoint Beacon
                if (nextCheckpointDot != null) {
                    val cx = nextCheckpointDot.first * w
                    val cy = nextCheckpointDot.second * h
                    drawCircle(
                        color = TelemetryCyan.copy(alpha = 0.35f),
                        radius = 5.5.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = TelemetryCyan,
                        radius = 2.8.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                }

                // AI Traffic vehicles
                trafficDots.forEach { (tx, tz) ->
                    drawCircle(
                        color = Color(0xFFE2E8F0).copy(alpha = 0.78f),
                        radius = 1.6.dp.toPx(),
                        center = Offset(tx * w, tz * h),
                    )
                }

                // Race Rivals
                rivalDots.forEach { (rx, rz) ->
                    drawCircle(
                        color = SolarAmber,
                        radius = 3.1.dp.toPx(),
                        center = Offset(rx * w, rz * h),
                    )
                }

                // Player directional chevron
                val px = playerX * w
                val pz = playerZ * h
                val deg = -(playerHeadingRad * 180f / PI.toFloat()) + 180f
                rotate(degrees = deg, pivot = Offset(px, pz)) {
                    val arrow = Path().apply {
                        moveTo(px, pz - 5.2.dp.toPx())
                        lineTo(px + 3.8.dp.toPx(), pz + 3.8.dp.toPx())
                        lineTo(px, pz + 1.8.dp.toPx())
                        lineTo(px - 3.8.dp.toPx(), pz + 3.8.dp.toPx())
                        close()
                    }
                    drawPath(path = arrow, color = RacingCrimson)
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp),
                shape = RoundedCornerShape(4.dp),
                color = CarbonVoid.copy(alpha = 0.84f),
            ) {
                Text(
                    text = "MAP",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.ExtraBold),
                    color = TelemetryCyan,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }
    }
}

@Composable
private fun SpeedometerCluster(
    telemetry: TelemetryState,
    modifier: Modifier = Modifier,
) {
    val healthColor = when {
        telemetry.carHealth > 60 -> NitroEmerald
        telemetry.carHealth > 40 -> SolarAmber
        else -> RacingCrimson
    }
    val borderColor = if (telemetry.isOnFire) RacingCrimson else CarbonBorder.copy(alpha = 0.9f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = CarbonVoid.copy(alpha = 0.74f),
        border = BorderStroke(if (telemetry.isOnFire) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = telemetry.speedKmh.toString().padStart(3, '0'),
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
                    color = if (telemetry.isNitroActive) TelemetryCyan else TextPrimary,
                )
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = "KM/H",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = TextSecondary,
                    )
                    Text(
                        text = "G${telemetry.gear}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarAmber,
                    )
                }
            }

            // Segmented RPM Bar
            Row(
                modifier = Modifier.width(136.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val segments = 12
                val litCount = (telemetry.rpmNormalized * segments).toInt().coerceIn(0, segments)
                for (i in 0 until segments) {
                    val segColor = when {
                        i >= litCount -> CarbonElevated
                        i >= 9 -> RacingCrimson
                        i >= 6 -> SolarAmber
                        else -> NitroEmerald
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(segColor),
                    )
                }
            }

            // Nitro Fuel Bar
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(CarbonElevated),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(telemetry.nitroNormalized.coerceIn(0f, 1f))
                        .height(5.dp)
                        .background(
                            Brush.horizontalGradient(listOf(TelemetryCyan, Color(0xFF38BDF8))),
                        ),
                )
            }

            // Car Health / Damage Bar
            Row(
                modifier = Modifier
                    .width(136.dp)
                    .testTag("car_health_indicator"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (telemetry.isOnFire) "FIRE" else "HP",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = healthColor,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(CarbonElevated),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((telemetry.carHealth / 100f).coerceIn(0f, 1f))
                            .height(5.dp)
                            .background(healthColor),
                    )
                }
                Text(
                    text = "${telemetry.carHealth}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = healthColor,
                )
            }
        }
    }
}

@Composable
private fun SteeringControlCluster(
    steeringMode: SteeringMode,
    onSteerLeftChanged: (Boolean) -> Unit,
    onSteerRightChanged: (Boolean) -> Unit,
    onAnalogSteerChanged: (Float) -> Unit,
    compact: Boolean,
) {
    when (steeringMode) {
        SteeringMode.BUTTONS -> {
            val btnSize = if (compact) 68.dp else 80.dp
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HoldControlPad(
                    label = null,
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Steer Left",
                    accentColor = TextPrimary,
                    onPressChanged = onSteerLeftChanged,
                    modifier = Modifier
                        .size(btnSize)
                        .testTag("steer_left_button"),
                )
                HoldControlPad(
                    label = null,
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Steer Right",
                    accentColor = TextPrimary,
                    onPressChanged = onSteerRightChanged,
                    modifier = Modifier
                        .size(btnSize)
                        .testTag("steer_right_button"),
                )
            }
        }
        SteeringMode.WHEEL -> {
            VirtualSteeringWheel(
                onSteerChanged = onAnalogSteerChanged,
                sizeDp = if (compact) 128 else 148,
            )
        }
        SteeringMode.TILT -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CarbonVoid.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, CarbonBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ScreenRotation,
                        contentDescription = null,
                        tint = TelemetryCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "TILT TO STEER",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun VirtualSteeringWheel(
    onSteerChanged: (Float) -> Unit,
    sizeDp: Int,
) {
    var steerValue by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .testTag("virtual_steering_wheel")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val halfW = (size.width * 0.45f).coerceAtLeast(1f)
                    val centerX = size.width * 0.5f
                    steerValue = ((down.position.x - centerX) / halfW).coerceIn(-1f, 1f)
                    onSteerChanged(steerValue)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.pressed } ?: break
                            steerValue = ((active.position.x - centerX) / halfW).coerceIn(-1f, 1f)
                            onSteerChanged(steerValue)
                        }
                    } finally {
                        steerValue = 0f
                        onSteerChanged(0f)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.44f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            rotate(degrees = steerValue * 78f, pivot = center) {
                // Outer rim
                drawCircle(
                    color = Color(0xCC1E293B),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 14.dp.toPx()),
                )
                drawCircle(
                    color = Color(0xFF475569),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
                // Red 12-o'clock motorsport marker
                drawArc(
                    color = RacingCrimson,
                    startAngle = -102f,
                    sweepAngle = 24f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = 14.dp.toPx()),
                )
                // Spokes
                drawLine(
                    color = Color(0xFF94A3B8),
                    start = Offset(center.x - radius + 8.dp.toPx(), center.y),
                    end = Offset(center.x + radius - 8.dp.toPx(), center.y),
                    strokeWidth = 7.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color(0xFF94A3B8),
                    start = center,
                    end = Offset(center.x, center.y + radius - 8.dp.toPx()),
                    strokeWidth = 7.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // Center hub
                drawCircle(
                    color = CarbonVoid,
                    radius = 16.dp.toPx(),
                    center = center,
                )
                drawCircle(
                    color = RacingCrimson,
                    radius = 6.dp.toPx(),
                    center = center,
                )
            }
        }
    }
}

@Composable
private fun PedalControlCluster(
    nitroLevel: Float,
    onGasChanged: (Boolean) -> Unit,
    onBrakeChanged: (Boolean) -> Unit,
    onDriftChanged: (Boolean) -> Unit,
    onNitroChanged: (Boolean) -> Unit,
    compact: Boolean,
) {
    val pedalW = if (compact) 62.dp else 74.dp
    val gasH = if (compact) 104.dp else 124.dp
    val auxSize = if (compact) 54.dp else 62.dp

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HoldControlPad(
                label = "NITRO",
                icon = Icons.Default.Bolt,
                contentDescription = "Activate Nitro Boost",
                accentColor = if (nitroLevel > 0.08f) TelemetryCyan else TextSecondary,
                onPressChanged = onNitroChanged,
                modifier = Modifier
                    .size(auxSize)
                    .testTag("nitro_button"),
            )
            HoldControlPad(
                label = "DRIFT",
                icon = null,
                contentDescription = "Handbrake Drift",
                accentColor = SolarAmber,
                onPressChanged = onDriftChanged,
                modifier = Modifier
                    .size(auxSize)
                    .testTag("drift_button"),
            )
        }

        HoldControlPad(
            label = "BRAKE",
            icon = null,
            contentDescription = "Brake and Reverse",
            accentColor = RacingCrimson,
            onPressChanged = onBrakeChanged,
            modifier = Modifier
                .width(pedalW)
                .height(gasH * 0.78f)
                .testTag("brake_pedal"),
        )

        HoldControlPad(
            label = "GAS",
            icon = null,
            contentDescription = "Accelerate",
            accentColor = NitroEmerald,
            onPressChanged = onGasChanged,
            modifier = Modifier
                .width(pedalW)
                .height(gasH)
                .testTag("gas_pedal"),
        )
    }
}

@Composable
private fun HoldControlPad(
    label: String?,
    icon: ImageVector?,
    contentDescription: String,
    accentColor: Color,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChanged(true)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.none { it.pressed }) break
                        }
                    } finally {
                        pressed = false
                        onPressChanged(false)
                    }
                }
            },
        shape = RoundedCornerShape(16.dp),
        color = if (pressed) accentColor.copy(alpha = 0.34f) else CarbonVoid.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (pressed) 2.dp else 1.2.dp,
            color = if (pressed) accentColor else accentColor.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (pressed) Color.White else accentColor,
                    modifier = Modifier.size(if (label == null) 36.dp else 22.dp),
                )
            }
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    ),
                    color = if (pressed) Color.White else accentColor,
                )
            }
        }
    }
}
