package com.example.game

import com.example.model.PoiType
import com.example.model.RaceMode
import com.example.model.WorldPoi
import com.example.model.WorldZone
import kotlin.math.abs
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }

    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )

    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
}

data class TrackSample(
    val index: Int,
    val position: Vec3,
    val forward: Vec3,
    val right: Vec3,
    val up: Vec3,
    val distance: Float,
    val curvature: Float,
    val t: Float,
    val zone: WorldZone = WorldZone.CITY,
    val halfWidth: Float = 8.4f,
)

data class TrackProjection(
    val sample: TrackSample,
    val lateralOffset: Float, // positive = right of centerline, negative = left
    val distanceSquared: Float,
)

data class JumpRamp(
    val x: Float,
    val y: Float,
    val z: Float,
    val fwdX: Float,
    val fwdZ: Float,
    val rightX: Float,
    val rightZ: Float,
    val width: Float,
    val length: Float,
    val height: Float,
    val launchBoost: Float,
)

data class BombSpawn(
    val x: Float,
    val y: Float,
    val z: Float,
)

data class CheckpointGate(
    val index: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val fwdX: Float,
    val fwdZ: Float,
    val rightX: Float,
    val rightZ: Float,
    val halfWidth: Float,
    val distance: Float,
    val isFinish: Boolean,
)

data class WaterfallSpec(
    val topPos: Vec3,
    val bottomPos: Vec3,
    val rightVec: Vec3,
    val width: Float,
)

data class IslandRegionAnchor(
    val zone: WorldZone,
    val sampleIndex: Int,
    val normX: Float,
    val normZ: Float,
)

data class MiniMapSegment(
    val points: List<Pair<Float, Float>>,
    val zone: WorldZone,
)

/**
 * Connected Grand Island Open-World Racing Network (~4,600m main grand loop + 2 paved cross-island expressways):
 * Center: Main City (Skyscrapers, Central Spire, Garage, Fuel Station, Workshop, Hotel, Shop, Hospital, Park)
 * NW: Forest Area -> N: Snowy Mountains + Waterfalls + Mountain Tunnel -> NE: Desert Area & Military Base
 * E: Lake View Island Bridge & Hill Area (Radio Tower) -> SE: Airport Runway & Racing Track Stadium
 * S: Port City (Cranes & Cargo Ship) -> SW: Twin Suspension Bridges & Lighthouse Point -> W: Beach City & Highway
 */
class TrackSpline(samplesPerSegment: Int = 16) {
    val roadHalfWidth = 8.4f
    val curbWidth = 1.1f
    val barrierOffset = 13.8f

    val shortcutHalfWidth = 5.8f
    val shortcutBarrierOffset = 7.6f

    val connectorHalfWidth = 6.8f
    val connectorBarrierOffset = 8.8f

    val expresswayHalfWidth = 6.8f
    val expresswayBarrierOffset = 8.8f

