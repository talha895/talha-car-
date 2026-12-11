package com.example.game

import com.example.model.CarClassId
import com.example.model.CarPaint
import com.example.model.CarRefit
import com.example.model.CarSpec
import com.example.model.ControlInputs
import com.example.model.RaceMode
import com.example.model.TelemetryState
import com.example.model.TrafficVehicleType
import com.example.model.WorldZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

data class CarPose(
    val x: Float,
    val y: Float,
    val z: Float,
    val headingRad: Float,
    val pitchDeg: Float,
    val rollDeg: Float,
    val wheelSteerDeg: Float,
    val wheelSpinDeg: Float,
    val isBraking: Boolean,
    val isNitroActive: Boolean,
    val isExploded: Boolean,
    val isOnFire: Boolean,
    val paint: CarPaint,
    val spec: CarSpec,
    val refit: CarRefit = CarRefit(),
)

data class TrafficPose(
    val x: Float,
    val y: Float,
    val z: Float,
    val headingRad: Float,
    val rollDeg: Float,
    val type: TrafficVehicleType,
    val paint: CarPaint,
    val isBraking: Boolean,
)

class TrackBombState(
    val spawn: BombSpawn,
    var respawnTimer: Float = 0f,
)

class AiRacer(
    val spec: CarSpec,
    val paint: CarPaint,
    var trackDistance: Float,
    val targetLaneOffset: Float,
    val baseSpeedFactor: Float,
) {
    var x = 0f
    var y = 0f
    var z = 0f
    var headingRad = 0f
    var speedMs = 0f
    var wheelSpinDeg = 0f
    var wheelSteerDeg = 0f
    var rollDeg = 0f
    var totalProgressMeters = 0f
    var isBraking = false
}

class TrafficVehicle(
    val type: TrafficVehicleType,
    val paint: CarPaint,
    var trackDistance: Float,
    val laneOffset: Float,
    val cruiseSpeedMs: Float,
) {
    var x = 0f
    var y = 0f
    var z = 0f
    var headingRad = 0f
    var speedMs = cruiseSpeedMs
    var rollDeg = 0f
    var isBraking = false
}

