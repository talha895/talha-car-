package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.graphics.BitmapFactory
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.game.GameUiState
import com.example.model.CarPaint
import com.example.model.CarSpec
import com.example.model.CareerEvent
import com.example.model.ExhaustStyle
import com.example.model.GarageSubScreen
import com.example.model.LiveryStyle
import com.example.model.PerformanceTier
import com.example.model.RaceMode
import com.example.model.SpoilerStyle
import com.example.model.SteeringMode
import com.example.model.WeatherEnvironment
import com.example.model.WheelStyle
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
    onSelectTier: (PerformanceTier) -> Unit,
    onCycleCar: (Int) -> Unit,
    onRotateGarage: (Float) -> Unit,
    onSelectSubScreen: (GarageSubScreen) -> Unit,
    onSelectPaint: (CarPaint) -> Unit,
    onSelectWheels: (WheelStyle) -> Unit,
    onSelectSpoiler: (SpoilerStyle) -> Unit,
    onSelectExhaust: (ExhaustStyle) -> Unit,
    onSelectLivery: (LiveryStyle) -> Unit,
    onUpgradePart: (String) -> Unit,
    onSelectEnvironment: (WeatherEnvironment) -> Unit,
    onToggleAutoDayNight: () -> Unit,
    onSelectRaceMode: (RaceMode) -> Unit,
    onCycleSteeringMode: () -> Unit,
    onToggleSound: () -> Unit,
    onLaunchCareerEvent: (CareerEvent) -> Unit,
    onLaunchPvpDuel: () -> Unit,
    onOpenWorldMap: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenStore: () -> Unit = {},
    onStartRace: () -> Unit,
) {
    val baseSpec = CarSpec.byId(uiState.selectedCar)
    val tunedSpec = uiState.upgrades.applyTo(baseSpec)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val isWide = maxWidth > maxHeight && maxWidth >= 520.dp

        // Full-area touch drag for spinning the 3D garage car smoothly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        onRotateGarage(dragAmount * 0.42f)
                    }
                },
        )

        // 1. Subscreen Full Overlays (Career City Grid / PvP VS Duel)
        when (uiState.garageSubScreen) {
            GarageSubScreen.CAREER -> {
                CareerCityOverlay(
                    uiState = uiState,
                    onLaunchEvent = onLaunchCareerEvent,
                    onBack = { onSelectSubScreen(GarageSubScreen.MAIN) },
                )
            }
            GarageSubScreen.PVP_VS -> {
                PvpVsDuelOverlay(
                    uiState = uiState,
                    tunedSpec = tunedSpec,
                    onChallenge = onLaunchPvpDuel,
                    onBack = { onSelectSubScreen(GarageSubScreen.MAIN) },
                )
            }
            GarageSubScreen.MAIN, GarageSubScreen.REFIT, GarageSubScreen.UPGRADE -> {
                if (isWide) {
                    LandscapeGarageLayout(
                        uiState = uiState,
                        tunedSpec = tunedSpec,
                        onSelectTier = onSelectTier,
                        onCycleCar = onCycleCar,
                        onSelectSubScreen = onSelectSubScreen,
                        onSelectPaint = onSelectPaint,
                        onSelectWheels = onSelectWheels,
                        onSelectSpoiler = onSelectSpoiler,
                        onSelectExhaust = onSelectExhaust,
                        onSelectLivery = onSelectLivery,
                        onUpgradePart = onUpgradePart,
                        onSelectEnvironment = onSelectEnvironment,
                        onToggleAutoDayNight = onToggleAutoDayNight,
                        onSelectRaceMode = onSelectRaceMode,
                        onOpenWorldMap = onOpenWorldMap,
                        onStartRace = onStartRace,
                    )
                } else {
                    PortraitGarageLayout(
                        uiState = uiState,
                        tunedSpec = tunedSpec,
                        onSelectTier = onSelectTier,
                        onCycleCar = onCycleCar,
                        onSelectSubScreen = onSelectSubScreen,
                        onSelectPaint = onSelectPaint,
                        onSelectWheels = onSelectWheels,
                        onSelectSpoiler = onSelectSpoiler,
                        onSelectExhaust = onSelectExhaust,
                        onSelectLivery = onSelectLivery,
                        onUpgradePart = onUpgradePart,
                        onSelectEnvironment = onSelectEnvironment,
                        onToggleAutoDayNight = onToggleAutoDayNight,
                        onSelectRaceMode = onSelectRaceMode,
                        onOpenWorldMap = onOpenWorldMap,
                        onStartRace = onStartRace,
                    )
                }
            }
        }

        // 2. Persistent Street-Racing Top Resource Header Bar
        GarageTopResourceBar(
            uiState = uiState,
            onBackFromSub = { onSelectSubScreen(GarageSubScreen.MAIN) },
            onCycleSteeringMode = onCycleSteeringMode,
            onToggleSound = onToggleSound,
            onOpenProfile = onOpenProfile,
            onOpenStore = onOpenStore,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
        )
    }
}