    private val controlPoints = listOf(
        Vec3(0f, 0.0f, 0f),          // 0: Main City Start/Finish (exact straight x=0!)
        Vec3(0f, 0.0f, -55f),        // 1: Main City Central Boulevard (exact straight x=0!)
        Vec3(0f, 0.2f, -115f),       // 2: Main City North Plaza (exact straight x=0!)
        Vec3(-65f, 1.2f, -185f),     // 3: Main City NW Ring Exit
        Vec3(-215f, 3.8f, -238f),    // 4: Forest Area East Entry
        Vec3(-355f, 7.5f, -278f),    // 5: Forest Area Winding Pines & Pond
        Vec3(-385f, 15.0f, -368f),   // 6: Snowy Mountains West Ascent
        Vec3(-245f, 29.0f, -438f),   // 7: Snowy Mountains Hairpin Ridge
        Vec3(-85f, 36.5f, -455f),    // 8: Snowy Mountains Summit & Waterfall Cliff
        Vec3(65f, 26.5f, -430f),     // 9: Snowy Mountains East Descent
        Vec3(175f, 14.5f, -395f),    // 10: Mountain Tunnel West Portal
        Vec3(270f, 9.0f, -370f),     // 11: Mountain Tunnel East Exit -> Desert
        Vec3(375f, 5.2f, -410f),     // 12: Desert Area Sand Dunes
        Vec3(495f, 4.0f, -415f),     // 13: Desert Area Canyon Mesa
        Vec3(615f, 3.2f, -355f),     // 14: Military Base North Gate
        Vec3(655f, 3.0f, -230f),     // 15: Military Base Hangars & Fighter Jets
        Vec3(555f, 6.2f, -140f),     // 16: Lake View Bridge East Approach
        Vec3(435f, 8.8f, -135f),     // 17: Lake View Mid-Lake Island Span
        Vec3(345f, 4.8f, -110f),     // 18: Lake View West Bank
        Vec3(475f, 11.5f, -35f),     // 19: Hill Area Switchback Climb
        Vec3(635f, 19.5f, -20f),     // 20: Hill Area Radio Tower Summit
        Vec3(665f, 11.5f, 95f),      // 21: Hill Area South Descent
        Vec3(635f, 2.2f, 215f),      // 22: Airport Runway North Threshold
        Vec3(565f, 2.0f, 315f),      // 23: Airport Terminal & Airliners
        Vec3(445f, 2.2f, 330f),      // 24: Racing Track Stadium North Straight
        Vec3(325f, 2.2f, 325f),      // 25: Racing Track Grandstand Turn
        Vec3(175f, 2.2f, 305f),      // 26: Port City East Container Terminal
        Vec3(-15f, 2.2f, 300f),      // 27: Port City Harbor Cranes & Cargo Ship
        Vec3(-175f, 3.8f, 320f),     // 28: South Suspension Bridge East Approach
        Vec3(-345f, 10.8f, 370f),    // 29: South Suspension Bridge Mid-Span
        Vec3(-515f, 8.5f, 385f),     // 30: Lighthouse Point Cliff Loop
        Vec3(-560f, 6.8f, 305f),     // 31: Lighthouse Point Beacon Overlook
        Vec3(-455f, 9.8f, 235f),     // 32: West Bay Suspension Bridge
        Vec3(-355f, 3.2f, 175f),     // 33: Beach City Pier & Ferris Wheel
        Vec3(-315f, 2.2f, 55f),      // 34: Beach City Boardwalk North
        Vec3(-245f, 2.2f, -40f),     // 35: Coastal Highway West Junction
        Vec3(-135f, 2.0f, 95f),      // 36: Coastal Highway Ring South
        Vec3(0f, 1.0f, 118f),        // 37: Main City South Entry (exact x=0!)
        Vec3(0f, 0.4f, 62f),         // 38: Final Approach to Start/Finish (exact x=0!)
    )

    val samples: List<TrackSample>
    val shortcutSamples: List<TrackSample>
    val connectorSamples: List<TrackSample>
    val expresswaySamples: List<TrackSample>

    val shortcutEntryMainIdx: Int = 26
    val shortcutExitMainIdx: Int = 288
    val connectorEntryMainIdx: Int = 392
    val connectorExitMainIdx: Int = 540
    val expresswayEntryMainIdx: Int = 54
    val expresswayExitMainIdx: Int = 208

    val shortcutEntryDist: Float
    val shortcutExitDist: Float
    val shortcutTotalLength: Float
    val connectorTotalLength: Float
    val expresswayTotalLength: Float

    val totalLength: Float
    val minX: Float
    val maxX: Float
    val minZ: Float
    val maxZ: Float
    val miniMapPoints: List<Pair<Float, Float>>
    val miniMapSegments: List<MiniMapSegment>
    val shortcutMiniMapPoints: List<Pair<Float, Float>>
    val connectorMiniMapPoints: List<Pair<Float, Float>>
    val expresswayMiniMapPoints: List<Pair<Float, Float>>
    val regionAnchors: List<IslandRegionAnchor>
    val worldPois: List<WorldPoi>
    val jumpRamps: List<JumpRamp>
    val bombSpawns: List<BombSpawn>
    val waterfalls: List<WaterfallSpec>

