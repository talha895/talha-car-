package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.IslandRegionAnchor
import com.example.game.MiniMapSegment
import com.example.model.PoiType
import com.example.model.TelemetryState
import com.example.model.WorldPoi
import com.example.model.WorldZone
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.NitroEmerald
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun WorldMapOverlay(
    miniMapSegments: List<MiniMapSegment>,
    shortcutPoints: List<Pair<Float, Float>>,
    connectorPoints: List<Pair<Float, Float>>,
    expresswayPoints: List<Pair<Float, Float>> = emptyList(),
    regionAnchors: List<IslandRegionAnchor>,
    worldPois: List<WorldPoi>,
    telemetry: TelemetryState,
    isFromGarage: Boolean,
    onTeleportToSample: (Int) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val initialAnchor = remember(regionAnchors, telemetry.currentZone) {
        regionAnchors.firstOrNull { it.zone == telemetry.currentZone }
            ?: regionAnchors.firstOrNull()
    }
    var selectedRegion by remember { mutableStateOf(initialAnchor) }
    var selectedPoi by remember { mutableStateOf<WorldPoi?>(null) }
    var showLegend by remember { mutableStateOf(false) }

    val activeTitle = selectedPoi?.title ?: selectedRegion?.zone?.displayName ?: "Main City"
    val activeSubtitle = selectedPoi?.let { "${it.type.label} • ${it.zone.displayName}" }
        ?: selectedRegion?.zone?.subtitle
        ?: "Explore the entire Grand Island open world"
    val activeSampleIdx = selectedPoi?.sampleIndex ?: selectedRegion?.sampleIndex ?: 0
    val activeColor = selectedPoi?.type?.accentColor ?: selectedRegion?.zone?.badgeColor ?: TelemetryCyan

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A4F7A),
                        Color(0xFF062C49),
                        Color(0xFF041A2E),
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            val isWide = maxWidth > maxHeight && maxWidth >= 520.dp
            val isCompactHeight = maxHeight < 430.dp
            val topPad = if (isCompactHeight) 48.dp else 52.dp
            val bottomPad = if (isCompactHeight) 96.dp else 114.dp
            val legendWidth = if (maxWidth > 720.dp) 188.dp else 172.dp
            val density = LocalDensity.current

            // Interactive Grand Island Map Canvas + Pin Overlay
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (isWide) legendWidth + 8.dp else 0.dp,
                        top = topPad,
                        bottom = bottomPad,
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0C5B8A),
                                Color(0xFF0A749E),
                                Color(0xFF095882),
                            ),
                        ),
                    ),
            ) {
                val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val padPx = with(density) { 26.dp.toPx() }
                val mapSpan = (minOf(canvasW, canvasH) - padPx * 2f).coerceAtLeast(120f)
                val originX = (canvasW - mapSpan) * 0.5f
                val originY = (canvasH - mapSpan) * 0.5f

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("world_map_canvas")
                        .pointerInput(regionAnchors, worldPois, originX, originY, mapSpan) {
                            detectTapGestures { offset ->
                                val nx = ((offset.x - originX) / mapSpan).coerceIn(0f, 1f)
                                val nz = ((offset.y - originY) / mapSpan).coerceIn(0f, 1f)

                                val nearestPoi = worldPois.minByOrNull { hypot(it.normX - nx, it.normZ - nz) }
                                val poiDist = nearestPoi?.let { hypot(it.normX - nx, it.normZ - nz) } ?: 99f
                                val nearestAnchor = regionAnchors.minByOrNull { hypot(it.normX - nx, it.normZ - nz) }
                                val anchorDist = nearestAnchor?.let { hypot(it.normX - nx, it.normZ - nz) } ?: 99f

                                if (poiDist < 0.055f && poiDist <= anchorDist) {
                                    selectedPoi = nearestPoi
                                    selectedRegion = regionAnchors.firstOrNull { it.zone == nearestPoi?.zone }
                                } else if (nearestAnchor != null && anchorDist < 0.14f) {
                                    selectedPoi = null
                                    selectedRegion = nearestAnchor
                                }
                            }
                        },
                ) {
                    fun toScreen(nx: Float, nz: Float): Offset =
                        Offset(originX + nx * mapSpan, originY + nz * mapSpan)

                    // 1. Stylized Island Biome Silhouette matching the attached illustration
                    drawIslandBiomes(regionAnchors, ::toScreen, mapSpan)

                    // 2. Road Network matching Map Legend (Orange Highways, Blue Bridges, Dashed Tunnel, Yellow+White Dual Lanes)
                    drawIslandRoads(
                        segments = miniMapSegments,
                        shortcutPoints = shortcutPoints,
                        connectorPoints = connectorPoints,
                        expresswayPoints = expresswayPoints,
                        toScreen = ::toScreen,
                        mapSpan = mapSpan,
                    )

                    // 3. Points of Interest Markers (Checkered Race Flags & Facilities)
                    worldPois.forEach { poi ->
                        val p = toScreen(poi.normX, poi.normZ)
                        val isSel = selectedPoi?.id == poi.id
                        if (poi.type == PoiType.RACE_POINT) {
                            drawCheckeredFlag(p, isSel)
                        } else {
                            drawCircle(
                                color = CarbonVoid.copy(alpha = 0.85f),
                                radius = if (isSel) 9.dp.toPx() else 6.5.dp.toPx(),
                                center = p,
                            )
                            drawCircle(
                                color = poi.type.accentColor,
                                radius = if (isSel) 6.5.dp.toPx() else 4.5.dp.toPx(),
                                center = p,
                            )
                        }
                    }

                    // 4. Active Race Checkpoint
                    telemetry.nextCheckpointMapDot?.let { (cx, cz) ->
                        val cp = toScreen(cx, cz)
                        drawCircle(color = TelemetryCyan.copy(alpha = 0.28f), radius = 14.dp.toPx(), center = cp)
                        drawCircle(color = TelemetryCyan, radius = 6.dp.toPx(), center = cp)
                    }

                    // 5. AI Traffic & Rivals
                    telemetry.trafficMapDots.forEach { (tx, tz) ->
                        drawCircle(color = Color(0xFFE2E8F0).copy(alpha = 0.72f), radius = 2.6.dp.toPx(), center = toScreen(tx, tz))
                    }
                    telemetry.rivalMapDots.forEach { (rx, rz) ->
                        drawCircle(color = SolarAmber, radius = 4.6.dp.toPx(), center = toScreen(rx, rz))
                    }

                    // 6. Selected Target Highlight Ring
                    val targetNorm = selectedPoi?.let { it.normX to it.normZ }
                        ?: selectedRegion?.let { it.normX to it.normZ }
                    if (targetNorm != null) {
                        val tp = toScreen(targetNorm.first, targetNorm.second)
                        drawCircle(
                            color = activeColor.copy(alpha = 0.24f),
                            radius = 22.dp.toPx(),
                            center = tp,
                        )
                        drawCircle(
                            color = activeColor,
                            radius = 15.dp.toPx(),
                            center = tp,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }

                    // 7. Player Car Live Location Chevron (when racing/driving)
                    if (!isFromGarage) {
                        val pp = toScreen(telemetry.playerNormX, telemetry.playerNormZ)
                        drawCircle(color = RacingCrimson.copy(alpha = 0.30f), radius = 13.dp.toPx(), center = pp)
                        val deg = -(telemetry.playerHeadingRad * 180f / PI.toFloat()) + 180f
                        rotate(degrees = deg, pivot = pp) {
                            val arrow = Path().apply {
                                moveTo(pp.x, pp.y - 8.dp.toPx())
                                lineTo(pp.x + 6.dp.toPx(), pp.y + 6.dp.toPx())
                                lineTo(pp.x, pp.y + 3.dp.toPx())
                                lineTo(pp.x - 6.dp.toPx(), pp.y + 6.dp.toPx())
                                close()
                            }
                            drawPath(path = arrow, color = RacingCrimson)
                            drawPath(path = arrow, color = Color.White, style = Stroke(width = 1.2.dp.toPx()))
                        }
                    }
                }

                // Tappable Region Label Badges positioned over every Island District
                regionAnchors.forEach { anchor ->
                    val px = originX + anchor.normX * mapSpan
                    val py = originY + anchor.normZ * mapSpan
                    val isSel = selectedPoi == null && selectedRegion?.zone == anchor.zone
                    val isCurrent = !isFromGarage && telemetry.currentZone == anchor.zone

                    Surface(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (px - 44.dp.toPx()).roundToInt(),
                                    (py - 14.dp.toPx()).roundToInt(),
                                )
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedPoi = null
                                selectedRegion = anchor
                            }
                            .testTag("map_region_${anchor.zone.name.lowercase()}"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSel) anchor.zone.badgeColor else CarbonVoid.copy(alpha = 0.80f),
                        border = BorderStroke(
                            width = if (isSel || isCurrent) 1.5.dp else 1.dp,
                            color = when {
                                isSel -> Color.White
                                isCurrent -> RacingCrimson
                                else -> anchor.zone.badgeColor.copy(alpha = 0.7f)
                            },
                        ),
                    ) {
                        Text(
                            text = anchor.zone.displayName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = if (isSel) CarbonVoid else TextPrimary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                // Compass Rose inside Map Corner
                CompassRoseBadge(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                )
            }

            // Left Map Legend Panel (Always visible on Wide Screens, toggleable on Portrait)
            if (isWide || showLegend) {
                MapLegendPanel(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = topPad, bottom = bottomPad)
                        .width(legendWidth),
                    onClose = if (isWide) null else ({ showLegend = false }),
                )
            }

            // Top Header Strip: Grand Island Title + Legend Toggle + Close Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CarbonVoid.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.65f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Explore, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    text = "GRAND RACING ISLAND",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold),
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "Tap any region to teleport & drive",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = TelemetryCyan,
                                )
                            }
                        }
                    }

                    if (!isWide) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showLegend = !showLegend }
                                .testTag("world_map_legend_toggle"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (showLegend) TelemetryCyan.copy(alpha = 0.24f) else CarbonVoid.copy(alpha = 0.84f),
                            border = BorderStroke(1.dp, if (showLegend) TelemetryCyan else CarbonBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.Info, contentDescription = "Map Legend", tint = TelemetryCyan, modifier = Modifier.size(15.dp))
                                Text("LEGEND", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = CarbonVoid.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("world_map_close_button"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close World Map", tint = TextPrimary)
                    }
                }
            }

            // Bottom Region Quick-Select Strip + "DRIVE HERE" Action Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    regionAnchors.forEach { anchor ->
                        val isSel = selectedPoi == null && selectedRegion?.zone == anchor.zone
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .clickable {
                                    selectedPoi = null
                                    selectedRegion = anchor
                                },
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSel) anchor.zone.badgeColor else CarbonVoid.copy(alpha = 0.86f),
                            border = BorderStroke(1.dp, if (isSel) Color.White else anchor.zone.badgeColor.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = anchor.zone.displayName.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = if (isSel) CarbonVoid else TextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = CarbonVoid.copy(alpha = 0.92f),
                    border = BorderStroke(1.5.dp, activeColor.copy(alpha = 0.85f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = if (isCompactHeight) 7.dp else 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = activeColor.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, activeColor),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = activeColor,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(20.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = activeTitle.uppercase(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = activeSubtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Button(
                            onClick = { onTeleportToSample(activeSampleIdx) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("world_map_teleport_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NitroEmerald),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarbonVoid, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "DRIVE HERE",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = CarbonVoid,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawIslandBiomes(
    anchors: List<IslandRegionAnchor>,
    toScreen: (Float, Float) -> Offset,
    mapSpan: Float,
) {
    fun blob(zone: WorldZone, rx: Float, rz: Float, color: Color) {
        val a = anchors.firstOrNull { it.zone == zone } ?: return
        val c = toScreen(a.normX, a.normZ)
        drawOval(
            color = color,
            topLeft = Offset(c.x - rx * mapSpan, c.y - rz * mapSpan),
            size = Size(rx * 2f * mapSpan, rz * 2f * mapSpan),
        )
    }

    // Coastal reef glow under the whole island
    blob(WorldZone.CITY, 0.44f, 0.43f, Color(0xFF14B8A6).copy(alpha = 0.22f))
    blob(WorldZone.LIGHTHOUSE_POINT, 0.14f, 0.12f, Color(0xFF14B8A6).copy(alpha = 0.28f))

    // Main emerald island base
    blob(WorldZone.CITY, 0.38f, 0.37f, Color(0xFF1E5631))
    blob(WorldZone.HIGHWAY, 0.24f, 0.28f, Color(0xFF215E35))
    blob(WorldZone.FOREST_AREA, 0.16f, 0.14f, Color(0xFF166534))
    blob(WorldZone.HILL_AREA, 0.15f, 0.16f, Color(0xFF246A3B))

    // Snowy Mountains & Glacier Ridge (North)
    blob(WorldZone.MOUNTAIN, 0.17f, 0.11f, Color(0xFF64748B))
    blob(WorldZone.MOUNTAIN, 0.12f, 0.07f, Color(0xFFE2E8F0))

    // Desert Area (Northeast golden dunes)
    blob(WorldZone.DESERT_AREA, 0.15f, 0.12f, Color(0xFFD97706))
    blob(WorldZone.DESERT_AREA, 0.11f, 0.08f, Color(0xFFF59E0B))

    // Military Base (Northeast fortified tarmac)
    blob(WorldZone.MILITARY_BASE, 0.12f, 0.10f, Color(0xFF475569))

    // Airport & Racing Track (Southeast)
    blob(WorldZone.AIRPORT, 0.12f, 0.09f, Color(0xFF334155))
    blob(WorldZone.RACING_TRACK, 0.10f, 0.09f, Color(0xFF3F4B5B))

    // Port City Dock Quay (South)
    blob(WorldZone.PORT_CITY, 0.16f, 0.09f, Color(0xFF475569))

    // Beach City & Lighthouse Point (West / Southwest golden sand)
    blob(WorldZone.BEACH_CITY, 0.12f, 0.13f, Color(0xFFFBBF24))
    blob(WorldZone.LIGHTHOUSE_POINT, 0.09f, 0.08f, Color(0xFF226B3A))

    // Central Main City urban grid core
    blob(WorldZone.CITY, 0.13f, 0.15f, Color(0xFF334155))

    // Lake View Inner Turquoise Lagoon & Mini-Islands
    val lake = anchors.firstOrNull { it.zone == WorldZone.VALLEY_BRIDGE }
    if (lake != null) {
        val lc = toScreen(lake.normX, lake.normZ)
        drawOval(
            color = Color(0xFF0EA5E9),
            topLeft = Offset(lc.x - 0.10f * mapSpan, lc.y - 0.09f * mapSpan),
            size = Size(0.20f * mapSpan, 0.18f * mapSpan),
        )
        drawCircle(
            color = Color(0xFF22C55E),
            radius = 0.025f * mapSpan,
            center = Offset(lc.x - 0.02f * mapSpan, lc.y + 0.03f * mapSpan),
        )
    }

    // Airport Runway Stripes
    anchors.firstOrNull { it.zone == WorldZone.AIRPORT }?.let { ap ->
        val ac = toScreen(ap.normX, ap.normZ)
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(ac.x - 0.06f * mapSpan, ac.y - 0.018f * mapSpan),
            size = Size(0.12f * mapSpan, 0.036f * mapSpan),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawLine(
            color = Color.White,
            start = Offset(ac.x - 0.05f * mapSpan, ac.y),
            end = Offset(ac.x + 0.05f * mapSpan, ac.y),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
        )
    }
}

private fun DrawScope.drawIslandRoads(
    segments: List<MiniMapSegment>,
    shortcutPoints: List<Pair<Float, Float>>,
    connectorPoints: List<Pair<Float, Float>>,
    expresswayPoints: List<Pair<Float, Float>> = emptyList(),
    toScreen: (Float, Float) -> Offset,
    mapSpan: Float,
) {
    val roadW = (mapSpan * 0.020f).coerceIn(5.dp.toPx(), 10.dp.toPx())

    fun pathFrom(pts: List<Pair<Float, Float>>): Path {
        val path = Path()
        pts.forEachIndexed { idx, (nx, nz) ->
            val p = toScreen(nx, nz)
            if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        return path
    }

    // Base dark asphalt shadow across all segments
    segments.forEach { seg ->
        if (seg.points.size < 2) return@forEach
        val path = pathFrom(seg.points)
        drawPath(
            path = path,
            color = Color(0xFF0F172A),
            style = Stroke(width = roadW + 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }

    // Cross-island branches (Park-Lake Express, South-City Grand Highway & Northern Expressway)
    listOf(shortcutPoints, connectorPoints, expresswayPoints).forEach { branchPts ->
        if (branchPts.size >= 2) {
            val bp = pathFrom(branchPts)
            drawPath(bp, color = Color(0xFF0F172A), style = Stroke(width = roadW + 2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(bp, color = Color(0xFFFB923C), style = Stroke(width = roadW * 0.68f, cap = StrokeCap.Round))
            drawPath(bp, color = Color(0xFFFACC15), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
        }
    }

    // Legend-colored overlays per WorldZone
    segments.forEach { seg ->
        if (seg.points.size < 2) return@forEach
        val path = pathFrom(seg.points)
        when (seg.zone) {
            WorldZone.HIGHWAY -> {
                drawPath(path, color = Color(0xFFFB923C), style = Stroke(width = roadW * 0.78f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, color = Color(0xFFFACC15), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
            }
            WorldZone.VALLEY_BRIDGE, WorldZone.COASTAL_BRIDGE -> {
                drawPath(path, color = Color(0xFF0284C7), style = Stroke(width = roadW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, color = Color(0xFF38BDF8), style = Stroke(width = roadW * 0.46f, cap = StrokeCap.Round))
            }
            WorldZone.TUNNEL -> {
                drawPath(
                    path = path,
                    color = Color(0xFF94A3B8),
                    style = Stroke(
                        width = roadW * 0.65f,
                        cap = StrokeCap.Butt,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                    ),
                )
            }
            else -> {
                // Dedicated Yellow Racing Lane + Crisp White Normal Traffic Lane
                drawPath(path, color = Color(0xFF334155), style = Stroke(width = roadW * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, color = Color(0xFFFACC15), style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round))
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        cap = StrokeCap.Butt,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f), 0f),
                    ),
                )
            }
        }
    }
}

private fun DrawScope.drawCheckeredFlag(center: Offset, selected: Boolean) {
    val poleH = if (selected) 15.dp.toPx() else 12.dp.toPx()
    val flagW = if (selected) 11.dp.toPx() else 9.dp.toPx()
    val flagH = if (selected) 7.5.dp.toPx() else 6.dp.toPx()
    drawLine(
        color = Color.White,
        start = center,
        end = Offset(center.x, center.y - poleH),
        strokeWidth = 1.8.dp.toPx(),
    )
    val topLeft = Offset(center.x, center.y - poleH)
    drawRect(color = Color.White, topLeft = topLeft, size = Size(flagW, flagH))
    val cols = 3
    val rows = 2
    val cw = flagW / cols
    val ch = flagH / rows
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            if ((r + c) % 2 == 0) {
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(topLeft.x + c * cw, topLeft.y + r * ch),
                    size = Size(cw, ch),
                )
            }
        }
    }
}

@Composable
private fun CompassRoseBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(48.dp),
        shape = CircleShape,
        color = CarbonVoid.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, CarbonBorder),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("N", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = SolarAmber, modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp))
            Text("S", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextSecondary, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp))
            Text("W", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextSecondary, modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp))
            Text("E", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextSecondary, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp))
            Icon(Icons.Default.Explore, contentDescription = "Compass", tint = TelemetryCyan, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun MapLegendPanel(
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)?,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, CarbonBorder),
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "MAP LEGEND",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = TextPrimary,
                )
                if (onClose != null) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Hide legend",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onClose),
                    )
                }
            }

            LegendLineItem("Racing Lane", Color(0xFFFACC15))
            LegendLineItem("Normal Lane", Color.White)
            LegendLineItem("Highway", Color(0xFFFB923C))
            LegendLineItem("Bridge", Color(0xFF38BDF8))
            LegendLineItem("Tunnel", Color(0xFF94A3B8), dashed = true)

            Spacer(Modifier.height(2.dp))

            LegendIconItem("Race Point", Icons.Default.Flag, Color.White)
            LegendIconItem("Garage", Icons.Default.Garage, PoiType.GARAGE.accentColor)
            LegendIconItem("Fuel Station", Icons.Default.LocalGasStation, PoiType.FUEL_STATION.accentColor)
            LegendIconItem("Workshop", Icons.Default.Build, PoiType.WORKSHOP.accentColor)
            LegendIconItem("Hotel", Icons.Default.Hotel, PoiType.HOTEL.accentColor)
            LegendIconItem("Shop", Icons.Default.ShoppingCart, PoiType.SHOP.accentColor)
            LegendIconItem("Hospital", Icons.Default.LocalHospital, PoiType.HOSPITAL.accentColor)
            LegendIconItem("Park / Nature", Icons.Default.Park, PoiType.PARK.accentColor)
        }
    }
}

@Composable
private fun LegendLineItem(
    label: String,
    color: Color,
    dashed: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(modifier = Modifier.width(24.dp).height(6.dp)) {
            drawLine(
                color = color,
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 3.5.dp.toPx(),
                cap = if (dashed) StrokeCap.Butt else StrokeCap.Round,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f) else null,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = TextPrimary,
        )
    }
}

@Composable
private fun LegendIconItem(
    label: String,
    icon: ImageVector,
    tint: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = TextPrimary,
        )
    }
}
