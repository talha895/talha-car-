package com.example.game

import kotlin.math.abs
import kotlin.math.atan2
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

/**
 * Smooth closed-loop 3D Downtown City Circuit generated via Catmull-Rom spline,
 * plus an Express Shortcut Lane cutting across the upper downtown plaza,
 * 3D high-launch Jump Ramps, and Bomb hazard spawns.
 */
class TrackSpline(samplesPerSegment: Int = 26) {
    val roadHalfWidth = 8.2f
    val curbWidth = 1.1f
    val barrierOffset = 10.6f

    val shortcutHalfWidth = 5.4f
    val shortcutBarrierOffset = 7.0f

    private val controlPoints = listOf(
        Vec3(0f, 0.0f, 0f),          // Start/Finish straight
        Vec3(0f, 0.2f, -110f),       // End of main straight
        Vec3(38f, 2.2f, -195f),      // Turn 1 sweeping right
        Vec3(125f, 5.2f, -215f),     // Uphill crest
        Vec3(195f, 3.8f, -155f),     // Turn 2 descending right
        Vec3(175f, 1.4f, -72f),      // Chicane entry
        Vec3(235f, 0.8f, -10f),      // Chicane apex
        Vec3(270f, 2.5f, 75f),       // Fast back straight
        Vec3(220f, 4.4f, 165f),      // Parabolic hairpin entry
        Vec3(120f, 2.8f, 195f),      // Parabolic apex
        Vec3(45f, 1.0f, 145f),       // Final sweeper exit
        Vec3(4f, 0.0f, 82f),         // Approach to Start/Finish
    )

    val samples: List<TrackSample>
    val shortcutSamples: List<TrackSample>
    val shortcutEntryMainIdx: Int = 26
    val shortcutExitMainIdx: Int = 132
    val shortcutEntryDist: Float
    val shortcutExitDist: Float
    val shortcutTotalLength: Float