    init {
        val rawPoints = mutableListOf<Vec3>()
        val n = controlPoints.size
        for (i in 0 until n) {
            val p0 = controlPoints[(i - 1 + n) % n]
            val p1 = controlPoints[i]
            val p2 = controlPoints[(i + 1) % n]
            val p3 = controlPoints[(i + 2) % n]
            for (s in 0 until samplesPerSegment) {
                val u = s.toFloat() / samplesPerSegment.toFloat()
                rawPoints.add(catmullRom(p0, p1, p2, p3, u))
            }
        }

        val count = rawPoints.size
        val distances = FloatArray(count)
        var accumDist = 0f
        for (i in 1 until count) {
            accumDist += (rawPoints[i] - rawPoints[i - 1]).length()
            distances[i] = accumDist
        }
        val closingDist = (rawPoints[0] - rawPoints[count - 1]).length()
        totalLength = accumDist + closingDist

        val built = ArrayList<TrackSample>(count)
        var xMin = Float.MAX_VALUE
        var xMax = -Float.MAX_VALUE
        var zMin = Float.MAX_VALUE
        var zMax = -Float.MAX_VALUE

        for (i in 0 until count) {
            val prev = rawPoints[(i - 1 + count) % count]
            val curr = rawPoints[i]
            val next = rawPoints[(i + 1) % count]

            if (curr.x < xMin) xMin = curr.x
            if (curr.x > xMax) xMax = curr.x
            if (curr.z < zMin) zMin = curr.z
            if (curr.z > zMax) zMax = curr.z

            val fwd = (next - prev).normalized()
            val worldUp = Vec3(0f, 1f, 0f)
            val right = fwd.cross(worldUp).normalized()
            val up = right.cross(fwd).normalized()

            val seg1 = (curr - prev).normalized()
            val seg2 = (next - curr).normalized()
            val turnCross = seg1.x * seg2.z - seg1.z * seg2.x
            val curvature = turnCross * 12f

            val zone = zoneForSampleIndex(i)
            val hw = smoothHalfWidthForIndex(i)

            built.add(
                TrackSample(
                    index = i,
                    position = curr,
                    forward = fwd,
                    right = right,
                    up = up,
                    distance = distances[i],
                    curvature = curvature,
                    t = distances[i] / totalLength,
                    zone = zone,
                    halfWidth = hw,
                )
            )
        }

        samples = built
        minX = xMin - 72f
        maxX = xMax + 72f
        minZ = zMin - 72f
        maxZ = zMax + 72f

        // 1) Central Park -> Lake View Express Highway (leaves Main City right side idx 26 -> Lake View West Bank idx 288)
        val sEntry = samples[shortcutEntryMainIdx]
        val sExit = samples[shortcutExitMainIdx]
        shortcutEntryDist = sEntry.distance
        shortcutExitDist = sExit.distance

        val scControls = listOf(
            sEntry.position - sEntry.forward * 14f + sEntry.right * 2.5f,
            sEntry.position + sEntry.right * 4.2f,
            Vec3(115f, 2.8f, -118f),
            Vec3(235f, 4.2f, -114f),
            sExit.position - sExit.right * 4.0f,
            sExit.position + sExit.forward * 16f,
        )
        val scBuilt = buildBranchSamples(scControls, segSteps = 16, halfWidth = shortcutHalfWidth)
        shortcutTotalLength = scBuilt.lastOrNull()?.distance?.coerceAtLeast(1f) ?: 1f
        shortcutSamples = scBuilt.map { it.copy(t = it.distance / shortcutTotalLength) }

        // 2) Sweeping Grand East-West Elevated Highway (Racing Track idx 392 -> Beach City idx 540 across South Main City)
        val cEntry = samples[connectorEntryMainIdx]
        val cExit = samples[connectorExitMainIdx]
        val connControls = listOf(
            cEntry.position - cEntry.forward * 14f + cEntry.right * 2.5f,
            cEntry.position + cEntry.right * 4.5f,
            Vec3(245f, 7.6f, 195f),
            Vec3(0f, 8.4f, 190f),
            Vec3(-220f, 6.8f, 185f),
            cExit.position + cExit.right * 4.5f,
            cExit.position + cExit.forward * 16f,
        )
        val connBuilt = buildBranchSamples(connControls, segSteps = 16, halfWidth = connectorHalfWidth)
        connectorTotalLength = connBuilt.lastOrNull()?.distance?.coerceAtLeast(1f) ?: 1f
        connectorSamples = connBuilt.map { it.copy(t = it.distance / connectorTotalLength) }

        // 3) Northern Forest -> Desert Express Skyway (Forest Entry idx 54 -> Desert Canyon idx 208)
        val eEntry = samples[expresswayEntryMainIdx]
        val eExit = samples[expresswayExitMainIdx]
        val expControls = listOf(
            eEntry.position - eEntry.forward * 14f + eEntry.right * 2.5f,
            eEntry.position + eEntry.right * 4.5f,
            Vec3(-145f, 3.2f, -236f),
            Vec3(-75f, 5.4f, -282f),
            Vec3(95f, 7.6f, -305f),
            Vec3(265f, 6.8f, -315f),
            Vec3(415f, 5.0f, -355f),
            eExit.position + eExit.right * 4.5f,
            eExit.position + eExit.forward * 16f,
        )
        val expBuilt = buildBranchSamples(expControls, segSteps = 16, halfWidth = expresswayHalfWidth)
        expresswayTotalLength = expBuilt.lastOrNull()?.distance?.coerceAtLeast(1f) ?: 1f
        expresswaySamples = expBuilt.map { it.copy(t = it.distance / expresswayTotalLength) }

        val mapPts = mutableListOf<Pair<Float, Float>>()
        for (i in samples.indices step 3) {
            mapPts.add(normalizeToMap(samples[i].position.x, samples[i].position.z))
        }
        miniMapPoints = mapPts

        // Zone-colored road segments for Legend-accurate World Map & Mini-Map rendering
        val segList = mutableListOf<MiniMapSegment>()
        var curZone = samples[0].zone
        var curPts = mutableListOf(normalizeToMap(samples[0].position.x, samples[0].position.z))
        for (i in 1 until samples.size step 2) {
            val s = samples[i]
            val pt = normalizeToMap(s.position.x, s.position.z)
            curPts.add(pt)
            if (s.zone != curZone) {
                segList.add(MiniMapSegment(curPts, curZone))
                curZone = s.zone
                curPts = mutableListOf(pt)
            }
        }
        curPts.add(normalizeToMap(samples[0].position.x, samples[0].position.z))
        segList.add(MiniMapSegment(curPts, curZone))
        miniMapSegments = segList

        val scMapPts = mutableListOf<Pair<Float, Float>>()
        for (i in shortcutSamples.indices step 3) {
            scMapPts.add(normalizeToMap(shortcutSamples[i].position.x, shortcutSamples[i].position.z))
        }
        shortcutMiniMapPoints = scMapPts

        val connMapPts = mutableListOf<Pair<Float, Float>>()
        for (i in connectorSamples.indices step 3) {
            connMapPts.add(normalizeToMap(connectorSamples[i].position.x, connectorSamples[i].position.z))
        }
        connectorMiniMapPoints = connMapPts

        val expMapPts = mutableListOf<Pair<Float, Float>>()
        for (i in expresswaySamples.indices step 3) {
            expMapPts.add(normalizeToMap(expresswaySamples[i].position.x, expresswaySamples[i].position.z))
        }
        expresswayMiniMapPoints = expMapPts

        // Region Anchors & Points of Interest matching every zone on the Island Map
        val anchorIndices = listOf(
            WorldZone.CITY to 10,
            WorldZone.FOREST_AREA to 74,
            WorldZone.MOUNTAIN to 128,
            WorldZone.TUNNEL to 168,
            WorldZone.DESERT_AREA to 204,
            WorldZone.MILITARY_BASE to 240,
            WorldZone.VALLEY_BRIDGE to 272,
            WorldZone.HILL_AREA to 322,
            WorldZone.AIRPORT to 368,
            WorldZone.RACING_TRACK to 400,
            WorldZone.PORT_CITY to 434,
            WorldZone.COASTAL_BRIDGE to 464,
            WorldZone.LIGHTHOUSE_POINT to 496,
            WorldZone.BEACH_CITY to 544,
            WorldZone.HIGHWAY to 576,
        )
        regionAnchors = anchorIndices.map { (zone, idx) ->
            val s = samples[idx % samples.size]
            val (nx, nz) = normalizeToMap(s.position.x, s.position.z)
            IslandRegionAnchor(zone = zone, sampleIndex = idx, normX = nx, normZ = nz)
        }

        val poiSpecs = listOf(
            Triple("race_city", "Main City Sprint", PoiType.RACE_POINT) to (WorldZone.CITY to 16),
            Triple("race_forest", "Forest Trail Race", PoiType.RACE_POINT) to (WorldZone.FOREST_AREA to 76),
            Triple("race_snow", "Snowy Summit", PoiType.RACE_POINT) to (WorldZone.MOUNTAIN to 128),
            Triple("race_desert", "Desert Canyon Run", PoiType.RACE_POINT) to (WorldZone.DESERT_AREA to 204),
            Triple("race_military", "Airbase Dash", PoiType.RACE_POINT) to (WorldZone.MILITARY_BASE to 240),
            Triple("race_lake", "Lake View Crossing", PoiType.RACE_POINT) to (WorldZone.VALLEY_BRIDGE to 272),
            Triple("race_hill", "Hill Switchbacks", PoiType.RACE_POINT) to (WorldZone.HILL_AREA to 320),
            Triple("race_track", "Grand Oval Track", PoiType.RACE_POINT) to (WorldZone.RACING_TRACK to 400),
            Triple("race_port", "Port Docks Sprint", PoiType.RACE_POINT) to (WorldZone.PORT_CITY to 434),
            Triple("race_lighthouse", "Lighthouse Cliff", PoiType.RACE_POINT) to (WorldZone.LIGHTHOUSE_POINT to 496),
            Triple("race_beach", "Beach Boardwalk", PoiType.RACE_POINT) to (WorldZone.BEACH_CITY to 544),
            Triple("poi_garage", "Apex Garage", PoiType.GARAGE) to (WorldZone.CITY to 610),
            Triple("poi_fuel", "Highway Fuel Station", PoiType.FUEL_STATION) to (WorldZone.CITY to 36),
            Triple("poi_workshop", "Port Workshop", PoiType.WORKSHOP) to (WorldZone.PORT_CITY to 424),
            Triple("poi_hotel", "Beachfront Hotel", PoiType.HOTEL) to (WorldZone.BEACH_CITY to 536),
            Triple("poi_shop", "Downtown Mall Shop", PoiType.SHOP) to (WorldZone.CITY to 24),
            Triple("poi_hospital", "Central Hospital", PoiType.HOSPITAL) to (WorldZone.CITY to 602),
            Triple("poi_park", "Emerald City Park", PoiType.PARK) to (WorldZone.FOREST_AREA to 62),
            Triple("race_expressway", "Northern Expressway", PoiType.RACE_POINT) to (WorldZone.FOREST_AREA to 54),
        )
        worldPois = poiSpecs.map { (meta, loc) ->
            val s = samples[loc.second % samples.size]
            val (nx, nz) = normalizeToMap(s.position.x, s.position.z)
            WorldPoi(
                id = meta.first,
                title = meta.second,
                type = meta.third,
                zone = loc.first,
                normX = nx,
                normZ = nz,
                sampleIndex = loc.second,
            )
        }

        // 3D Jump Ramps (ramp[0] in left racing lane -3.4f, width 5.2f so center line stays flat for bomb test!)
        val rampMain1 = samples[16]
        val rampMain1Pos = rampMain1.position - rampMain1.right * 3.4f
        val rampShortcut = shortcutSamples[shortcutSamples.size / 2]
        val rampDesert = samples[202]
        val rampDesertPos = rampDesert.position - rampDesert.right * 3.2f
        val rampAirport = samples[368]
        val rampAirportPos = rampAirport.position - rampAirport.right * 3.5f
        val rampBridge = samples[464]
        val rampBridgePos = rampBridge.position + rampBridge.right * 3.0f
        val rampHighway = samples[576]
        val rampHighwayPos = rampHighway.position - rampHighway.right * 4.4f
        val rampExpressway = expresswaySamples[expresswaySamples.size / 2]

        jumpRamps = listOf(
            makeRamp(rampMain1Pos, rampMain1, width = 5.2f, length = 11.5f, height = 2.45f, launchBoost = 1.40f),
            makeRamp(rampShortcut.position, rampShortcut, width = 6.0f, length = 12.0f, height = 2.80f, launchBoost = 1.46f),
            makeRamp(rampDesertPos, rampDesert, width = 5.8f, length = 12.0f, height = 2.65f, launchBoost = 1.44f),
            makeRamp(rampAirportPos, rampAirport, width = 6.4f, length = 13.0f, height = 2.95f, launchBoost = 1.50f),
            makeRamp(rampBridgePos, rampBridge, width = 5.6f, length = 11.5f, height = 2.50f, launchBoost = 1.42f),
            makeRamp(rampHighwayPos, rampHighway, width = 6.0f, length = 12.5f, height = 2.75f, launchBoost = 1.45f),
            makeRamp(rampExpressway.position, rampExpressway, width = 6.0f, length = 12.0f, height = 2.75f, launchBoost = 1.46f),
        )

        // All hazard bombs removed per user request for clean open-world street racing
        bombSpawns = emptyList()

        // Animated 3D Waterfalls (Snowy Mountains Cliff -> Forest Basin, plus Lake View Highland Cascade)
        val wfSample1 = samples[126]
        val wfTop1 = wfSample1.position + wfSample1.right * 26f + Vec3(0f, 34f, 0f)
        val wfBot1 = Vec3(wfTop1.x + wfSample1.right.x * 10f, -2.5f, wfTop1.z + wfSample1.right.z * 10f)
        val wfSample2 = samples[92]
        val wfTop2 = wfSample2.position - wfSample2.right * 28f + Vec3(0f, 28f, 0f)
        val wfBot2 = Vec3(wfTop2.x - wfSample2.right.x * 8f, -2.5f, wfTop2.z - wfSample2.right.z * 8f)
        val wfSample3 = samples[296]
        val wfTop3 = wfSample3.position + wfSample3.right * 24f + Vec3(0f, 22f, 0f)
        val wfBot3 = Vec3(wfTop3.x + wfSample3.right.x * 8f, -2.5f, wfTop3.z + wfSample3.right.z * 8f)
        waterfalls = listOf(
            WaterfallSpec(wfTop1, wfBot1, wfSample1.forward, width = 16f),
            WaterfallSpec(wfTop2, wfBot2, wfSample2.forward, width = 12f),
            WaterfallSpec(wfTop3, wfBot3, wfSample3.forward, width = 12f),
        )
    }

