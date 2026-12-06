package com.example.game

import com.example.model.RaceMode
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

/**
 * Connected Open-World 3D Racing Network (~2,750m closed grand loop + 2 paved cross-world connectors):
 * - Zone 1: Downtown City Boulevard (skyscrapers, houses, shops, traffic lights, gas station)
 * - Zone 2: Bay Suspension Bridge (giant A-pylons & stay cables over deep harbor water)
 * - Zone 3: Coastal Highway 120 (wide 4-lane highway with double yellow lines, dedicated racing lane & gantry signs)
 * - Zone 4: Alpine Rock & Concrete Tunnel (illuminated arched tunnel through mountain cliff)
 * - Zone 5: Alpine Mountain Pass (winding climbs, pine forests, snow peaks, animated waterfalls)
 * - Zone 6: Canyon Arch Bridge (towering valley bridge back into Downtown City)
 */
class TrackSpline(samplesPerSegment: Int = 16) {
    // Base city width kept for CarPhysicsTest corridor compatibility; wider sections expand smoothly per zone
    val roadHalfWidth = 8.4f
    val curbWidth = 1.1f
    val barrierOffset = 13.8f

    val shortcutHalfWidth = 5.6f
    val shortcutBarrierOffset = 7.4f

    val connectorHalfWidth = 6.2f
    val connectorBarrierOffset = 8.0f

    private val controlPoints = listOf(
        Vec3(0f, 0.0f, 0f),          // 0: Start/Finish straight (City)
        Vec3(0f, 0.0f, -70f),        // 1: Mid straight (straight x=0 for samples 0..31!)
        Vec3(0f, 0.1f, -140f),       // 2: Downtown Plaza
        Vec3(0f, 0.4f, -208f),       // 3: North Downtown Junction
        Vec3(62f, 2.2f, -268f),      // 4: Bayfront Approach
        Vec3(162f, 6.4f, -286f),     // 5: Coastal Suspension Bridge West Pylon
        Vec3(275f, 10.8f, -278f),    // 6: Coastal Suspension Bridge Mid-Span Peak
        Vec3(392f, 11.4f, -252f),    // 7: Coastal Suspension Bridge East Pylon
        Vec3(498f, 6.0f, -205f),     // 8: Coastal Highway Entry Gantry
        Vec3(588f, 2.4f, -125f),     // 9: Wide 4-Lane Highway North
        Vec3(630f, 2.0f, -5f),       // 10: Wide 4-Lane Highway Mid-Straight
        Vec3(625f, 2.4f, 125f),      // 11: Wide 4-Lane Highway South
        Vec3(568f, 4.8f, 240f),      // 12: Foothills Turn toward Tunnel
        Vec3(475f, 8.4f, 315f),      // 13: Mountain Tunnel West Portal
        Vec3(368f, 11.6f, 340f),     // 14: Mountain Tunnel Exit into Alpine Valley
        Vec3(262f, 16.5f, 348f),     // 15: Mountain Switchback Base (Shortcut Merge)
        Vec3(165f, 23.0f, 398f),     // 16: Alpine Pine Ridge Climb
        Vec3(48f, 31.0f, 415f),      // 17: Waterfall Cliff Overlook
        Vec3(-75f, 33.5f, 380f),     // 18: High Mountain Summit Crest
        Vec3(-165f, 26.5f, 295f),    // 19: Winding Alpine Descent
        Vec3(-158f, 20.5f, 195f),    // 20: Canyon Arch Bridge North Tower
        Vec3(-105f, 13.5f, 150f),    // 21: Canyon Arch Bridge South Span
        Vec3(0f, 3.2f, 128f),        // 22: West Suburb Return Entry
        Vec3(0f, 0.4f, 64f),         // 23: Final Approach to Start/Finish (x=0 aligned!)
    )

    val samples: List<TrackSample>
    val shortcutSamples: List<TrackSample>
    val connectorSamples: List<TrackSample>

    val shortcutEntryMainIdx: Int = 26
    val shortcutExitMainIdx: Int = 248
    val connectorEntryMainIdx: Int = 46
    val connectorExitMainIdx: Int = 166

    val shortcutEntryDist: Float
    val shortcutExitDist: Float
    val shortcutTotalLength: Float
    val connectorTotalLength: Float

    val totalLength: Float
    val minX: Float
    val maxX: Float
    val minZ: Float
    val maxZ: Float
    val miniMapPoints: List<Pair<Float, Float>>
    val shortcutMiniMapPoints: List<Pair<Float, Float>>
    val connectorMiniMapPoints: List<Pair<Float, Float>>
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
        minX = xMin - 48f
        maxX = xMax + 48f
        minZ = zMin - 48f
        maxZ = zMax + 48f