@Composable
private fun GarageTopResourceBar(
    uiState: GameUiState,
    onBackFromSub: () -> Unit,
    onCycleSteeringMode: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenStore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = CarbonVoid.copy(alpha = 0.86f),
        border = BorderStroke(0.5.dp, CarbonBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (uiState.garageSubScreen != GarageSubScreen.MAIN) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onBackFromSub)
                            .testTag("garage_sub_back"),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFF2E63),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Reply,
                            contentDescription = "Back to Garage",
                            tint = Color.White,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .size(18.dp),
                        )
                    }
                } else {
                    val context = LocalContext.current
                    val emblemBitmap by produceState<ImageBitmap?>(initialValue = null) {
                        value = withContext(Dispatchers.IO) {
                            runCatching {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                                BitmapFactory.decodeResource(context.resources, R.drawable.img_garage_hero_1796453351589, opts)
                                    ?.asImageBitmap()
                            }.getOrNull()
                        }
                    }
                    if (emblemBitmap != null) {
                        Image(
                            bitmap = emblemBitmap!!,
                            contentDescription = "Apex Street emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, RacingCrimson.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(RacingCrimson.copy(alpha = 0.25f))
                                .border(1.dp, RacingCrimson.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = "Apex Street emblem",
                                tint = RacingCrimson,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = "OPEN WORLD GT",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = TextPrimary,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(11.dp))
                        Text(
                            text = "${uiState.wins}/${uiState.totalRaces} WINS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = SolarAmber,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenStore)
                        .testTag("garage_open_store_button")
                        .semantics { contentDescription = "Open Top-Up Store" },
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Coins Counter
                    CurrencyChip(
                        icon = Icons.Default.MonetizationOn,
                        value = "%,d".format(uiState.coins),
                        tint = SolarAmber,
                    )
                    // Diamonds Counter + Store Plus
                    CurrencyChip(
                        icon = Icons.Default.Diamond,
                        value = "${uiState.diamonds}",
                        tint = TelemetryCyan,
                        showAddBadge = true,
                    )
                }

                Surface(
                    modifier = Modifier
                        .testTag("garage_steering_toggle")
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onCycleSteeringMode),
                    color = CarbonElevated,
                    border = BorderStroke(1.dp, CarbonBorder),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Icon(
                        imageVector = if (uiState.steeringMode == SteeringMode.TILT) Icons.Default.ScreenRotation else Icons.Default.SportsEsports,
                        contentDescription = "Steering mode: ${uiState.steeringMode.displayName}",
                        tint = TelemetryCyan,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(16.dp),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = CarbonElevated,
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("garage_sound_button"),
                    ) {
                        Icon(
                            imageVector = if (uiState.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle audio",
                            tint = if (uiState.soundEnabled) TextPrimary else TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                // Driver Google Profile / Sign Out chip
                Surface(
                    modifier = Modifier
                        .testTag("garage_profile_button")
                        .semantics { contentDescription = "Driver profile and cloud sync" }
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile),
                    shape = CircleShape,
                    color = TelemetryCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.7f)),
                ) {
                    Box(
                        modifier = Modifier.size(34.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = uiState.driverName.firstOrNull()?.uppercaseChar()?.toString() ?: "G",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = TelemetryCyan,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencyChip(
    icon: ImageVector,
    value: String,
    tint: Color,
    showAddBadge: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CarbonElevated,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            if (showAddBadge) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Top up store",
                    tint = NitroEmerald,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

@Composable
private fun LandscapeGarageLayout(
    uiState: GameUiState,
    tunedSpec: CarSpec,
    onSelectTier: (PerformanceTier) -> Unit,
    onCycleCar: (Int) -> Unit,
    onSelectSubScreen: (GarageSubScreen) -> Unit,
    onSelectPaint: (CarPaint) -> Unit,
    onSelectWheels: (WheelStyle) -> Unit,
    onSelectSpoiler: (SpoilerStyle) -> Unit,
    onSelectExhaust: (ExhaustStyle) -> Unit,
    onSelectLivery: (LiveryStyle) -> Unit,
    onUpgradePart: (String) -> Unit,
    onSelectEnvironment: (WeatherEnvironment) -> Unit,
    onToggleAutoDayNight: () -> Unit,
    onSelectRaceMode: (RaceMode) -> Unit,
    onOpenWorldMap: () -> Unit,
    onStartRace: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 56.dp, start = 12.dp, end = 12.dp, bottom = 10.dp),
    ) {
        val leftColWidth = if (maxWidth > 760.dp) 278.dp else 244.dp
        val compactHeight = maxHeight < 410.dp

        // Left Column: Class Tier Selector (D/C/B/A/S) + Car Name/PI + 4 Stat Cards + Upgrade/Refit/Weather
        Column(
            modifier = Modifier
                .width(leftColWidth)
                .fillMaxHeight()
                .align(Alignment.CenterStart),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ClassTierRow(
                    selectedTier = tunedSpec.id.tier,
                    onSelectTier = onSelectTier,
                )
                CarBannerHeader(spec = tunedSpec)

                if (uiState.garageSubScreen == GarageSubScreen.REFIT) {
                    RefitWorkshopPanel(
                        uiState = uiState,
                        onSelectPaint = onSelectPaint,
                        onSelectWheels = onSelectWheels,
                        onSelectSpoiler = onSelectSpoiler,
                        onSelectExhaust = onSelectExhaust,
                        onSelectLivery = onSelectLivery,
                        onBack = { onSelectSubScreen(GarageSubScreen.MAIN) },
                    )
                } else if (uiState.garageSubScreen == GarageSubScreen.UPGRADE) {
                    UpgradeTuningPanel(
                        uiState = uiState,
                        onUpgradePart = onUpgradePart,
                        onBack = { onSelectSubScreen(GarageSubScreen.MAIN) },
                    )
                } else {
                    StreetSpecPanel(spec = tunedSpec)
                    WeatherStrip(
                        selectedEnvironment = uiState.selectedEnvironment,
                        autoDayNightCycle = uiState.autoDayNightCycle,
                        onSelectEnvironment = onSelectEnvironment,
                        onToggleAutoDayNight = onToggleAutoDayNight,
                    )
                    RaceModeStrip(
                        selectedMode = uiState.selectedRaceMode,
                        onSelectRaceMode = onSelectRaceMode,
                    )
                }
            }

            // Bottom-left Upgrade / Refit action tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GarageTileButton(
                    title = "UPGRADE",
                    icon = Icons.Default.Build,
                    accent = SolarAmber,
                    selected = uiState.garageSubScreen == GarageSubScreen.UPGRADE,
                    onClick = {
                        onSelectSubScreen(
                            if (uiState.garageSubScreen == GarageSubScreen.UPGRADE) GarageSubScreen.MAIN else GarageSubScreen.UPGRADE,
                        )
                    },
                    tag = "tile_upgrade",
                    modifier = Modifier.weight(1f),
                )
                GarageTileButton(
                    title = "REFIT",
                    icon = Icons.Default.Palette,
                    accent = Color(0xFFFF2E63),
                    selected = uiState.garageSubScreen == GarageSubScreen.REFIT,
                    onClick = {
                        onSelectSubScreen(
                            if (uiState.garageSubScreen == GarageSubScreen.REFIT) GarageSubScreen.MAIN else GarageSubScreen.REFIT,
                        )
                    },
                    tag = "tile_refit",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Right Zone: Car Switcher Arrows (< >) + MAP + PVP + CAREER + RACE NOW
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(start = leftColWidth + 12.dp, bottom = if (compactHeight) 56.dp else 70.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TurntableArrowButton(isLeft = true, onClick = { onCycleCar(-1) }, tag = "car_prev_arrow")
            TurntableArrowButton(isLeft = false, onClick = { onCycleCar(1) }, tag = "car_next_arrow")
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = leftColWidth + 12.dp)
                .widthIn(max = 476.dp)
                .fillMaxWidth()
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StreetCtaButton(
                label = "MAP",
                icon = Icons.Default.Explore,
                gradient = listOf(Color(0xFF047857), NitroEmerald),
                textColor = CarbonVoid,
                onClick = onOpenWorldMap,
                tag = "garage_world_map_button",
                modifier = Modifier.weight(0.95f),
            )
            StreetCtaButton(
                label = "PVP",
                icon = Icons.Default.EmojiEvents,
                gradient = listOf(Color(0xFFB4780C), SolarAmber),
                textColor = CarbonVoid,
                onClick = { onSelectSubScreen(GarageSubScreen.PVP_VS) },
                tag = "cta_pvp",
                modifier = Modifier.weight(0.9f),
            )
            StreetCtaButton(
                label = "CAREER",
                icon = Icons.Default.Flag,
                gradient = listOf(Color(0xFF0A4D9E), TelemetryCyan),
                textColor = Color.White,
                onClick = { onSelectSubScreen(GarageSubScreen.CAREER) },
                tag = "cta_career",
                modifier = Modifier.weight(1.1f),
            )
            StreetCtaButton(
                label = "RACE",
                icon = Icons.Default.PlayArrow,
                gradient = listOf(RacingCrimson, Color(0xFFFF5E3A)),
                textColor = Color.White,
                onClick = onStartRace,
                tag = "start_race_button",
                modifier = Modifier.weight(1.1f),
            )
        }
    }
}

@Composable
private fun PortraitGarageLayout(
    uiState: GameUiState,
    tunedSpec: CarSpec,
    onSelectTier: (PerformanceTier) -> Unit,
    onCycleCar: (Int) -> Unit,
    onSelectSubScreen: (GarageSubScreen) -> Unit,
    onSelectPaint: (CarPaint) -> Unit,
    onSelectWheels: (WheelStyle) -> Unit,
    onSelectSpoiler: (SpoilerStyle) -> Unit,
    onSelectExhaust: (ExhaustStyle) -> Unit,
    onSelectLivery: (LiveryStyle) -> Unit,
    onUpgradePart: (String) -> Unit,
    onSelectEnvironment: (WeatherEnvironment) -> Unit,
    onToggleAutoDayNight: () -> Unit,
    onSelectRaceMode: (RaceMode) -> Unit,
    onOpenWorldMap: () -> Unit,
    onStartRace: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 56.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top-left Tier Bar + Car Title above the 3D showroom
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ClassTierRow(
                selectedTier = tunedSpec.id.tier,
                onSelectTier = onSelectTier,
            )
            CarBannerHeader(spec = tunedSpec)
        }

        // Open middle window with < > arrows flanking the spinning 3D car
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TurntableArrowButton(isLeft = true, onClick = { onCycleCar(-1) }, tag = "car_prev_arrow")
            TurntableArrowButton(isLeft = false, onClick = { onCycleCar(1) }, tag = "car_next_arrow")
        }

        // Bottom Workshop / Spec Deck
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            CarbonVoid.copy(alpha = 0.88f),
                            CarbonVoid.copy(alpha = 0.98f),
                        ),
                    ),
                )
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            when (uiState.garageSubScreen) {
                GarageSubScreen.REFIT -> {
                    RefitWorkshopPanel(
                        uiState = uiState,
                        onSelectPaint = onSelectPaint,
                        onSelectWheels = onSelectWheels,
                        onSelectSpoiler = onSelectSpoiler,
                        onSelectExhaust = onSelectExhaust,
                        onSelectLivery = onSelectLivery,
                        onBack = { onSelectSubScreen(GarageSubScreen.MAIN) },
                    )
                }
                GarageSubScreen.UPGRADE -> {
                    UpgradeTuningPanel(
                        uiState = uiState,
                        onUpgradePart = onUpgradePart,
                        onBack = { onSelectSubScreen(GarageSubScreen.MAIN) },
                    )
                }
                else -> {
                    StreetSpecPanel(spec = tunedSpec)
                    WeatherStrip(
                        selectedEnvironment = uiState.selectedEnvironment,
                        autoDayNightCycle = uiState.autoDayNightCycle,
                        onSelectEnvironment = onSelectEnvironment,
                        onToggleAutoDayNight = onToggleAutoDayNight,
                    )
                    RaceModeStrip(
                        selectedMode = uiState.selectedRaceMode,
                        onSelectRaceMode = onSelectRaceMode,
                    )
                    // Quick Paint Swatches
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        CarPaint.entries.forEach { paint ->
                            val isSel = paint == uiState.selectedPaint
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(paint.uiColor)
                                    .border(if (isSel) 2.dp else 1.dp, if (isSel) Color.White else CarbonBorder, CircleShape)
                                    .clickable { onSelectPaint(paint) },
                            )
                        }
                    }
                }
            }

            // Bottom Action Row: UPGRADE | REFIT | MAP | PVP
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GarageTileButton(
                    title = "UPGRADE",
                    icon = Icons.Default.Build,
                    accent = SolarAmber,
                    selected = uiState.garageSubScreen == GarageSubScreen.UPGRADE,
                    onClick = {
                        onSelectSubScreen(
                            if (uiState.garageSubScreen == GarageSubScreen.UPGRADE) GarageSubScreen.MAIN else GarageSubScreen.UPGRADE,
                        )
                    },
                    tag = "tile_upgrade",
                    modifier = Modifier.weight(1f),
                )
                GarageTileButton(
                    title = "REFIT",
                    icon = Icons.Default.Palette,
                    accent = Color(0xFFFF2E63),
                    selected = uiState.garageSubScreen == GarageSubScreen.REFIT,
                    onClick = {
                        onSelectSubScreen(
                            if (uiState.garageSubScreen == GarageSubScreen.REFIT) GarageSubScreen.MAIN else GarageSubScreen.REFIT,
                        )
                    },
                    tag = "tile_refit",
                    modifier = Modifier.weight(1f),
                )
                GarageTileButton(
                    title = "MAP",
                    icon = Icons.Default.Explore,
                    accent = NitroEmerald,
                    selected = false,
                    onClick = onOpenWorldMap,
                    tag = "garage_world_map_button",
                    modifier = Modifier.weight(0.9f),
                )
                GarageTileButton(
                    title = "PVP",
                    icon = Icons.Default.EmojiEvents,
                    accent = TelemetryCyan,
                    selected = false,
                    onClick = { onSelectSubScreen(GarageSubScreen.PVP_VS) },
                    tag = "cta_pvp",
                    modifier = Modifier.weight(0.85f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StreetCtaButton(
                    label = "CAREER CITIES",
                    icon = Icons.Default.Flag,
                    gradient = listOf(Color(0xFF0A4D9E), Color(0xFF1D9BF0)),
                    textColor = Color.White,
                    onClick = { onSelectSubScreen(GarageSubScreen.CAREER) },
                    tag = "cta_career",
                    modifier = Modifier.weight(1f),
                )
                StreetCtaButton(
                    label = "START RACE",
                    icon = Icons.Default.PlayArrow,
                    gradient = listOf(RacingCrimson, Color(0xFFFF5E3A)),
                    textColor = Color.White,
                    onClick = onStartRace,
                    tag = "start_race_button",
                    modifier = Modifier.weight(1.15f),
                )
            }
        }
    }
}