    private fun makeRamp(
        pos: Vec3,
        sample: TrackSample,
        width: Float,
        length: Float,
        height: Float,
        launchBoost: Float,
    ) = JumpRamp(
        x = pos.x,
        y = pos.y,
        z = pos.z,
        fwdX = sample.forward.x,
        fwdZ = sample.forward.z,
        rightX = sample.right.x,
        rightZ = sample.right.z,
        width = width,
        length = length,
        height = height,
        launchBoost = launchBoost,
    )

    private fun buildBranchSamples(
        controls: List<Vec3>,
        segSteps: Int,
        halfWidth: Float,
    ): List<TrackSample> {
        val raw = mutableListOf<Vec3>()
        for (seg in 1..(controls.size - 3)) {
            val p0 = controls[seg - 1]
            val p1 = controls[seg]
            val p2 = controls[seg + 1]
            val p3 = controls[seg + 2]
            for (k in 0 until segSteps) {
                val u = k.toFloat() / segSteps.toFloat()
                raw.add(catmullRom(p0, p1, p2, p3, u))
            }
        }
        raw.add(controls[controls.size - 2])

        val cnt = raw.size
        val built = ArrayList<TrackSample>(cnt)
        var dist = 0f
        for (i in 0 until cnt) {
            if (i > 0) dist += (raw[i] - raw[i - 1]).length()
            val prev = raw[(i - 1).coerceAtLeast(0)]
            val curr = raw[i]
            val next = raw[(i + 1).coerceAtMost(cnt - 1)]
            val fwd = (next - prev).normalized()
            val right = fwd.cross(Vec3(0f, 1f, 0f)).normalized()
            val up = right.cross(fwd).normalized()
            built.add(
                TrackSample(
                    index = i,
                    position = curr,
                    forward = fwd,
                    right = right,
                    up = up,
                    distance = dist,
                    curvature = 0f,
                    t = 0f,
                    zone = WorldZone.HIGHWAY,
                    halfWidth = halfWidth,
                )
            )
        }
        return built
    }

