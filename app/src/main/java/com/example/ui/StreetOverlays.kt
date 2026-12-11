package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameUiState
import com.example.model.CarPaint
import com.example.model.CarSpec
import com.example.model.CarUpgrades
import com.example.model.CareerEvent
import com.example.model.CareerLeague
import com.example.model.ExhaustStyle
import com.example.model.LiveryStyle
import com.example.model.SpoilerStyle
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

private enum class RefitCategory(val label: String, val icon: ImageVector) {
    PAINT("PAINT", Icons.Default.Palette),
    WHEELS("WHEELS", Icons.Default.DirectionsCar),
    SPOILER("SPOILER", Icons.Default.Tune),
    EXHAUST("EXHAUST", Icons.Default.LocalGasStation),
    LIVERY("PAINTING", Icons.Default.Star),
}

@Composable
fun RefitWorkshopPanel(
    uiState: GameUiState,
    onSelectPaint: (CarPaint) -> Unit,
    onSelectWheels: (WheelStyle) -> Unit,
    onSelectSpoiler: (SpoilerStyle) -> Unit,
    onSelectExhaust: (ExhaustStyle) -> Unit,
    onSelectLivery: (LiveryStyle) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    var activeCat by remember { mutableStateOf(RefitCategory.PAINT) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = CarbonVoid.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, CarbonBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "GARAGE REFIT STUDIO",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "LIVE 3D PREVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TelemetryCyan,
                )
            }

            // Category selector strip styled like Street HD Racing's Refit grid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RefitCategory.entries.forEach { cat ->
                    val selected = cat == activeCat
                    val accent = Color(0xFFFF2E63)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeCat = cat }
                            .testTag("refit_cat_${cat.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent.copy(alpha = 0.22f) else CarbonElevated,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else CarbonBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (selected) accent else TextSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) TextPrimary else TextSecondary,
                            )
                        }
                    }
                }
            }

            when (activeCat) {
                RefitCategory.PAINT -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CarPaint.entries.forEach { paint ->
                            val selected = paint == uiState.selectedPaint
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectPaint(paint) }
                                    .padding(4.dp)
                                    .testTag("paint_${paint.name.lowercase()}"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(paint.uiColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else CarbonBorder,
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = paint.displayName,
                                            tint = if (paint == CarPaint.PEARL || paint == CarPaint.SOLAR_GOLD) CarbonVoid else Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = paint.displayName.split(" ").first(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = if (selected) TextPrimary else TextSecondary,
                                )
                            }
                        }
                    }
                }
                RefitCategory.WHEELS -> {
                    RefitOptionRow(
                        options = WheelStyle.entries.map { it to it.displayName },
                        selected = uiState.refit.wheels,
                        onSelect = onSelectWheels,
                    )
                }
                RefitCategory.SPOILER -> {
                    RefitOptionRow(
                        options = SpoilerStyle.entries.map { it to it.displayName },
                        selected = uiState.refit.spoiler,
                        onSelect = onSelectSpoiler,
                    )
                }
                RefitCategory.EXHAUST -> {
                    RefitOptionRow(
                        options = ExhaustStyle.entries.map { it to it.displayName },
                        selected = uiState.refit.exhaust,
                        onSelect = onSelectExhaust,
                    )
                }
                RefitCategory.LIVERY -> {
                    RefitOptionRow(
                        options = LiveryStyle.entries.map { it to it.displayName },
                        selected = uiState.refit.livery,
                        onSelect = onSelectLivery,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> RefitOptionRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (item, title) ->
            val isSel = item == selected
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(item) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSel) TelemetryCyan.copy(alpha = 0.2f) else CarbonElevated,
                border = BorderStroke(1.dp, if (isSel) TelemetryCyan else CarbonBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isSel) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = TelemetryCyan,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSel) TextPrimary else TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