@Composable
private fun ClassTierRow(
    selectedTier: PerformanceTier,
    onSelectTier: (PerformanceTier) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PerformanceTier.entries.forEach { tier ->
            val selected = tier == selectedTier
            val bg by animateColorAsState(
                targetValue = if (selected) tier.accentColor.copy(alpha = 0.28f) else CarbonSurface.copy(alpha = 0.85f),
                animationSpec = tween(160),
                label = "tierBg",
            )
            Surface(
                modifier = Modifier
                    .size(width = 38.dp, height = 34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onSelectTier(tier) }
                    .testTag("tier_${tier.code.lowercase()}"),
                shape = RoundedCornerShape(6.dp),
                color = bg,
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) tier.accentColor else CarbonBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = tier.code,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) Color.White else TextSecondary,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CarBannerHeader(spec: CarSpec) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF0B1C34).copy(alpha = 0.88f),
        border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.name.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = spec.tagline,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = spec.id.tier.accentColor.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, spec.id.tier.accentColor),
            ) {
                Text(
                    text = "${spec.basePi}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun StreetSpecPanel(spec: CarSpec) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CarbonSurface.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, CarbonBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SpecStatBar(
                    label = "TOP SPD",
                    valueText = "${spec.topSpeedKmh.toInt()} km/h",
                    progress = (spec.topSpeedKmh / 350f).coerceIn(0f, 1f),
                    accent = TelemetryCyan,
                    modifier = Modifier.weight(1f),
                )
                SpecStatBar(
                    label = "ACC",
                    valueText = "${"%.1f".format(spec.zeroToHundredSec())}s",
                    progress = ((5.4f - spec.zeroToHundredSec()) / 3.6f).coerceIn(0f, 1f),
                    accent = TelemetryCyan,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SpecStatBar(
                    label = "NOS",
                    valueText = "+${(spec.nitroBoost * 42).toInt()} km/h",
                    progress = (spec.nitroBoost / 1.15f).coerceIn(0f, 1f),
                    accent = NitroEmerald,
                    modifier = Modifier.weight(1f),
                )
                SpecStatBar(
                    label = "OPERATE",
                    valueText = "${(spec.handling * 100).toInt()}%",
                    progress = (spec.handling / 1.1f).coerceIn(0f, 1f),
                    accent = NitroEmerald,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SpecStatBar(
    label: String,
    valueText: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val anim by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(240),
        label = "spec_$label",
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(CarbonVoid),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(anim)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent),
            )
        }
    }
}