    private fun zoneForSampleIndex(idx: Int): WorldZone = when (idx) {
        in 0..49 -> WorldZone.CITY
        in 50..95 -> WorldZone.FOREST_AREA
        in 96..158 -> WorldZone.MOUNTAIN
        in 159..179 -> WorldZone.TUNNEL
        in 180..223 -> WorldZone.DESERT_AREA
        in 224..255 -> WorldZone.MILITARY_BASE
        in 256..289 -> WorldZone.VALLEY_BRIDGE
        in 290..351 -> WorldZone.HILL_AREA
        in 352..383 -> WorldZone.AIRPORT
        in 384..417 -> WorldZone.RACING_TRACK
        in 418..449 -> WorldZone.PORT_CITY
        in 450..481 -> WorldZone.COASTAL_BRIDGE
        in 482..511 -> WorldZone.LIGHTHOUSE_POINT
        in 512..529 -> WorldZone.COASTAL_BRIDGE
        in 530..561 -> WorldZone.BEACH_CITY
        in 562..593 -> WorldZone.HIGHWAY
        else -> WorldZone.CITY
    }

    private fun baseHalfWidthForZone(zone: WorldZone): Float = when (zone) {
        WorldZone.CITY -> 8.4f
        WorldZone.FOREST_AREA -> 8.6f
        WorldZone.MOUNTAIN -> 8.8f
        WorldZone.TUNNEL -> 8.8f
        WorldZone.DESERT_AREA -> 9.2f
        WorldZone.MILITARY_BASE -> 10.6f
        WorldZone.VALLEY_BRIDGE -> 9.6f
        WorldZone.HILL_AREA -> 8.8f
        WorldZone.AIRPORT -> 11.4f
        WorldZone.RACING_TRACK -> 11.2f
        WorldZone.PORT_CITY -> 9.4f
        WorldZone.COASTAL_BRIDGE -> 9.8f
        WorldZone.LIGHTHOUSE_POINT -> 8.4f
        WorldZone.BEACH_CITY -> 9.2f
        WorldZone.HIGHWAY -> 11.6f
    }