fun UpgradeTuningPanel(
    uiState: GameUiState,
    onUpgradePart: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val u = uiState.upgrades

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = CarbonVoid.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "PERFORMANCE UPGRADES",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "STAGE ${u.totalLevel}/20",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarAmber,
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth < 330.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UpgradeCard(
                                title = "ENGINE",
                                subtitle = "+8.5 km/h",
                                level = u.engineLevel,
                                coins = uiState.coins,
                                accent = RacingCrimson,
                                onClick = { onUpgradePart("ENGINE") },
                                modifier = Modifier.weight(1f),
                            )
                            UpgradeCard(
                                title = "TURBO",
                                subtitle = "+ACCEL",
                                level = u.turboLevel,
                                coins = uiState.coins,
                                accent = SolarAmber,
                                onClick = { onUpgradePart("TURBO") },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UpgradeCard(
                                title = "TIRES",
                                subtitle = "+GRIP",
                                level = u.tiresLevel,
                                coins = uiState.coins,
                                accent = TelemetryCyan,
                                onClick = { onUpgradePart("TIRES") },
                                modifier = Modifier.weight(1f),
                            )
                            UpgradeCard(
                                title = "NITRO",
                                subtitle = "+JET",
                                level = u.nitroLevel,
                                coins = uiState.coins,
                                accent = NitroEmerald,
                                onClick = { onUpgradePart("NITRO") },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UpgradeCard(
                            title = "ENGINE",
                            subtitle = "+8.5 km/h",
                            level = u.engineLevel,
                            coins = uiState.coins,
                            accent = RacingCrimson,
                            onClick = { onUpgradePart("ENGINE") },
                            modifier = Modifier.weight(1f),
                        )
                        UpgradeCard(
                            title = "TURBO",
                            subtitle = "+ACCEL",
                            level = u.turboLevel,
                            coins = uiState.coins,
                            accent = SolarAmber,
                            onClick = { onUpgradePart("TURBO") },
                            modifier = Modifier.weight(1f),
                        )
                        UpgradeCard(
                            title = "TIRES",
                            subtitle = "+GRIP",
                            level = u.tiresLevel,
                            coins = uiState.coins,
                            accent = TelemetryCyan,
                            onClick = { onUpgradePart("TIRES") },
                            modifier = Modifier.weight(1f),
                        )
                        UpgradeCard(
                            title = "NITRO",
                            subtitle = "+JET",
                            level = u.nitroLevel,
                            coins = uiState.coins,
                            accent = NitroEmerald,
                            onClick = { onUpgradePart("NITRO") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeCard(
    title: String,
    subtitle: String,
    level: Int,
    coins: Int,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isMax = level >= CarUpgrades.MAX_LEVEL
    val cost = CarUpgrades.costForNextLevel(level)
    val canAfford = !isMax && coins >= cost

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = canAfford, onClick = onClick)
            .testTag("upgrade_${title.lowercase()}"),
        shape = RoundedCornerShape(12.dp),
        color = CarbonElevated,
        border = BorderStroke(1.dp, if (canAfford) accent.copy(alpha = 0.7f) else CarbonBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextPrimary,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = accent,
            )
            // Level pips
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (i in 1..CarUpgrades.MAX_LEVEL) {
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (i <= level) accent else CarbonVoid),
                    )
                }
            }
            Text(
                text = if (isMax) "MAXED" else "$$cost",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = when {
                    isMax -> NitroEmerald
                    canAfford -> SolarAmber
                    else -> TextSecondary
                },
            )
        }
    }
}