        // 1) Express Cross-World Shortcut: leaves Downtown right side (idx 26) -> Mountain Foothills left side (idx 248)
        val sEntry = samples[shortcutEntryMainIdx]
        val sExit = samples[shortcutExitMainIdx]
        shortcutEntryDist = sEntry.distance
        shortcutExitDist = sExit.distance

        val scControls = listOf(
            sEntry.position - sEntry.forward * 14f + sEntry.right * 2.5f,
            sEntry.position + sEntry.right * 4.2f,
            Vec3(120f, 3.6f, -72f),
            Vec3(235f, 8.2f, 85f),
            Vec3(252f, 14.2f, 245f),
            sExit.position - sExit.right * 4.0f,
            sExit.position + sExit.forward * 16f,
        )
        val scBuilt = buildBranchSamples(scControls, segSteps = 16, halfWidth = shortcutHalfWidth)
        shortcutTotalLength = scBuilt.lastOrNull()?.distance?.coerceAtLeast(1f) ?: 1f
        shortcutSamples = scBuilt.map { it.copy(t = it.distance / shortcutTotalLength) }

        // 2) Highway East-West Connector: Downtown North (idx 46 right side) -> Coastal Highway (idx 166 right side)
        val cEntry = samples[connectorEntryMainIdx]
        val cExit = samples[connectorExitMainIdx]
        val connControls = listOf(
            cEntry.position - cEntry.forward * 14f + cEntry.right * 2.5f,
            cEntry.position + cEntry.right * 4.5f,
            Vec3(185f, 2.2f, -155f),
            Vec3(415f, 2.5f, -75f),
            cExit.position + cExit.right * 4.5f,
            cExit.position + cExit.forward * 16f,
        )
        val connBuilt = buildBranchSamples(connControls, segSteps = 14, halfWidth = connectorHalfWidth)
        connectorTotalLength = connBuilt.lastOrNull()?.distance?.coerceAtLeast(1f) ?: 1f
        connectorSamples = connBuilt.map { it.copy(t = it.distance / connectorTotalLength) }

        val mapPts = mutableListOf<Pair<Float, Float>>()
        for (i in samples.indices step 3) {
            mapPts.add(normalizeToMap(samples[i].position.x, samples[i].position.z))
        }
        miniMapPoints = mapPts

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

        // 3D Jump Ramps (ramp[0] in left racing lane -3.4f, width 5.2f so center line stays flat for bomb)
        val rampMain1 = samples[16]
        val rampMain1Pos = rampMain1.position - rampMain1.right * 3.4f
        val rampShortcut = shortcutSamples[shortcutSamples.size / 2]
        val rampHighway = samples[160]
        val rampHighwayPos = rampHighway.position - rampHighway.right * 4.8f
        val rampMountain = samples[276]
        val rampMountainPos = rampMountain.position + rampMountain.right * 2.4f
        val rampBridge = samples[98]
        val rampBridgePos = rampBridge.position + rampBridge.right * 3.2f

        jumpRamps = listOf(
            makeRamp(rampMain1Pos, rampMain1, width = 5.2f, length = 11.5f, height = 2.45f, launchBoost = 1.40f),
            makeRamp(rampShortcut.position, rampShortcut, width = 6.2f, length = 12.0f, height = 2.85f, launchBoost = 1.48f),
            makeRamp(rampHighwayPos, rampHighway, width = 6.0f, length = 13.0f, height = 2.75f, launchBoost = 1.46f),
            makeRamp(rampBridgePos, rampBridge, width = 5.8f, length = 12.0f, height = 2.50f, launchBoost = 1.42f),
            makeRamp(rampMountainPos, rampMountain, width = 5.6f, length = 11.5f, height = 2.65f, launchBoost = 1.44f),
        )

        // Hazard Bombs placed cleanly (bombs[0] at samples[19] offset 0f for straight-drive test!)
        val bombConfigs = listOf(
            19 to 0.0f,
            54 to -2.2f,
            92 to -2.8f,
            136 to 3.4f,
            174 to -4.2f,
            210 to 2.2f,
            240 to -1.8f,
            268 to 2.2f,
            296 to -1.8f,
            326 to 2.4f,
            354 to -2.0f,
            372 to 1.8f,
        )
        val builtBombs = mutableListOf<BombSpawn>()
        for ((idx, lat) in bombConfigs) {
            val s = samples[idx % samples.size]
            val p = s.position + s.right * lat
            builtBombs.add(BombSpawn(p.x, p.y, p.z))
        }
        val scBombSample = shortcutSamples[(shortcutSamples.size * 3) / 4]
        val scBombPos = scBombSample.position + scBombSample.right * 1.4f
        builtBombs.add(BombSpawn(scBombPos.x, scBombPos.y, scBombPos.z))
        bombSpawns = builtBombs