    private fun smoothHalfWidthForIndex(idx: Int): Float {
        val n = samplesPerTotalSegments()
        var sum = 0f
        for (off in -3..3) {
            val k = (idx + off + n) % n
            sum += baseHalfWidthForZone(zoneForSampleIndex(k))
        }
        return sum / 7f
    }

    private fun samplesPerTotalSegments(): Int = controlPoints.size * 16

    fun barrierOffsetAt(sample: TrackSample): Float = sample.halfWidth + 2.2f

    fun isMainBarrierOpenAt(sampleIdx: Int, side: Float): Boolean {
        if (side > 0f && sampleIdx in (shortcutEntryMainIdx - 3)..(shortcutEntryMainIdx + 4)) return true
        if (side < 0f && sampleIdx in (shortcutExitMainIdx - 4)..(shortcutExitMainIdx + 3)) return true
        if (side > 0f && sampleIdx in (connectorEntryMainIdx - 3)..(connectorEntryMainIdx + 3)) return true
        if (side > 0f && sampleIdx in (connectorExitMainIdx - 3)..(connectorExitMainIdx + 3)) return true
        if (side > 0f && sampleIdx in (expresswayEntryMainIdx - 2)..(expresswayEntryMainIdx + 5)) return true
        if (side > 0f && sampleIdx in (expresswayExitMainIdx - 4)..(expresswayExitMainIdx + 3)) return true
        return false
    }