@Composable
fun CareerCityOverlay(
    uiState: GameUiState,
    onLaunchEvent: (CareerEvent) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var selectedLeague by remember { mutableStateOf(CareerLeague.AMATEUR) }
    val events = remember(selectedLeague) {
        CareerEvent.ALL.filter { it.league == selectedLeague }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        CarbonVoid.copy(alpha = 0.90f),
                        Color(0xFF0E1729).copy(alpha = 0.96f),
                    ),
                ),
            )
            .padding(top = 60.dp, start = 14.dp, end = 14.dp, bottom = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // League Tabs matching Street HD Racing Page 2
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CareerLeague.entries.forEach { league ->
                    val sel = league == selectedLeague
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedLeague = league },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) TextPrimary else CarbonElevated,
                        border = BorderStroke(1.dp, if (sel) TextPrimary else CarbonBorder),
                    ) {
                        Text(
                            text = league.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) CarbonVoid else TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 185.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(events, key = { it.id }) { ev ->
                    val envIcon = when (ev.environment) {
                        WeatherEnvironment.SUNSET -> Icons.Default.WbTwilight
                        WeatherEnvironment.ALPINE_DAY -> Icons.Default.WbSunny
                        WeatherEnvironment.NIGHT_NEON -> Icons.Default.NightlightRound
                        WeatherEnvironment.RAINY_CITY -> Icons.Default.WaterDrop
                        WeatherEnvironment.THUNDER_STORM -> Icons.Default.Thunderstorm
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onLaunchEvent(ev) }
                            .testTag("career_event_${ev.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = CarbonSurface,
                        border = BorderStroke(1.5.dp, ev.accentColor.copy(alpha = 0.7f)),
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(CarbonVoid, ev.accentColor.copy(alpha = 0.28f)),
                                        ),
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = ev.cityName.uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                    Icon(
                                        imageVector = envIcon,
                                        contentDescription = null,
                                        tint = ev.accentColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = ev.trackTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = ev.ruleLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = TelemetryCyan,
                                    )
                                    Text(
                                        text = "+$${ev.rewardCoins}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SolarAmber,
                                    )
                                }
                                Button(
                                    onClick = { onLaunchEvent(ev) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ev.accentColor),
                                ) {
                                    Text(
                                        text = "RACE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CarbonVoid,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PvpVsDuelOverlay(
    uiState: GameUiState,
    tunedSpec: CarSpec,
    onChallenge: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val rivalSpec = CarSpec.byId(com.example.model.CarClassId.TITAN_V8)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF0A1428).copy(alpha = 0.94f),
                        Color(0xFF1A0B18).copy(alpha = 0.94f),
                    ),
                ),
            )
            .padding(top = 68.dp, start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "STREET PVP CHALLENGE",
                style = MaterialTheme.typography.headlineMedium,
                color = SolarAmber,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Player Card
                DuelContenderCard(
                    driverName = "YOU",
                    carName = tunedSpec.name,
                    pi = tunedSpec.basePi,
                    trophies = uiState.trophies,
                    topKmh = tunedSpec.topSpeedKmh.toInt(),
                    accSec = tunedSpec.zeroToHundredSec(),
                    handling = tunedSpec.handling,
                    nitro = tunedSpec.nitroBoost,
                    accent = TelemetryCyan,
                    modifier = Modifier.weight(1f),
                )

                Text(
                    text = "VS",
                    style = MaterialTheme.typography.displayMedium,
                    color = SolarAmber,
                )

                // Rival Card
                DuelContenderCard(
                    driverName = "DJANGO15",
                    carName = rivalSpec.name,
                    pi = rivalSpec.basePi,
                    trophies = 2300,
                    topKmh = rivalSpec.topSpeedKmh.toInt(),
                    accSec = rivalSpec.zeroToHundredSec(),
                    handling = rivalSpec.handling,
                    nitro = rivalSpec.nitroBoost,
                    accent = RacingCrimson,
                    modifier = Modifier.weight(1f),
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "WIN REWARD: +$7,500",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarAmber,
                    )
                    Text(
                        text = "+25 GEMS",
                        style = MaterialTheme.typography.labelLarge,
                        color = TelemetryCyan,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onChallenge,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .height(52.dp)
                    .testTag("pvp_challenge_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SolarAmber),
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = CarbonVoid)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "CHALLENGE 1V1 DUEL",
                    style = MaterialTheme.typography.labelLarge,
                    color = CarbonVoid,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun DuelContenderCard(
    driverName: String,
    carName: String,
    pi: Int,
    trophies: Int,
    topKmh: Int,
    accSec: Float,
    handling: Float,
    nitro: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.8f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(driverName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(carName, style = MaterialTheme.typography.labelSmall, color = accent)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(14.dp))
                    Text("$trophies", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                }
            }
            Text("PI $pi", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            DuelStatLine("TOP", "$topKmh km/h", (topKmh / 350f).coerceIn(0f, 1f), accent)
            DuelStatLine("ACC", "${"%.1f".format(accSec)}s", ((5.5f - accSec) / 3.6f).coerceIn(0f, 1f), accent)
            DuelStatLine("NOS", "${(nitro * 100).toInt()}", nitro.coerceIn(0f, 1f), TelemetryCyan)
            DuelStatLine("HANDLING", "${(handling * 100).toInt()}", handling.coerceIn(0f, 1f), NitroEmerald)
        }
    }
}

@Composable
private fun DuelStatLine(label: String, valueText: String, frac: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(CarbonVoid),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color),
            )
        }
    }
}
