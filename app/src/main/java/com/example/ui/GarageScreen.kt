package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameUiState
import com.example.model.CarClassId
import com.example.model.CarPaint
import com.example.model.CarSpec
import com.example.model.RaceMode
import com.example.model.SteeringMode
import com.example.model.WeatherEnvironment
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

@Composable
fun GarageScreen(
    uiState: GameUiState,
    onSelectCar: (CarClassId) -> Unit,
    onSelectPaint: (CarPaint) -> Unit,
    onSelectEnvironment: (WeatherEnvironment) -> Unit,
    onSelectRaceMode: (RaceMode) -> Unit,
    onCycleSteeringMode: () -> Unit,
    onToggleSound: () -> Unit,
    onStartRace: () -> Unit,
) {
    val selectedSpec = CarSpec.byId(uiState.selectedCar)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val isWide = maxWidth > 680.dp && maxWidth > maxHeight

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Left: Live 3D Showroom Viewport Header & Hero Badge
                Box(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                ) {
                    GarageTopBrandBar(
                        bestLapMs = uiState.bestLapMs,
                        soundEnabled = uiState.soundEnabled,
                        steeringMode = uiState.steeringMode,
                        onCycleSteeringMode = onCycleSteeringMode,
                        onToggleSound = onToggleSound,
                        modifier = Modifier.align(Alignment.TopStart),
                    )
                    CarTitleBadge(
                        spec = selectedSpec,
                        paint = uiState.selectedPaint,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = 8.dp),
                    )
                }

                // Right: Tuning & Race Launch Panel
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(24.dp),
                    color = CarbonSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    GarageControlDeck(
                        uiState = uiState,
                        selectedSpec = selectedSpec,
                        onSelectCar = onSelectCar,
                        onSelectPaint = onSelectPaint,
                        onSelectEnvironment = onSelectEnvironment,
                        onSelectRaceMode = onSelectRaceMode,
                        onStartRace = onStartRace,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                    )
                }
            }
        } else {
            // Portrait / Compact adaptive layout: Top open for live 3D rotating car, bottom tuning deck
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    GarageTopBrandBar(
                        bestLapMs = uiState.bestLapMs,
                        soundEnabled = uiState.soundEnabled,
                        steeringMode = uiState.steeringMode,
                        onCycleSteeringMode = onCycleSteeringMode,
                        onToggleSound = onToggleSound,
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Bottom Sheet over gradient so 3D car pops cleanly above
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    CarbonVoid.copy(alpha = 0.82f),
                                    CarbonVoid.copy(alpha = 0.96f),
                                ),
                            ),
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        CarTitleBadge(spec = selectedSpec, paint = uiState.selectedPaint)
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = CarbonSurface.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, CarbonBorder),
                        ) {
                            GarageControlDeck(
                                uiState = uiState,
                                selectedSpec = selectedSpec,
                                onSelectCar = onSelectCar,
                                onSelectPaint = onSelectPaint,
                                onSelectEnvironment = onSelectEnvironment,
                                onSelectRaceMode = onSelectRaceMode,
                                onStartRace = onStartRace,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GarageTopBrandBar(
    bestLapMs: Long?,
    soundEnabled: Boolean,
    steeringMode: SteeringMode,
    onCycleSteeringMode: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_garage_hero_1796453351589),
                contentDescription = "Apex Drive paddock artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, RacingCrimson.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
            )
            Column {
                Text(
                    text = "APEX DRIVE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = SolarAmber,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = if (bestLapMs != null) "BEST ${formatLapTime(bestLapMs)}" else "3D CIRCUIT SERIES",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarAmber,
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .testTag("garage_steering_toggle")
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCycleSteeringMode),
                color = CarbonSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, CarbonBorder),
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (steeringMode == SteeringMode.TILT) Icons.Default.ScreenRotation else Icons.Default.SportsEsports,
                        contentDescription = "Steering mode",
                        tint = TelemetryCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = steeringMode.displayName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = CarbonSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, CarbonBorder),
            ) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("garage_sound_button"),
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (soundEnabled) "Mute engine audio" else "Unmute engine audio",
                        tint = if (soundEnabled) TextPrimary else TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CarTitleBadge(
    spec: CarSpec,
    paint: CarPaint,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = spec.name.uppercase(),
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
        )
        Text(
            text = "${spec.tagline} • ${paint.displayName}",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
    }
}