@Composable
private fun WeatherStrip(
    selectedEnvironment: WeatherEnvironment,
    autoDayNightCycle: Boolean,
    onSelectEnvironment: (WeatherEnvironment) -> Unit,
    onToggleAutoDayNight: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleAutoDayNight)
                .testTag("day_night_cycle_button"),
            shape = RoundedCornerShape(8.dp),
            color = if (autoDayNightCycle) TelemetryCyan.copy(alpha = 0.22f) else CarbonElevated,
            border = BorderStroke(1.dp, if (autoDayNightCycle) TelemetryCyan else CarbonBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Autorenew,
                    contentDescription = "Toggle dynamic Day and Night cycle",
                    tint = if (autoDayNightCycle) TelemetryCyan else TextSecondary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (autoDayNightCycle) "CYCLE ON" else "DAY/NIGHT",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (autoDayNightCycle) TelemetryCyan else TextSecondary,
                )
            }
        }
        WeatherEnvironment.entries.forEach { env ->
            val selected = !autoDayNightCycle && env == selectedEnvironment
            val icon = when (env) {
                WeatherEnvironment.SUNSET -> Icons.Default.WbTwilight
                WeatherEnvironment.ALPINE_DAY -> Icons.Default.WbSunny
                WeatherEnvironment.NIGHT_NEON -> Icons.Default.NightlightRound
                WeatherEnvironment.RAINY_CITY -> Icons.Default.WaterDrop
                WeatherEnvironment.THUNDER_STORM -> Icons.Default.Thunderstorm
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectEnvironment(env) }
                    .testTag("env_${env.name.lowercase()}"),
                shape = RoundedCornerShape(8.dp),
                color = if (selected) SolarAmber.copy(alpha = 0.22f) else CarbonElevated,
                border = BorderStroke(1.dp, if (selected) SolarAmber else CarbonBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(icon, contentDescription = null, tint = if (selected) SolarAmber else TextSecondary, modifier = Modifier.size(14.dp))
                    Text(
                        text = env.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (selected) TextPrimary else TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun RaceModeStrip(
    selectedMode: RaceMode,
    onSelectRaceMode: (RaceMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RaceMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectRaceMode(mode) }
                    .testTag("mode_${mode.name.lowercase()}"),
                shape = RoundedCornerShape(8.dp),
                color = if (selected) RacingCrimson.copy(alpha = 0.24f) else CarbonElevated,
                border = BorderStroke(1.dp, if (selected) RacingCrimson else CarbonBorder),
            ) {
                Text(
                    text = mode.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (selected) TextPrimary else TextSecondary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun GarageTileButton(
    title: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.24f) else CarbonSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, if (selected) accent else accent.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StreetCtaButton(
    label: String,
    icon: ImageVector,
    gradient: List<Color>,
    textColor: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .testTag(tag),
        shape = RoundedCornerShape(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(gradient)),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(icon, contentDescription = null, tint = textColor, modifier = Modifier.size(17.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TurntableArrowButton(
    isLeft: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.85f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isLeft) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (isLeft) "Previous car" else "Next car",
                tint = CarbonVoid,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