    fun startDistanceForMode(mode: RaceMode): Float = when (mode) {
        RaceMode.CITY_RACE, RaceMode.RACE_3_LAPS, RaceMode.TIME_TRIAL, RaceMode.FREE_DRIVE -> totalLength - 8f
        RaceMode.BRIDGE_RACE -> samples[444].distance
        RaceMode.HIGHWAY_RACE -> samples[556].distance
        RaceMode.MOUNTAIN_RACE -> samples[92].distance
    }

    fun checkpointsForMode(mode: RaceMode): List<CheckpointGate> {
        if (!mode.isSectorMission) return emptyList()
        val indices = when (mode) {
            RaceMode.CITY_RACE -> listOf(16, 32, 48, 64, 80, 96)
            RaceMode.BRIDGE_RACE -> listOf(456, 472, 492, 512, 528, 544)
            RaceMode.HIGHWAY_RACE -> listOf(566, 582, 598, 612, 16, 36)
            RaceMode.MOUNTAIN_RACE -> listOf(104, 120, 136, 152, 168, 184)
            else -> emptyList()
        }
        return indices.mapIndexed { order, sIdx ->
            val s = samples[sIdx % samples.size]
            CheckpointGate(
                index = order,
                x = s.position.x,
                y = s.position.y,
                z = s.position.z,
                fwdX = s.forward.x,
                fwdZ = s.forward.z,
                rightX = s.right.x,
                rightZ = s.right.z,
                halfWidth = s.halfWidth + 1.5f,
                distance = s.distance,
                isFinish = order == indices.lastIndex,
            )
        }
    }

    fun sampleIndexForZone(zone: WorldZone): Int =
        regionAnchors.firstOrNull { it.zone == zone }?.sampleIndex ?: 0

    fun normalizeToMap(worldX: Float, worldZ: Float): Pair<Float, Float> {
        val spanX = (maxX - minX).coerceAtLeast(1f)
        val spanZ = (maxZ - minZ).coerceAtLeast(1f)
        val maxSpan = maxOf(spanX, spanZ)
        val padX = (maxSpan - spanX) * 0.5f
        val padZ = (maxSpan - spanZ) * 0.5f
        val nx = ((worldX - minX + padX) / maxSpan).coerceIn(0f, 1f)
        val nz = ((worldZ - minZ + padZ) / maxSpan).coerceIn(0f, 1f)
        return nx to nz
    }

    fun sampleAtDistance(distance: Float): TrackSample {
        var d = distance % totalLength
        if (d < 0f) d += totalLength
        var lo = 0
        var hi = samples.lastIndex
        while (lo < hi) {
            val mid = (lo + hi + 1) ushr 1
            if (samples[mid].distance <= d) lo = mid else hi = mid - 1
        }
        return samples[lo]
    }

    fun interpolateAtDistance(distance: Float): TrackSample {
        var d = distance % totalLength
        if (d < 0f) d += totalLength
        val s0 = sampleAtDistance(d)
        val nextIdx = (s0.index + 1) % samples.size
        val s1 = samples[nextIdx]
        val d1 = if (nextIdx == 0) totalLength else s1.distance
        val segLen = (d1 - s0.distance).coerceAtLeast(0.001f)
        val alpha = ((d - s0.distance) / segLen).coerceIn(0f, 1f)

        val pos = s0.position + (s1.position - s0.position) * alpha
        val fwd = (s0.forward + (s1.forward - s0.forward) * alpha).normalized()
        val right = fwd.cross(Vec3(0f, 1f, 0f)).normalized()
        val up = right.cross(fwd).normalized()
        return TrackSample(
            index = s0.index,
            position = pos,
            forward = fwd,
            right = right,
            up = up,
            distance = d,
            curvature = s0.curvature + (s1.curvature - s0.curvature) * alpha,
            t = d / totalLength,
            zone = if (alpha < 0.5f) s0.zone else s1.zone,
            halfWidth = s0.halfWidth + (s1.halfWidth - s0.halfWidth) * alpha,
        )
    }

    fun projectPoint(x: Float, z: Float, hintIndex: Int? = null): TrackProjection {
        val count = samples.size
        var bestIdx = 0
        var bestDistSq = Float.MAX_VALUE

        if (hintIndex != null && hintIndex in 0 until count) {
            val window = 32
            for (offset in -window..window) {
                val idx = (hintIndex + offset + count) % count
                val s = samples[idx]
                val dx = x - s.position.x
                val dz = z - s.position.z
                val dSq = dx * dx + dz * dz
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestIdx = idx
                }
            }
        }