@Composable
private fun GarageControlDeck(
    uiState: GameUiState,
    selectedSpec: CarSpec,
    onSelectCar: (CarClassId) -> Unit,
    onSelectPaint: (CarPaint) -> Unit,
    onSelectEnvironment: (WeatherEnvironment) -> Unit,
    onSelectRaceMode: (RaceMode) -> Unit,
    onStartRace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Car Class Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CarSpec.ALL.forEach { car ->
                val selected = car.id == uiState.selectedCar
                val bgColor by animateColorAsState(
                    targetValue = if (selected) RacingCrimson.copy(alpha = 0.22f) else CarbonElevated,
                    animationSpec = tween(180),
                    label = "carTabBg",
                )
                val borderColor by animateColorAsState(
                    targetValue = if (selected) RacingCrimson else CarbonBorder,
                    animationSpec = tween(180),
                    label = "carTabBorder",
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectCar(car.id) }
                        .testTag("car_select_${car.id.name.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = car.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) TextPrimary else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${car.topSpeedKmh.toInt()} KM/H",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (selected) SolarAmber else TextSecondary,
                        )
                    }
                }
            }
        }

        // 2. Performance Bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatMeter(
                label = "SPEED",
                value = (selectedSpec.topSpeedKmh / 290f).coerceIn(0f, 1f),
                accent = RacingCrimson,
                modifier = Modifier.weight(1f),
            )
            StatMeter(
                label = "HANDLING",
                value = selectedSpec.handling,
                accent = TelemetryCyan,
                modifier = Modifier.weight(1f),
            )
            StatMeter(
                label = "NITRO",
                value = selectedSpec.nitroBoost,
                accent = NitroEmerald,
                modifier = Modifier.weight(1f),
            )
        }

        // 3. Paint Swatches
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PAINT",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CarPaint.entries.forEach { paint ->
                    val isSelected = paint == uiState.selectedPaint
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(paint.uiColor)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color.White else CarbonBorder,
                                shape = CircleShape,
                            )
                            .clickable { onSelectPaint(paint) }
                            .testTag("paint_${paint.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = paint.displayName,
                                tint = if (paint == CarPaint.PEARL || paint == CarPaint.SOLAR_GOLD) CarbonVoid else Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // 4. Environment & Race Mode Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WeatherEnvironment.entries.forEach { env ->
                val selected = env == uiState.selectedEnvironment
                val icon = when (env) {
                    WeatherEnvironment.SUNSET -> Icons.Default.WbTwilight
                    WeatherEnvironment.ALPINE_DAY -> Icons.Default.WbSunny
                    WeatherEnvironment.NIGHT_NEON -> Icons.Default.NightlightRound
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectEnvironment(env) }
                        .testTag("env_${env.name.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) SolarAmber.copy(alpha = 0.2f) else CarbonElevated,
                    border = BorderStroke(1.dp, if (selected) SolarAmber else CarbonBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) SolarAmber else TextSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = env.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) TextPrimary else TextSecondary,
                        )
                    }
                }
            }
        }

        // 5. Race Mode Selector + Start Race CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RaceMode.entries.forEach { mode ->
                val selected = mode == uiState.selectedRaceMode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectRaceMode(mode) }
                        .testTag("mode_${mode.name.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) TelemetryCyan.copy(alpha = 0.16f) else CarbonElevated,
                    border = BorderStroke(1.dp, if (selected) TelemetryCyan else CarbonBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (mode == RaceMode.FREE_DRIVE) Icons.Default.Speed else Icons.Default.Flag,
                            contentDescription = null,
                            tint = if (selected) TelemetryCyan else TextSecondary,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = mode.displayName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (selected) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Button(
            onClick = onStartRace,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("start_race_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RacingCrimson,
                contentColor = Color.White,
            ),
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "START 3D RACE",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun StatMeter(
    label: String,
    value: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val animatedVal by animateFloatAsState(
        targetValue = value.coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "stat_$label",
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextSecondary,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(CarbonVoid),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedVal)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent),
            )
        }
    }
}