        // Animated 3D Waterfalls near Mountain Ridge Lookout & Valley Gorge
        val wfSample1 = samples[272]
        val wfTop1 = wfSample1.position + wfSample1.right * 24f + Vec3(0f, 36f, 0f)
        val wfBot1 = wfSample1.position + wfSample1.right * 19f + Vec3(0f, -24f, 0f)
        val wfSample2 = samples[324]
        val wfTop2 = wfSample2.position - wfSample2.right * 32f + Vec3(0f, 32f, 0f)
        val wfBot2 = Vec3(wfTop2.x + wfSample2.right.x * 6f, -2.5f, wfTop2.z + wfSample2.right.z * 6f)
        waterfalls = listOf(
            WaterfallSpec(wfTop1, wfBot1, wfSample1.forward, width = 14f),
            WaterfallSpec(wfTop2, wfBot2, wfSample2.forward, width = 12f),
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
                    zone = WorldZone.CITY,
                    halfWidth = halfWidth,
                )
            )
        }
        return built
    }

    private fun zoneForSampleIndex(idx: Int): WorldZone = when (idx) {
        in 0..74 -> WorldZone.CITY
        in 75..123 -> WorldZone.COASTAL_BRIDGE
        in 124..201 -> WorldZone.HIGHWAY
        in 202..229 -> WorldZone.TUNNEL
        in 230..311 -> WorldZone.MOUNTAIN
        in 312..343 -> WorldZone.VALLEY_BRIDGE
        else -> WorldZone.CITY
    }

    private fun baseHalfWidthForZone(zone: WorldZone): Float = when (zone) {
        WorldZone.CITY -> 8.4f
        WorldZone.COASTAL_BRIDGE -> 9.8f
        WorldZone.HIGHWAY -> 11.6f
        WorldZone.TUNNEL -> 8.8f
        WorldZone.MOUNTAIN -> 8.8f
        WorldZone.VALLEY_BRIDGE -> 9.6f
    }

    private fun smoothHalfWidthForIndex(idx: Int): Float {
        // Blend widths gently over 6 samples at zone boundaries so barriers & lane lines never step abruptly
        val n = 384
        var sum = 0f
        for (off in -3..3) {
            val k = (idx + off + n) % n
            sum += baseHalfWidthForZone(zoneForSampleIndex(k))
        }
        return sum / 7f
    }

    fun barrierOffsetAt(sample: TrackSample): Float = sample.halfWidth + 2.2f

    fun isMainBarrierOpenAt(sampleIdx: Int, side: Float): Boolean {
        if (side > 0f && sampleIdx in (shortcutEntryMainIdx - 3)..(shortcutEntryMainIdx + 4)) return true
        if (side < 0f && sampleIdx in (shortcutExitMainIdx - 4)..(shortcutExitMainIdx + 3)) return true
        if (side > 0f && sampleIdx in (connectorEntryMainIdx - 3)..(connectorEntryMainIdx + 3)) return true
        if (side > 0f && sampleIdx in (connectorExitMainIdx - 3)..(connectorExitMainIdx + 3)) return true
        return false
    }

    fun startDistanceForMode(mode: RaceMode): Float = when (mode) {
        RaceMode.CITY_RACE, RaceMode.RACE_3_LAPS, RaceMode.TIME_TRIAL, RaceMode.FREE_DRIVE -> totalLength - 8f
        RaceMode.BRIDGE_RACE -> samples[64].distance
        RaceMode.HIGHWAY_RACE -> samples[122].distance
        RaceMode.MOUNTAIN_RACE -> samples[228].distance
    }

    fun checkpointsForMode(mode: RaceMode): List<CheckpointGate> {
        if (!mode.isSectorMission) return emptyList()
        val indices = when (mode) {
            RaceMode.CITY_RACE -> listOf(14, 28, 42, 56, 68, 78)
            RaceMode.BRIDGE_RACE -> listOf(80, 96, 112, 128, 144, 160)
            RaceMode.HIGHWAY_RACE -> listOf(138, 154, 170, 186, 200, 214)
            RaceMode.MOUNTAIN_RACE -> listOf(246, 266, 286, 304, 322, 342)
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