class CarPhysicsEngine(
    private val track: TrackSpline,
) {
    // Player physical state
    var posX = 0f
        private set
    var posY = 0f
        private set
    var posZ = 0f
        private set
    var headingRad = PI.toFloat()
        private set
    var velX = 0f
        private set
    var velZ = 0f
        private set
    var velY = 0f
        private set
    var steerSmoothed = 0f
        private set
    var wheelSpinDeg = 0f
        private set
    var pitchDeg = 0f
        private set
    var rollDeg = 0f
        private set
    var nitroFuel = 1.0f
        private set
    var isDrifting = false
        private set
    var isNitroActive = false
        private set
    var isBrakingVisual = false
        private set

    // Health, Damage, Fire & Explosion state
    var carHealth = 100
        private set
    var isOnFire = false
        private set
    var isExploded = false
        private set
    var isAirborne = false
        private set
    var isOnShortcut = false
        private set
    var currentZone: WorldZone = WorldZone.CITY
        private set
    var shakeIntensity = 0f
        private set
    @Volatile var wetGripFactor = 1.0f

    private var wallHitCooldown = 0f
    private var carHitCooldown = 0f
    private var alertTimer = 0f
    private var recentAlert: String? = null
    private var wasOnShortcut = false
    private var wasOnConnector = false
    private var wasOnExpressway = false
    private var lastZone: WorldZone = WorldZone.CITY

    val bombs: MutableList<TrackBombState> = track.bombSpawns.map { TrackBombState(it) }.toMutableList()
    private val pendingExplosions = mutableListOf<Vec3>()
    private val pendingSparks = mutableListOf<Vec3>()

    // Race progress & Checkpoints state
    var playerSpec: CarSpec = CarSpec.ALL.first()
        private set
    var playerPaint: CarPaint = CarPaint.CRIMSON
        private set
    var playerRefit: CarRefit = CarRefit()
        private set
    var raceMode: RaceMode = RaceMode.RACE_3_LAPS
        private set

    private var trackHintIdx = 0
    private var lastTrackDist = 0f
    private var totalProgressMeters = 0f
    private var currentLap = 1
    private var currentLapTimeMs = 0f
    private var totalRaceTimeMs = 0f
    private var bestLapMs: Long? = null
    private var lastLapMs: Long? = null
    private var isNewRecord = false
    private var countdownTimer = 3.4f
    private var raceFinished = false
    private var finishPosition = 1
    private var isWrongWay = false
    private var forwardTrackSigned = 0f

    val checkpoints = mutableListOf<CheckpointGate>()
    var nextCheckpointIdx = 0
        private set
    val aiRacers = mutableListOf<AiRacer>()
    val trafficVehicles = mutableListOf<TrafficVehicle>()

    var onLapCompleted: ((lapTimeMs: Long) -> Unit)? = null
    var onRaceFinished: ((position: Int, hasAi: Boolean) -> Unit)? = null

    fun resetSession(
        spec: CarSpec,
        paint: CarPaint,
        mode: RaceMode,
        savedBestLapMs: Long?,
        refit: CarRefit = CarRefit(),
        aiPaceScale: Float = 1.0f,
        isPvpDuel: Boolean = false,
    ) {
        playerSpec = spec
        playerPaint = paint
        playerRefit = refit
        raceMode = mode
        bestLapMs = savedBestLapMs
        lastLapMs = null
        isNewRecord = false

        val startDist = track.startDistanceForMode(mode)
        val startSample = track.interpolateAtDistance(startDist)
        val laneOffset = if (mode.hasAi) -2.4f else 0f
        val startPos = startSample.position + startSample.right * laneOffset

        posX = startPos.x
        posY = startPos.y
        posZ = startPos.z
        headingRad = atan2(startSample.forward.x, startSample.forward.z)
        velX = 0f
        velY = 0f
        velZ = 0f
        steerSmoothed = 0f
        wheelSpinDeg = 0f
        pitchDeg = 0f
        rollDeg = 0f
        nitroFuel = 1.0f
        isDrifting = false
        isNitroActive = false
        isBrakingVisual = false

        carHealth = 100
        isOnFire = false
        isExploded = false
        isAirborne = false
        isOnShortcut = false
        wasOnShortcut = false
        wasOnConnector = false
        wasOnExpressway = false
        currentZone = startSample.zone
        lastZone = startSample.zone
        shakeIntensity = 0f
        wallHitCooldown = 0f
        carHitCooldown = 0f
        alertTimer = 0f
        recentAlert = null
        pendingExplosions.clear()
        pendingSparks.clear()

        trackHintIdx = startSample.index
        lastTrackDist = startSample.distance
        totalProgressMeters = if (!mode.isSectorMission) -8f else 0f
        currentLap = 1
        currentLapTimeMs = 0f
        totalRaceTimeMs = 0f
        countdownTimer = if (mode == RaceMode.FREE_DRIVE) -1f else 3.4f
        raceFinished = false
        finishPosition = 1
        isWrongWay = false

        checkpoints.clear()
        checkpoints.addAll(track.checkpointsForMode(mode))
        nextCheckpointIdx = 0

        aiRacers.clear()
        if (mode.hasAi) {
            val rivalConfigs = if (isPvpDuel) {
                listOf(
                    Triple(CarClassId.TITAN_V8, CarPaint.PEARL, 2.4f to (0.94f * aiPaceScale)),
                )
            } else {
                listOf(
                    Triple(CarClassId.APEX_R, CarPaint.SAPPHIRE, 2.4f to (0.90f * aiPaceScale)),
                    Triple(CarClassId.TITAN_V8, CarPaint.SOLAR_GOLD, -2.4f to (0.85f * aiPaceScale)),
                    Triple(CarClassId.VELOCE_GT, CarPaint.VENENO_GREEN, 2.4f to (0.80f * aiPaceScale)),
                )
            }
            rivalConfigs.forEachIndexed { idx, (carId, rPaint, laneAndPace) ->
                val rawD = if (mode.isSectorMission) {
                    (startDist + 7f + idx * 7.5f) % track.totalLength
                } else {
                    (track.totalLength - 2f + idx * 7.5f) % track.totalLength
                }
                val s = track.interpolateAtDistance(rawD)
                val p = s.position + s.right * laneAndPace.first
                val initialProg = if (mode.isSectorMission) {
                    7f + idx * 7.5f
                } else {
                    if (rawD > track.totalLength * 0.5f) rawD - track.totalLength else rawD
                }
                val ai = AiRacer(
                    spec = CarSpec.byId(carId),
                    paint = rPaint,
                    trackDistance = rawD,
                    targetLaneOffset = laneAndPace.first,
                    baseSpeedFactor = laneAndPace.second.coerceIn(0.68f, 1.08f),
                ).apply {
                    x = p.x
                    y = p.y
                    z = p.z
                    headingRad = atan2(s.forward.x, s.forward.z)
                    totalProgressMeters = initialProg
                }
                aiRacers.add(ai)
            }
        }

        // Spawn 18 realistic AI Traffic vehicles (Cars, Buses & Trucks) cruising in right traffic lanes
        // Placed at distances >= 260m from start line so initial start-straight tests stay unobstructed
        trafficVehicles.clear()
        val trafficBlueprints = listOf(
            TrafficVehicleType.SEDAN to CarPaint.PEARL,
            TrafficVehicleType.BUS to CarPaint.SOLAR_GOLD,
            TrafficVehicleType.TRUCK to CarPaint.SAPPHIRE,
            TrafficVehicleType.SEDAN to CarPaint.OBSIDIAN,
            TrafficVehicleType.TRUCK to CarPaint.CRIMSON,
            TrafficVehicleType.SEDAN to CarPaint.VENENO_GREEN,
            TrafficVehicleType.BUS to CarPaint.SAPPHIRE,
            TrafficVehicleType.SEDAN to CarPaint.PEARL,
            TrafficVehicleType.TRUCK to CarPaint.PEARL,
            TrafficVehicleType.SEDAN to CarPaint.NEON_PINK,
            TrafficVehicleType.BUS to CarPaint.CRIMSON,
            TrafficVehicleType.SEDAN to CarPaint.SOLAR_GOLD,
            TrafficVehicleType.SEDAN to CarPaint.SAPPHIRE,
            TrafficVehicleType.TRUCK to CarPaint.SOLAR_GOLD,
            TrafficVehicleType.SEDAN to CarPaint.CRIMSON,
            TrafficVehicleType.BUS to CarPaint.VENENO_GREEN,
            TrafficVehicleType.SEDAN to CarPaint.PEARL,
            TrafficVehicleType.TRUCK to CarPaint.OBSIDIAN,
        )
        val totalTraffic = trafficBlueprints.size
        val usableSpan = (track.totalLength - 340f).coerceAtLeast(500f)
        for (k in 0 until totalTraffic) {
            val (vType, vPaint) = trafficBlueprints[k]
            val dist = (260f + (k.toFloat() / totalTraffic) * usableSpan) % track.totalLength
            val sample = track.interpolateAtDistance(dist)
            // Keep civilian traffic in right traffic lanes (+2.8m to +5.6m), leaving left side as dedicated Racing Lane!
            val lane = when (vType) {
                TrafficVehicleType.BUS, TrafficVehicleType.TRUCK -> 4.6f
                TrafficVehicleType.SEDAN -> if (k % 2 == 0) 2.8f else 5.2f
            }.coerceAtMost(sample.halfWidth - 1.8f)
            val cruise = when (vType) {
                TrafficVehicleType.SEDAN -> 20.5f
                TrafficVehicleType.BUS -> 15.5f
                TrafficVehicleType.TRUCK -> 14.0f
            }
            val pos = sample.position + sample.right * lane
            trafficVehicles.add(
                TrafficVehicle(
                    type = vType,
                    paint = vPaint,
                    trackDistance = dist,
                    laneOffset = lane,
                    cruiseSpeedMs = cruise,
                ).apply {
                    x = pos.x
                    y = pos.y
                    z = pos.z
                    headingRad = atan2(sample.forward.x, sample.forward.z)
                }
            )
        }
    }

    fun getActiveCheckpointGate(): CheckpointGate? =
        if (nextCheckpointIdx in checkpoints.indices) checkpoints[nextCheckpointIdx] else null

    fun repairAndRespawn() {
        val sample = track.samples[trackHintIdx.coerceIn(track.samples.indices)]
        posX = sample.position.x
        posY = sample.position.y + 0.1f
        posZ = sample.position.z
        headingRad = atan2(sample.forward.x, sample.forward.z)
        velX = 0f
        velY = 0f
        velZ = 0f
        carHealth = 100
        isOnFire = false
        isExploded = false
        isAirborne = false
        isOnShortcut = false
        wasOnShortcut = false
        wasOnConnector = false
        wasOnExpressway = false
        wallHitCooldown = 0.5f
        carHitCooldown = 0.5f
        showAlert("CAR REPAIRED 100%", 1.6f)
    }

    fun teleportToSample(sampleIdx: Int, laneOffset: Float = -2.4f) {
        val safeIdx = sampleIdx.coerceIn(track.samples.indices)
        val sample = track.samples[safeIdx]
        val safeOffset = laneOffset.coerceIn(-(sample.halfWidth - 1.8f), sample.halfWidth - 1.8f)
        val targetPos = sample.position + sample.right * safeOffset
        posX = targetPos.x
        posY = targetPos.y + 0.06f
        posZ = targetPos.z
        headingRad = atan2(sample.forward.x, sample.forward.z)
        velX = 0f
        velY = 0f
        velZ = 0f
        steerSmoothed = 0f
        pitchDeg = 0f
        rollDeg = 0f
        isAirborne = false
        isOnShortcut = false
        wasOnShortcut = false
        wasOnConnector = false
        wasOnExpressway = false
        isWrongWay = false
        if (isExploded) {
            carHealth = 100
            isExploded = false
            isOnFire = false
        }
        trackHintIdx = safeIdx
        lastTrackDist = sample.distance
        currentZone = sample.zone
        lastZone = sample.zone
        countdownTimer = -1f
        wallHitCooldown = 0.4f
        carHitCooldown = 0.4f
        showAlert("ARRIVED: ${sample.zone.displayName.uppercase()}", 1.8f)
    }

    fun drainExplosions(): List<Vec3> {
        if (pendingExplosions.isEmpty()) return emptyList()
        val copy = pendingExplosions.toList()
        pendingExplosions.clear()
        return copy
    }

    fun drainSparks(): List<Vec3> {
        if (pendingSparks.isEmpty()) return emptyList()
        val copy = pendingSparks.toList()
        pendingSparks.clear()
        return copy
    }

    fun update(dtRaw: Float, inputs: ControlInputs): TelemetryState {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)

        if (countdownTimer > -1f) {
            countdownTimer -= dt
            if (countdownTimer <= -1f) countdownTimer = -1f
        }

        if (wallHitCooldown > 0f) wallHitCooldown = (wallHitCooldown - dt).coerceAtLeast(0f)
        if (carHitCooldown > 0f) carHitCooldown = (carHitCooldown - dt).coerceAtLeast(0f)
        if (shakeIntensity > 0f) shakeIntensity = (shakeIntensity - dt * 4.2f).coerceAtLeast(0f)
        if (alertTimer > 0f) {
            alertTimer -= dt
            if (alertTimer <= 0f) recentAlert = null
        }

        val canDrive = countdownTimer <= 0.0f && !raceFinished && !isExploded
        val subSteps = 2
        val subDt = dt / subSteps

        for (step in 0 until subSteps) {
            stepPlayer(subDt, if (canDrive) inputs else ControlInputs())
            if (canDrive || countdownTimer <= 0.0f) {
                stepAiRacers(subDt)
                stepTrafficVehicles(subDt)
                if (!isExploded) {
                    resolveCarCollisions()
                }
            } else {
                // Even during countdown, allow ambient city/highway traffic to roll smoothly
                stepTrafficVehicles(subDt)
            }
        }

        if (canDrive) {
            currentLapTimeMs += dt * 1000f
            totalRaceTimeMs += dt * 1000f
        }

        val speedMs = sqrt(velX * velX + velZ * velZ)
        val speedKmh = (speedMs * 3.6f).toInt()
        val maxMs = playerSpec.topSpeedKmh / 3.6f
        val (gearStr, rpmNorm) = computeGearAndRpm(speedMs, maxMs, forwardTrackSigned, canDrive, inputs.throttle)

        val playerPosMap = track.normalizeToMap(posX, posZ)
        val rivalDots = aiRacers.map { track.normalizeToMap(it.x, it.z) }
        val trafficDots = trafficVehicles.map { track.normalizeToMap(it.x, it.z) }
        val activeCp = getActiveCheckpointGate()
        val nextCpDot = activeCp?.let { track.normalizeToMap(it.x, it.z) }
        val positionRank = computeRank()

        val cdVal = when {
            countdownTimer > 2.4f -> 3
            countdownTimer > 1.4f -> 2
            countdownTimer > 0.4f -> 1
            countdownTimer > -0.45f -> 0
            else -> -1
        }

        return TelemetryState(
            speedKmh = speedKmh,
            rpmNormalized = rpmNorm,
            gear = gearStr,
            nitroNormalized = nitroFuel,
            carHealth = carHealth,
            isOnFire = isOnFire,
            isExploded = isExploded,
            isAirborne = isAirborne,
            isOnShortcut = isOnShortcut,
            recentAlert = recentAlert,
            currentLap = currentLap.coerceAtMost(raceMode.laps),
            totalLaps = raceMode.laps,
            position = positionRank,
            totalRacers = 1 + aiRacers.size,
            currentLapTimeMs = currentLapTimeMs.toLong(),
            bestLapTimeMs = bestLapMs,
            lastLapTimeMs = lastLapMs,
            totalRaceTimeMs = totalRaceTimeMs.toLong(),
            isDrifting = isDrifting && speedMs > 10f && !isAirborne,
            isNitroActive = isNitroActive && !isExploded,
            isWrongWay = isWrongWay && !isExploded && !raceMode.isSectorMission && raceMode != RaceMode.FREE_DRIVE,
            countdownValue = cdVal,
            raceFinished = raceFinished,
            finishPosition = finishPosition,
            isNewRecord = isNewRecord,
            playerNormX = playerPosMap.first,
            playerNormZ = playerPosMap.second,
            playerHeadingRad = headingRad,
            rivalMapDots = rivalDots,
            trafficMapDots = trafficDots,
            nextCheckpointMapDot = nextCpDot,
            currentZoneName = currentZone.displayName,
            currentZone = currentZone,
            checkpointIndex = nextCheckpointIdx,
            totalCheckpoints = checkpoints.size,
        )
    }

    private fun applyDamage(amount: Int, label: String) {
        if (isExploded || amount <= 0) return
        carHealth = (carHealth - amount).coerceAtLeast(0)
        isOnFire = carHealth in 1..40
        showAlert(label, 1.4f)
        if (carHealth <= 0) {
            isExploded = true
            isOnFire = true
            isNitroActive = false
            velY = max(velY, 8.8f)
            velX *= 0.35f
            velZ *= 0.35f
            shakeIntensity = 1.45f
            pendingExplosions.add(Vec3(posX, posY + 0.7f, posZ))
            showAlert("CAR EXPLODED!", 3.0f)
        }
    }

    private fun showAlert(text: String, durationSec: Float) {
        recentAlert = text
        alertTimer = durationSec
    }

    private fun stepPlayer(dt: Float, inputs: ControlInputs) {
        val fwdX = sin(headingRad)
        val fwdZ = cos(headingRad)
        val rightX = -cos(headingRad)
        val rightZ = sin(headingRad)

        val forwardSpeed = velX * fwdX + velZ * fwdZ
        val lateralSpeed = velX * rightX + velZ * rightZ
        forwardTrackSigned = forwardSpeed

        val targetSteer = inputs.steer.coerceIn(-1f, 1f)
        val steerRate = if (abs(targetSteer) > abs(steerSmoothed)) 5.8f else 8.8f
        val steerAlpha = (1f - exp(-steerRate * dt)).coerceIn(0f, 1f)
        steerSmoothed += (targetSteer - steerSmoothed) * steerAlpha

        val speedAbs = abs(forwardSpeed)
        val maxSpeedMs = playerSpec.topSpeedKmh / 3.6f
        val speedRatio = (speedAbs / maxSpeedMs).coerceIn(0f, 1.2f)
        val steerAuthority = (1.0f - speedRatio * 0.44f).coerceIn(0.42f, 1.0f)

        val wantsNitro = inputs.nitro && nitroFuel > 0.04f && inputs.throttle > 0.1f && !isExploded
        isNitroActive = wantsNitro
        if (wantsNitro) {
            nitroFuel = (nitroFuel - dt * 0.24f).coerceAtLeast(0f)
        } else if (!isExploded) {
            val driftRecharge = if (isDrifting && speedAbs > 14f) dt * 0.14f else dt * 0.045f
            nitroFuel = (nitroFuel + driftRecharge).coerceAtMost(1f)
        }

        val effectiveMaxSpeed = maxSpeedMs * if (wantsNitro) (1.14f + playerSpec.nitroBoost * 0.08f) else 1.0f
        val engineForce = (22f + playerSpec.acceleration * 18f) * if (wantsNitro) 1.48f else 1.0f

        var accel = 0f
        isBrakingVisual = false
        if (!isAirborne && !isExploded) {
            if (inputs.throttle > 0.02f) {
                val torqueFade = (1f - (forwardSpeed / effectiveMaxSpeed).coerceIn(0f, 1f) * 0.58f)
                accel += inputs.throttle * engineForce * torqueFade
            }
            if (inputs.brake > 0.02f) {
                isBrakingVisual = true
                if (forwardSpeed > 1.5f) {
                    accel -= inputs.brake * 36f
                } else if (forwardSpeed > -15.5f) {
                    accel -= inputs.brake * 16f
                }
            }
        }

        val mainProjPre = track.projectPoint(posX, posZ, trackHintIdx)
        val scProjPre = track.projectShortcut(posX, posZ)
        val connProjPre = track.projectConnector(posX, posZ)
        val expProjPre = track.projectExpressway(posX, posZ)
        val preOnShortcut = scProjPre.distanceSquared < (track.shortcutBarrierOffset + 1.2f) * (track.shortcutBarrierOffset + 1.2f) &&
            scProjPre.sample.t in 0.06f..0.94f
        val preOnConnector = !preOnShortcut &&
            connProjPre.distanceSquared < (track.connectorBarrierOffset + 1.2f) * (track.connectorBarrierOffset + 1.2f) &&
            connProjPre.sample.t in 0.06f..0.94f
        val preOnExpressway = !preOnShortcut && !preOnConnector &&
            expProjPre.distanceSquared < (track.expresswayBarrierOffset + 1.2f) * (track.expresswayBarrierOffset + 1.2f) &&
            expProjPre.sample.t in 0.025f..0.975f &&
            (expProjPre.sample.t in 0.06f..0.94f || abs(mainProjPre.lateralOffset) > mainProjPre.sample.halfWidth * 0.85f)

        val offRoad = when {
            preOnShortcut -> abs(scProjPre.lateralOffset) > track.shortcutHalfWidth + 0.6f
            preOnConnector -> abs(connProjPre.lateralOffset) > track.connectorHalfWidth + 0.6f
            preOnExpressway -> abs(expProjPre.lateralOffset) > track.expresswayHalfWidth + 0.6f
            else -> abs(mainProjPre.lateralOffset) > mainProjPre.sample.halfWidth + 0.6f
        }

        val rollingDrag = when {
            isExploded -> 2.4f
            isAirborne -> 0.05f
            offRoad -> 1.35f
            else -> 0.16f
        }
        val aeroDrag = 0.0028f * forwardSpeed * abs(forwardSpeed)
        var newForwardSpeed = forwardSpeed + (accel - forwardSpeed * rollingDrag - aeroDrag) * dt
        newForwardSpeed = newForwardSpeed.coerceIn(-16f, effectiveMaxSpeed)

        val airControl = if (isAirborne) 0.25f else 1.0f
        val moveFactor = (speedAbs / 5.5f).coerceIn(0f, 1f)
        val reverseSign = if (forwardSpeed < -0.5f) -1f else 1f
        val baseTurnRate = 1.65f + playerSpec.handling * 0.85f
        val driftTurnBoost = if (inputs.drift && speedAbs > 10f) 1.28f else 1.0f
        val yawDelta = -steerSmoothed * baseTurnRate * steerAuthority * driftTurnBoost * moveFactor * reverseSign * airControl * dt
        headingRad += yawDelta

        val nFwdX = sin(headingRad)
        val nFwdZ = cos(headingRad)
        val nRightX = -cos(headingRad)
        val nRightZ = sin(headingRad)

        val isSlide = !isAirborne && inputs.drift && speedAbs > 11f && abs(steerSmoothed) > 0.15f
        val lateralGrip = when {
            isAirborne -> 0.8f
            isSlide -> (3.5f + playerSpec.driftControl * 1.5f) * wetGripFactor
            else -> (11.5f + playerSpec.handling * 3.8f) * wetGripFactor
        }
        val dampedLateral = lateralSpeed * exp(-(lateralGrip * dt).coerceIn(0f, 4f))
        isDrifting = isSlide || (!isAirborne && abs(lateralSpeed) > 4.2f && speedAbs > 14f)

        velX = nFwdX * newForwardSpeed + nRightX * dampedLateral
        velZ = nFwdZ * newForwardSpeed + nRightZ * dampedLateral

        posX += velX * dt
        posZ += velZ * dt

        // Road, Shortcut, Cross-Highway Connector & Northern Expressway Projection
        val mainProj = track.projectPoint(posX, posZ, mainProjPre.sample.index)
        val scProj = track.projectShortcut(posX, posZ)
        val connProj = track.projectConnector(posX, posZ)
        val expProj = track.projectExpressway(posX, posZ)
        val onShortcutNow = scProj.distanceSquared < (track.shortcutBarrierOffset + 1.2f) * (track.shortcutBarrierOffset + 1.2f) &&
            scProj.sample.t in 0.06f..0.94f
        val onConnectorNow = !onShortcutNow &&
            connProj.distanceSquared < (track.connectorBarrierOffset + 1.2f) * (track.connectorBarrierOffset + 1.2f) &&
            connProj.sample.t in 0.06f..0.94f
        val onExpresswayNow = !onShortcutNow && !onConnectorNow &&
            expProj.distanceSquared < (track.expresswayBarrierOffset + 1.2f) * (track.expresswayBarrierOffset + 1.2f) &&
            expProj.sample.t in 0.025f..0.975f &&
            (expProj.sample.t in 0.06f..0.94f || abs(mainProj.lateralOffset) > mainProj.sample.halfWidth * 0.85f)

        isOnShortcut = onShortcutNow || onConnectorNow || onExpresswayNow
        if (onShortcutNow && !wasOnShortcut) {
            showAlert("EXPRESS SHORTCUT!", 1.5f)
        } else if (onConnectorNow && !wasOnConnector) {
            showAlert("HIGHWAY CONNECTOR!", 1.5f)
        } else if (onExpresswayNow && !wasOnExpressway) {
            showAlert("NORTHERN EXPRESSWAY!", 1.5f)
        }
        wasOnShortcut = onShortcutNow
        wasOnConnector = onConnectorNow
        wasOnExpressway = onExpresswayNow

        trackHintIdx = mainProj.sample.index
        var groundY: Float
        val activeSample: TrackSample

        when {
            onShortcutNow -> {
                activeSample = track.interpolateAlongProjection(posX, posZ, scProj, track.shortcutSamples, closed = false)
                groundY = activeSample.position.y
                val maxScLat = track.shortcutBarrierOffset - playerSpec.width * 0.52f
                if (abs(scProj.lateralOffset) > maxScLat) {
                    val sign = if (scProj.lateralOffset > 0f) 1f else -1f
                    val clamped = activeSample.position + activeSample.right * (sign * maxScLat)
                    posX = clamped.x
                    posZ = clamped.z
                    handleBarrierImpact(activeSample.right, sign)
                }
            }
            onConnectorNow -> {
                activeSample = track.interpolateAlongProjection(posX, posZ, connProj, track.connectorSamples, closed = false)
                groundY = activeSample.position.y
                val maxConnLat = track.connectorBarrierOffset - playerSpec.width * 0.52f
                if (abs(connProj.lateralOffset) > maxConnLat) {
                    val sign = if (connProj.lateralOffset > 0f) 1f else -1f
                    val clamped = activeSample.position + activeSample.right * (sign * maxConnLat)
                    posX = clamped.x
                    posZ = clamped.z
                    handleBarrierImpact(activeSample.right, sign)
                }
            }
            onExpresswayNow -> {
                activeSample = track.interpolateAlongProjection(posX, posZ, expProj, track.expresswaySamples, closed = false)
                groundY = activeSample.position.y
                val maxExpLat = track.expresswayBarrierOffset - playerSpec.width * 0.52f
                if (abs(expProj.lateralOffset) > maxExpLat) {
                    val sign = if (expProj.lateralOffset > 0f) 1f else -1f
                    val clamped = activeSample.position + activeSample.right * (sign * maxExpLat)
                    posX = clamped.x
                    posZ = clamped.z
                    handleBarrierImpact(activeSample.right, sign)
                }
            }
            else -> {
                activeSample = track.interpolateAlongProjection(posX, posZ, mainProj, track.samples, closed = true)
                groundY = activeSample.position.y
                val maxMainLat = track.barrierOffsetAt(activeSample) - playerSpec.width * 0.52f
                if (abs(mainProj.lateralOffset) > maxMainLat) {
                    val sign = if (mainProj.lateralOffset > 0f) 1f else -1f
                    if (!track.isMainBarrierOpenAt(activeSample.index, sign)) {
                        val clamped = activeSample.position + activeSample.right * (sign * maxMainLat)
                        posX = clamped.x
                        posZ = clamped.z
                        handleBarrierImpact(activeSample.right, sign)
                    }
                }
            }
        }

        currentZone = activeSample.zone
        if (currentZone != lastZone) {
            lastZone = currentZone
            if (!isOnShortcut && recentAlert == null) {
                showAlert(currentZone.displayName.uppercase(), 1.5f)
            }
        }

        // Check 3D Jump Ramps
        var onRampSlope = false
        for (ramp in track.jumpRamps) {
            val dx = posX - ramp.x
            val dz = posZ - ramp.z
            val localFwd = dx * ramp.fwdX + dz * ramp.fwdZ
            val localRight = dx * ramp.rightX + dz * ramp.rightZ
            if (abs(localRight) <= ramp.width * 0.56f &&
                localFwd >= -ramp.length * 0.52f &&
                localFwd <= ramp.length * 0.56f
            ) {
                val u = ((localFwd + ramp.length * 0.5f) / ramp.length).coerceIn(0f, 1f)
                val rampSurfaceY = ramp.y + u * ramp.height
                if (posY <= rampSurfaceY + 0.55f) {
                    if (rampSurfaceY > groundY) {
                        groundY = rampSurfaceY
                        onRampSlope = true
                    }
                    val velAlongRamp = velX * ramp.fwdX + velZ * ramp.fwdZ
                    if (velAlongRamp > 7.5f && u > 0.65f) {
                        val launchUp = velAlongRamp * (ramp.height / ramp.length) * ramp.launchBoost + 3.6f
                        if (launchUp > velY) {
                            velY = launchUp
                            showAlert("MEGA JUMP!", 1.3f)
                        }
                    }
                }
            }
        }

        // Vertical Jump & Smooth Road Slope Grounding (zero micro-bouncing on hills & bridges)
        if (velY > 0.15f || posY > groundY + 0.28f) {
            velY -= 19.5f * dt
            posY += velY * dt
            if (posY <= groundY) {
                if (velY < -9.5f) {
                    shakeIntensity = max(shakeIntensity, 0.22f)
                    pendingSparks.add(Vec3(posX, groundY + 0.15f, posZ))
                }
                posY = groundY
                velY = 0f
            }
        } else {
            posY += (groundY - posY) * (1f - exp(-28f * dt))
            velY = 0f
        }

        isAirborne = (posY - groundY) > 0.45f && !onRampSlope

        val fwdDotTrack = nFwdX * activeSample.forward.x + nFwdZ * activeSample.forward.z
        isWrongWay = fwdDotTrack < -0.35f && speedAbs > 4f

        // Smooth lap / sector progress tracking
        val mappedDist = when {
            onShortcutNow -> track.shortcutEntryDist + scProj.sample.t * (track.shortcutExitDist - track.shortcutEntryDist)
            onConnectorNow -> track.samples[track.connectorEntryMainIdx].distance +
                connProj.sample.t * (track.samples[track.connectorExitMainIdx].distance - track.samples[track.connectorEntryMainIdx].distance)
            onExpresswayNow -> track.samples[track.expresswayEntryMainIdx].distance +
                expProj.sample.t * (track.samples[track.expresswayExitMainIdx].distance - track.samples[track.expresswayEntryMainIdx].distance)
            else -> mainProj.sample.distance
        }

        var deltaDist = mappedDist - lastTrackDist
        if (deltaDist < -track.totalLength * 0.5f) {
            deltaDist += track.totalLength
            if (!raceMode.isSectorMission && totalProgressMeters > track.totalLength * 0.60f && !raceFinished) {
                val completedLapMs = currentLapTimeMs.toLong()
                if (completedLapMs > 4000L) {
                    lastLapMs = completedLapMs
                    if (bestLapMs == null || completedLapMs < bestLapMs!!) {
                        bestLapMs = completedLapMs
                        isNewRecord = true
                    }
                    onLapCompleted?.invoke(completedLapMs)
                }
                currentLapTimeMs = 0f
                if (currentLap >= raceMode.laps && raceMode != RaceMode.FREE_DRIVE) {
                    raceFinished = true
                    finishPosition = computeRank()
                    onRaceFinished?.invoke(finishPosition, raceMode.hasAi)
                } else {
                    currentLap++
                }
            }
        } else if (deltaDist > track.totalLength * 0.5f) {
            deltaDist -= track.totalLength
        }
        totalProgressMeters += deltaDist
        lastTrackDist = mappedDist

        // Sector Checkpoint Gate progression for City / Bridge / Highway / Mountain Races
        if (raceMode.isSectorMission && !raceFinished && nextCheckpointIdx in checkpoints.indices) {
            val cp = checkpoints[nextCheckpointIdx]
            val dxCp = posX - cp.x
            val dzCp = posZ - cp.z
            val alongCp = dxCp * cp.fwdX + dzCp * cp.fwdZ
            val latCp = abs(dxCp * cp.rightX + dzCp * cp.rightZ)
            val passedGate = (alongCp in -2.5f..8.0f && latCp <= cp.halfWidth + 2.5f && abs(posY - cp.y) < 5.0f) ||
                (!onShortcutNow && !onConnectorNow && !onExpresswayNow && mainProj.sample.distance >= cp.distance && abs(mainProj.sample.distance - cp.distance) < 42f)
            if (passedGate) {
                nextCheckpointIdx++
                if (nextCheckpointIdx >= checkpoints.size) {
                    raceFinished = true
                    finishPosition = computeRank()
                    val finishTimeMs = totalRaceTimeMs.toLong()
                    if (finishTimeMs > 4000L && (bestLapMs == null || finishTimeMs < bestLapMs!!)) {
                        bestLapMs = finishTimeMs
                        isNewRecord = true
                    }
                    onRaceFinished?.invoke(finishPosition, raceMode.hasAi)
                } else {
                    showAlert("CHECKPOINT $nextCheckpointIdx / ${checkpoints.size}", 1.2f)
                }
            }
        }

        val slopeHoriz = hypot(activeSample.forward.x, activeSample.forward.z).coerceAtLeast(0.01f)
        val roadSlopePitchDeg = (-atan2(activeSample.forward.y, slopeHoriz) * 180f / PI.toFloat()).coerceIn(-18f, 18f)
        val targetPitch = when {
            isAirborne -> (-velY * 1.25f).coerceIn(-22f, 16f)
            onRampSlope -> -13.5f
            else -> roadSlopePitchDeg + (-accel * 0.045f).coerceIn(-1.6f, 1.6f)
        }
        val targetRoll = if (isAirborne) {
            (-steerSmoothed * 3.5f).coerceIn(-4.5f, 4.5f)
        } else {
            (-steerSmoothed * (speedAbs / maxSpeedMs).coerceIn(0f, 1f) * 2.6f).coerceIn(-2.8f, 2.8f)
        }
        val suspAlpha = (1f - exp(-10f * dt)).coerceIn(0f, 1f)
        pitchDeg += (targetPitch - pitchDeg) * suspAlpha
        rollDeg += (targetRoll - rollDeg) * suspAlpha

        wheelSpinDeg = (wheelSpinDeg + (newForwardSpeed / 0.36f) * (180f / PI.toFloat()) * dt) % 360f
    }

    private fun handleBarrierImpact(rightVec: Vec3, sign: Float) {
        val outDot = velX * rightVec.x + velZ * rightVec.z
        if (outDot * sign > 0f) {
            val impactSpeed = outDot * sign
            // Slide smoothly along the guardrail instead of violent pinball bouncing
            velX -= rightVec.x * outDot * 1.04f
            velZ -= rightVec.z * outDot * 1.04f
            velX *= 0.90f
            velZ *= 0.90f

            if (impactSpeed > 4.2f && wallHitCooldown <= 0f) {
                val dmg = ((impactSpeed - 3.6f) * 1.15f).toInt().coerceIn(8, 28)
                applyDamage(dmg, "WALL HIT -$dmg%")
                wallHitCooldown = 0.45f
                shakeIntensity = max(shakeIntensity, (impactSpeed / 36f).coerceIn(0.08f, 0.36f))
                pendingSparks.add(Vec3(posX + rightVec.x * sign * 0.9f, posY + 0.55f, posZ + rightVec.z * sign * 0.9f))
            }
        }
    }

    private fun stepAiRacers(dt: Float) {
        for (ai in aiRacers) {
            val sample = track.interpolateAtDistance(ai.trackDistance)
            val cornerSlowdown = (1f - abs(sample.curvature) * 0.48f).coerceIn(0.62f, 1.0f)
            val maxAiMs = (ai.spec.topSpeedKmh / 3.6f) * ai.baseSpeedFactor * cornerSlowdown
            val accel = if (ai.speedMs < maxAiMs) 19f else -14f
            ai.isBraking = ai.speedMs > maxAiMs + 2.5f
            ai.speedMs = (ai.speedMs + accel * dt).coerceIn(0f, maxAiMs * 1.05f)

            ai.trackDistance = (ai.trackDistance + ai.speedMs * dt) % track.totalLength
            ai.totalProgressMeters += ai.speedMs * dt

            val nextSample = track.interpolateAtDistance(ai.trackDistance)
            val targetPos = nextSample.position + nextSample.right * ai.targetLaneOffset
            ai.x += (targetPos.x - ai.x) * (12f * dt).coerceIn(0f, 1f)
            ai.y += (targetPos.y - ai.y) * (14f * dt).coerceIn(0f, 1f)
            ai.z += (targetPos.z - ai.z) * (12f * dt).coerceIn(0f, 1f)

            val desiredHeading = atan2(nextSample.forward.x, nextSample.forward.z)
            val hDiff = normalizeAngle(desiredHeading - ai.headingRad)
            ai.headingRad += hDiff * (8f * dt).coerceIn(0f, 1f)
            ai.wheelSteerDeg = (hDiff * 40f).coerceIn(-22f, 22f)
            ai.rollDeg = (-hDiff * 6f).coerceIn(-3.5f, 3.5f)
            ai.wheelSpinDeg = (ai.wheelSpinDeg + (ai.speedMs / 0.36f) * (180f / PI.toFloat()) * dt) % 360f
        }
    }

    private fun stepTrafficVehicles(dt: Float) {
        for (i in trafficVehicles.indices) {
            val tv = trafficVehicles[i]
            // Gentle following distance check against slower vehicles ahead in same traffic band
            var targetSpeed = tv.cruiseSpeedMs
            tv.isBraking = false
            for (j in trafficVehicles.indices) {
                if (i == j) continue
                val other = trafficVehicles[j]
                if (abs(other.laneOffset - tv.laneOffset) < 2.2f) {
                    var gap = other.trackDistance - tv.trackDistance
                    if (gap < 0f) gap += track.totalLength
                    if (gap in 1f..22f && other.speedMs < targetSpeed) {
                        targetSpeed = other.speedMs * 0.92f
                        tv.isBraking = true
                    }
                }
            }
            tv.speedMs += (targetSpeed - tv.speedMs) * (2.5f * dt).coerceIn(0f, 1f)
            tv.trackDistance = (tv.trackDistance + tv.speedMs * dt) % track.totalLength

            val sample = track.interpolateAtDistance(tv.trackDistance)
            val clampedLane = tv.laneOffset.coerceAtMost(sample.halfWidth - 1.6f)
            val targetPos = sample.position + sample.right * clampedLane
            tv.x += (targetPos.x - tv.x) * (10f * dt).coerceIn(0f, 1f)
            tv.y += (targetPos.y - tv.y) * (12f * dt).coerceIn(0f, 1f)
            tv.z += (targetPos.z - tv.z) * (10f * dt).coerceIn(0f, 1f)

            val desiredHeading = atan2(sample.forward.x, sample.forward.z)
            val hDiff = normalizeAngle(desiredHeading - tv.headingRad)
            tv.headingRad += hDiff * (7f * dt).coerceIn(0f, 1f)
            tv.rollDeg = (-hDiff * 4f).coerceIn(-2.5f, 2.5f)
        }
    }

    private fun resolveCarCollisions() {
        val radius = 2.45f
        for (ai in aiRacers) {
            if (abs(posY - ai.y) > 1.8f) continue
            val dx = posX - ai.x
            val dz = posZ - ai.z
            val distSq = dx * dx + dz * dz
            if (distSq < radius * radius && distSq > 1e-4f) {
                val dist = sqrt(distSq)
                val nx = dx / dist
                val nz = dz / dist
                val overlap = radius - dist
                posX += nx * overlap * 0.65f
                posZ += nz * overlap * 0.65f
                ai.x -= nx * overlap * 0.35f
                ai.z -= nz * overlap * 0.35f

                val relDot = velX * nx + velZ * nz
                if (relDot < 0f) {
                    val impact = abs(relDot)
                    velX -= nx * relDot * 1.15f
                    velZ -= nz * relDot * 1.15f
                    velX *= 0.92f
                    velZ *= 0.92f

                    // Mild car-to-car scrape damage ("jyada nuksan na ho")
                    if (impact > 2.5f && carHitCooldown <= 0f) {
                        val dmg = ((impact - 2.0f) * 0.30f).toInt().coerceIn(2, 6)
                        applyDamage(dmg, "CAR BUMP -$dmg%")
                        carHitCooldown = 0.65f
                        shakeIntensity = max(shakeIntensity, 0.12f)
                        pendingSparks.add(Vec3((posX + ai.x) * 0.5f, posY + 0.6f, (posZ + ai.z) * 0.5f))
                    }
                }
            }
        }

        // Solid Traffic Vehicle Collisions (Sedan, Bus, Truck)
        for (tv in trafficVehicles) {
            if (abs(posY - tv.y) > 2.2f) continue
            val dx = posX - tv.x
            val dz = posZ - tv.z
            val tRadius = when (tv.type) {
                TrafficVehicleType.SEDAN -> 2.35f
                TrafficVehicleType.BUS, TrafficVehicleType.TRUCK -> 3.35f
            }
            val distSq = dx * dx + dz * dz
            if (distSq < tRadius * tRadius && distSq > 1e-4f) {
                val dist = sqrt(distSq)
                val nx = dx / dist
                val nz = dz / dist
                val overlap = tRadius - dist
                posX += nx * overlap * 0.85f
                posZ += nz * overlap * 0.85f

                val relDot = velX * nx + velZ * nz
                if (relDot < 0f) {
                    val impact = abs(relDot)
                    velX -= nx * relDot * 1.06f
                    velZ -= nz * relDot * 1.06f
                    velX *= 0.86f
                    velZ *= 0.86f

                    if (impact > 3.0f && carHitCooldown <= 0f) {
                        val dmg = ((impact - 2.2f) * 0.34f).toInt().coerceIn(3, 8)
                        applyDamage(dmg, "TRAFFIC HIT -$dmg%")
                        carHitCooldown = 0.65f
                        shakeIntensity = max(shakeIntensity, 0.16f)
                        pendingSparks.add(Vec3((posX + tv.x) * 0.5f, posY + 0.7f, (posZ + tv.z) * 0.5f))
                    }
                }
            }
        }
    }

    private fun computeRank(): Int {
        var rank = 1
        for (ai in aiRacers) {
            if (ai.totalProgressMeters > totalProgressMeters) {
                rank++
            }
        }
        return rank
    }

    private fun computeGearAndRpm(
        speedMs: Float,
        maxMs: Float,
        signedForward: Float,
        canDrive: Boolean,
        throttle: Float,
    ): Pair<String, Float> {
        if (signedForward < -0.8f) {
            val revRpm = (0.25f + (abs(signedForward) / 15f) * 0.65f).coerceIn(0.2f, 0.95f)
            return "R" to revRpm
        }
        if (speedMs < 0.8f) {
            val idle = if (!canDrive && throttle > 0.1f) 0.65f else 0.16f
            return "1" to idle
        }
        val ratio = (speedMs / maxMs).coerceIn(0f, 1.15f)
        val gearThresholds = floatArrayOf(0.18f, 0.34f, 0.52f, 0.70f, 0.86f, 1.25f)
        var gearIdx = 0
        while (gearIdx < gearThresholds.lastIndex && ratio > gearThresholds[gearIdx]) {
            gearIdx++
        }
        val low = if (gearIdx == 0) 0f else gearThresholds[gearIdx - 1] * 0.82f
        val high = gearThresholds[gearIdx]
        val rpm = ((ratio - low) / max(0.05f, high - low)).coerceIn(0.24f, 0.98f)
        return (gearIdx + 1).toString() to rpm
    }

    fun getPlayerPose(): CarPose = CarPose(
        x = posX,
        y = posY,
        z = posZ,
        headingRad = headingRad,
        pitchDeg = pitchDeg,
        rollDeg = rollDeg,
        wheelSteerDeg = -steerSmoothed * 26f,
        wheelSpinDeg = wheelSpinDeg,
        isBraking = isBrakingVisual,
        isNitroActive = isNitroActive,
        isExploded = isExploded,
        isOnFire = isOnFire,
        paint = playerPaint,
        spec = playerSpec,
        refit = playerRefit,
    )

    fun getAiPoses(): List<CarPose> = aiRacers.map { ai ->
        CarPose(
            x = ai.x,
            y = ai.y,
            z = ai.z,
            headingRad = ai.headingRad,
            pitchDeg = 0f,
            rollDeg = ai.rollDeg,
            wheelSteerDeg = ai.wheelSteerDeg,
            wheelSpinDeg = ai.wheelSpinDeg,
            isBraking = ai.isBraking,
            isNitroActive = false,
            isExploded = false,
            isOnFire = false,
            paint = ai.paint,
            spec = ai.spec,
        )
    }

    fun getTrafficPoses(): List<TrafficPose> = trafficVehicles.map { tv ->
        TrafficPose(
            x = tv.x,
            y = tv.y,
            z = tv.z,
            headingRad = tv.headingRad,
            rollDeg = tv.rollDeg,
            type = tv.type,
            paint = tv.paint,
            isBraking = tv.isBraking,
        )
    }

    fun getCurrentSpeedMs(): Float = sqrt(velX * velX + velZ * velZ)

    private fun normalizeAngle(angle: Float): Float {
        var a = angle
        while (a > PI) a -= (2.0 * PI).toFloat()
        while (a < -PI) a += (2.0 * PI).toFloat()
        return a
    }
}