    val totalLength: Float
    val minX: Float
    val maxX: Float
    val minZ: Float
    val maxZ: Float
    val miniMapPoints: List<Pair<Float, Float>>
    val shortcutMiniMapPoints: List<Pair<Float, Float>>
    val jumpRamps: List<JumpRamp>
    val bombSpawns: List<BombSpawn>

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
                )
            )
        }

        samples = built
        minX = xMin - 24f
        maxX = xMax + 24f
        minZ = zMin - 24f
        maxZ = zMax + 24f

        // Build Express Shortcut Lane branching from right side of main straight (sample 26)
        // across the inner downtown plaza directly to sample 132 (bypassing the huge north loop!)
        val sEntry = samples[shortcutEntryMainIdx]
        val sExit = samples[shortcutExitMainIdx]
        shortcutEntryDist = sEntry.distance
        shortcutExitDist = sExit.distance

        val scControls = listOf(
            sEntry.position - sEntry.forward * 14f + sEntry.right * 2.5f,
            sEntry.position + sEntry.right * 4.5f,
            Vec3(58f, 1.2f, -104f),
            Vec3(122f, 1.5f, -84f),
            sExit.position + sExit.right * 3.0f,
            sExit.position + sExit.forward * 16f,
        )
        val scRaw = mutableListOf<Vec3>()
        val scSegSteps = 16
        for (seg in 1..3) {
            val p0 = scControls[seg - 1]
            val p1 = scControls[seg]
            val p2 = scControls[seg + 1]
            val p3 = scControls[seg + 2]
            for (k in 0 until scSegSteps) {
                val u = k.toFloat() / scSegSteps.toFloat()
                scRaw.add(catmullRom(p0, p1, p2, p3, u))
            }
        }
        scRaw.add(scControls[4])

        val scCount = scRaw.size
        val scBuilt = ArrayList<TrackSample>(scCount)
        var scDist = 0f
        for (i in 0 until scCount) {
            if (i > 0) scDist += (scRaw[i] - scRaw[i - 1]).length()
            val prev = scRaw[(i - 1).coerceAtLeast(0)]
            val curr = scRaw[i]
            val next = scRaw[(i + 1).coerceAtMost(scCount - 1)]
            val fwd = (next - prev).normalized()
            val right = fwd.cross(Vec3(0f, 1f, 0f)).normalized()
            val up = right.cross(fwd).normalized()
            scBuilt.add(
                TrackSample(
                    index = i,
                    position = curr,
                    forward = fwd,
                    right = right,
                    up = up,
                    distance = scDist,
                    curvature = 0f,
                    t = 0f,
                )
            )
        }
        shortcutTotalLength = scDist.coerceAtLeast(1f)
        shortcutSamples = scBuilt.map { it.copy(t = it.distance / shortcutTotalLength) }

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

        // 3D Jump Ramps (on main avenue straight, inside the shortcut, and on back boulevard!)
        val rampMain1 = samples[16]
        val rampMain1Pos = rampMain1.position - rampMain1.right * 3.0f
        val rampShortcut = shortcutSamples[shortcutSamples.size / 2]
        val rampBack = samples[192]
        val rampBackPos = rampBack.position + rampBack.right * 1.5f

        jumpRamps = listOf(
            JumpRamp(
                x = rampMain1Pos.x,
                y = rampMain1Pos.y,
                z = rampMain1Pos.z,
                fwdX = rampMain1.forward.x,
                fwdZ = rampMain1.forward.z,
                rightX = rampMain1.right.x,
                rightZ = rampMain1.right.z,
                width = 5.4f,
                length = 11.5f,
                height = 2.45f,
                launchBoost = 1.40f,
            ),
            JumpRamp(
                x = rampShortcut.position.x,
                y = rampShortcut.position.y,
                z = rampShortcut.position.z,
                fwdX = rampShortcut.forward.x,
                fwdZ = rampShortcut.forward.z,
                rightX = rampShortcut.right.x,
                rightZ = rampShortcut.right.z,
                width = 6.2f,
                length = 12.0f,
                height = 2.85f,
                launchBoost = 1.48f,
            ),
            JumpRamp(
                x = rampBackPos.x,
                y = rampBackPos.y,
                z = rampBackPos.z,
                fwdX = rampBack.forward.x,
                fwdZ = rampBack.forward.z,
                rightX = rampBack.right.x,
                rightZ = rampBack.right.z,
                width = 5.6f,
                length = 11.5f,
                height = 2.65f,
                launchBoost = 1.42f,
            ),
        )

        // Hazard Bombs placed along the middle of the roads (avoiding start grid & ramps)
        val bombConfigs = listOf(
            23 to 0.0f,
            56 to -2.2f,
            88 to 1.8f,
            120 to -1.4f,
            154 to 2.2f,
            174 to -2.0f,
            212 to 0.0f,
            242 to 2.4f,
            268 to -1.8f,
            290 to 1.5f,
        )
        val builtBombs = mutableListOf<BombSpawn>()
        for ((idx, lat) in bombConfigs) {
            val s = samples[idx % samples.size]
            val p = s.position + s.right * lat
            builtBombs.add(BombSpawn(p.x, p.y, p.z))
        }
        // Also place 1 tricky bomb inside shortcut after the jump ramp!
        val scBombSample = shortcutSamples[(shortcutSamples.size * 3) / 4]
        val scBombPos = scBombSample.position + scBombSample.right * 1.4f
        builtBombs.add(BombSpawn(scBombPos.x, scBombPos.y, scBombPos.z))
        bombSpawns = builtBombs
    }

    fun isMainBarrierOpenAt(sampleIdx: Int, side: Float): Boolean {
        if (side > 0f && sampleIdx in (shortcutEntryMainIdx - 3)..(shortcutEntryMainIdx + 4)) return true
        if (side < 0f && sampleIdx in (shortcutExitMainIdx - 4)..(shortcutExitMainIdx + 3)) return true
        return false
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
        )
    }

    fun projectPoint(x: Float, z: Float, hintIndex: Int? = null): TrackProjection {
        val count = samples.size
        var bestIdx = 0
        var bestDistSq = Float.MAX_VALUE

        if (hintIndex != null && hintIndex in 0 until count) {
            val window = 28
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

        if (hintIndex == null || bestDistSq > 900f) {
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

    fun projectShortcut(x: Float, z: Float): TrackProjection {
        var bestIdx = 0
        var bestDistSq = Float.MAX_VALUE
        for (i in shortcutSamples.indices) {
            val s = shortcutSamples[i]
            val dx = x - s.position.x
            val dz = z - s.position.z
            val dSq = dx * dx + dz * dz
            if (dSq < bestDistSq) {
                bestDistSq = dSq
                bestIdx = i
            }
        }
        val sample = shortcutSamples[bestIdx]
        val dx = x - sample.position.x
        val dz = z - sample.position.z
        val lateral = dx * sample.right.x + dz * sample.right.z
        return TrackProjection(
            sample = sample,
            lateralOffset = lateral,
            distanceSquared = bestDistSq,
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