        if (hintIndex == null || bestDistSq > 1100f) {
            bestDistSq = Float.MAX_VALUE
            for (i in 0 until count) {
                val s = samples[i]
                val dx = x - s.position.x
                val dz = z - s.position.z
                val dSq = dx * dx + dz * dz
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestIdx = i
                }
            }
        }

        val sample = samples[bestIdx]
        val dx = x - sample.position.x
        val dz = z - sample.position.z
        val lateral = dx * sample.right.x + dz * sample.right.z
        return TrackProjection(
            sample = sample,
            lateralOffset = lateral,
            distanceSquared = bestDistSq,
        )
    }

    fun projectBranch(x: Float, z: Float, branch: List<TrackSample>): TrackProjection {
        var bestIdx = 0
        var bestDistSq = Float.MAX_VALUE
        for (i in branch.indices) {
            val s = branch[i]
            val dx = x - s.position.x
            val dz = z - s.position.z
            val dSq = dx * dx + dz * dz
            if (dSq < bestDistSq) {
                bestDistSq = dSq
                bestIdx = i
            }
        }
        val sample = branch[bestIdx]
        val dx = x - sample.position.x
        val dz = z - sample.position.z
        val lateral = dx * sample.right.x + dz * sample.right.z
        return TrackProjection(
            sample = sample,
            lateralOffset = lateral,
            distanceSquared = bestDistSq,
        )
    }

    fun projectShortcut(x: Float, z: Float): TrackProjection = projectBranch(x, z, shortcutSamples)

    fun projectConnector(x: Float, z: Float): TrackProjection = projectBranch(x, z, connectorSamples)

    fun projectExpressway(x: Float, z: Float): TrackProjection = projectBranch(x, z, expresswaySamples)

    fun interpolateAlongProjection(
        x: Float,
        z: Float,
        proj: TrackProjection,
        list: List<TrackSample>,
        closed: Boolean,
    ): TrackSample {
        val idx = proj.sample.index
        val s = proj.sample
        val dx = x - s.position.x
        val dz = z - s.position.z
        val along = dx * s.forward.x + dz * s.forward.z
        val (a, b, frac) = if (along >= 0f) {
            if (!closed && idx >= list.lastIndex) return s
            val nextIdx = if (closed) (idx + 1) % list.size else idx + 1
            val sNext = list[nextIdx]
            val segLen = (sNext.position - s.position).length().coerceAtLeast(0.01f)
            Triple(s, sNext, (along / segLen).coerceIn(0f, 1f))
        } else {
            if (!closed && idx <= 0) return s
            val prevIdx = if (closed) (idx - 1 + list.size) % list.size else idx - 1
            val sPrev = list[prevIdx]
            val segLen = (s.position - sPrev.position).length().coerceAtLeast(0.01f)
            Triple(sPrev, s, (1f + along / segLen).coerceIn(0f, 1f))
        }
        val pos = a.position + (b.position - a.position) * frac
        val fwd = (a.forward + (b.forward - a.forward) * frac).normalized()
        val right = fwd.cross(Vec3(0f, 1f, 0f)).normalized()
        val up = right.cross(fwd).normalized()
        return TrackSample(
            index = s.index,
            position = pos,
            forward = fwd,
            right = right,
            up = up,
            distance = s.distance,
            curvature = a.curvature + (b.curvature - a.curvature) * frac,
            t = s.t,
            zone = s.zone,
            halfWidth = a.halfWidth + (b.halfWidth - a.halfWidth) * frac,
        )
    }

    fun isHighCurvature(sample: TrackSample): Boolean = abs(sample.curvature) > 0.24f

    private fun catmullRom(p0: Vec3, p1: Vec3, p2: Vec3, p3: Vec3, t: Float): Vec3 {
        val t2 = t * t
        val t3 = t2 * t
        val x = 0.5f * ((2f * p1.x) + (-p0.x + p2.x) * t +
            (2f * p0.x - 5f * p1.x + 4f * p2.x - p3.x) * t2 +
            (-p0.x + 3f * p1.x - 3f * p2.x + p3.x) * t3)
        val y = 0.5f * ((2f * p1.y) + (-p0.y + p2.y) * t +
            (2f * p0.y - 5f * p1.y + 4f * p2.y - p3.y) * t2 +
            (-p0.y + 3f * p1.y - 3f * p2.y + p3.y) * t3)
        val z = 0.5f * ((2f * p1.z) + (-p0.z + p2.z) * t +
            (2f * p0.z - 5f * p1.z + 4f * p2.z - p3.z) * t2 +
            (-p0.z + 3f * p1.z - 3f * p2.z + p3.z) * t3)
        return Vec3(x, y, z)
    }
}
