package com.example.game

import com.example.model.CarClassId
import com.example.model.CarPaint
import com.example.model.CarRefit
import com.example.model.CarSpec
import com.example.model.ControlInputs
import com.example.model.RaceMode
import com.example.model.TelemetryState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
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
    var velY = 0f
        private set
    var velZ = 0f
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
    var shakeIntensity = 0f
        private set
    @Volatile var wetGripFactor = 1.0f

    private var wallHitCooldown = 0f
    private var carHitCooldown = 0f
    private var alertTimer = 0f
    private var recentAlert: String? = null
    private var wasOnShortcut = false

    val bombs: MutableList<TrackBombState> = track.bombSpawns.map { TrackBombState(it) }.toMutableList()
    private val pendingExplosions = mutableListOf<Vec3>()
    private val pendingSparks = mutableListOf<Vec3>()

    // Race progress state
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

    val aiRacers = mutableListOf<AiRacer>()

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

        val startDist = track.totalLength - 8f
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
        shakeIntensity = 0f
        wallHitCooldown = 0f
        carHitCooldown = 0f
        alertTimer = 0f
        recentAlert = null
        pendingExplosions.clear()
        pendingSparks.clear()
        for (b in bombs) b.respawnTimer = 0f

        trackHintIdx = startSample.index
        lastTrackDist = startSample.distance
        totalProgressMeters = -8f
        currentLap = 1
        currentLapTimeMs = 0f
        totalRaceTimeMs = 0f
        countdownTimer = if (mode == RaceMode.FREE_DRIVE) -1f else 3.4f
        raceFinished = false
        finishPosition = 1
        isWrongWay = false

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
                val d = (track.totalLength - 2f + idx * 7.5f) % track.totalLength
                val s = track.interpolateAtDistance(d)
                val p = s.position + s.right * laneAndPace.first
                val ai = AiRacer(
                    spec = CarSpec.byId(carId),
                    paint = rPaint,
                    trackDistance = d,
                    targetLaneOffset = laneAndPace.first,
                    baseSpeedFactor = laneAndPace.second.coerceIn(0.68f, 1.08f),
                ).apply {
                    x = p.x
                    y = p.y
                    z = p.z
                    headingRad = atan2(s.forward.x, s.forward.z)
                    totalProgressMeters = if (d > track.totalLength * 0.5f) d - track.totalLength else d
                }
                aiRacers.add(ai)
            }
        }
    }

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
        wallHitCooldown = 0.5f
        carHitCooldown = 0.5f
        showAlert("CAR REPAIRED 100%", 1.6f)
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
        if (shakeIntensity > 0f) shakeIntensity = (shakeIntensity - dt * 2.8f).coerceAtLeast(0f)
        if (alertTimer > 0f) {
            alertTimer -= dt
            if (alertTimer <= 0f) recentAlert = null
        }

        for (bomb in bombs) {
            if (bomb.respawnTimer > 0f) {
                bomb.respawnTimer = (bomb.respawnTimer - dt).coerceAtLeast(0f)
            }
        }

        val canDrive = countdownTimer <= 0.0f && !raceFinished && !isExploded
        val subSteps = 2
        val subDt = dt / subSteps

        for (step in 0 until subSteps) {
            stepPlayer(subDt, if (canDrive) inputs else ControlInputs())
            if (canDrive || countdownTimer <= 0.0f) {
                stepAiRacers(subDt)
                if (!isExploded) {
                    resolveCarCollisions()
                    checkBombCollisions()
                }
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
            isWrongWay = isWrongWay && !isExploded,
            countdownValue = cdVal,
            raceFinished = raceFinished,
            finishPosition = finishPosition,
            isNewRecord = isNewRecord,
            playerNormX = playerPosMap.first,
            playerNormZ = playerPosMap.second,
            playerHeadingRad = headingRad,
            rivalMapDots = rivalDots,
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

        // Smooth steering input interpolation
        val targetSteer = inputs.steer.coerceIn(-1f, 1f)
        val steerResponse = if (abs(targetSteer) > abs(steerSmoothed)) 9.5f else 12.0f
        steerSmoothed += (targetSteer - steerSmoothed) * (steerResponse * dt).coerceIn(0f, 1f)

        val speedAbs = abs(forwardSpeed)
        val maxSpeedMs = playerSpec.topSpeedKmh / 3.6f
        val speedRatio = (speedAbs / maxSpeedMs).coerceIn(0f, 1.2f)
        val steerAuthority = (1.0f - speedRatio * 0.42f).coerceIn(0.45f, 1.0f)

        // Nitro boost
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
        val preOnShortcut = scProjPre.distanceSquared < (track.shortcutBarrierOffset + 1.2f) * (track.shortcutBarrierOffset + 1.2f) &&
            scProjPre.sample.t in 0.06f..0.94f

        val offRoad = if (preOnShortcut) {
            abs(scProjPre.lateralOffset) > track.shortcutHalfWidth + 0.6f
        } else {
            abs(mainProjPre.lateralOffset) > track.roadHalfWidth + 0.6f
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

        // Turning rate (reduced control authority while airborne)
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
            isSlide -> (3.2f + playerSpec.driftControl * 1.4f) * wetGripFactor
            else -> (9.5f + playerSpec.handling * 3.5f) * wetGripFactor
        }
        val dampedLateral = lateralSpeed * (1f - (lateralGrip * dt).coerceIn(0f, 0.95f))
        isDrifting = isSlide || (!isAirborne && abs(lateralSpeed) > 3.8f && speedAbs > 13f)

        velX = nFwdX * newForwardSpeed + nRightX * dampedLateral
        velZ = nFwdZ * newForwardSpeed + nRightZ * dampedLateral

        posX += velX * dt
        posZ += velZ * dt

        // Road & Shortcut Corridor Projection
        val mainProj = track.projectPoint(posX, posZ, mainProjPre.sample.index)
        val scProj = track.projectShortcut(posX, posZ)
        val onShortcutNow = scProj.distanceSquared < (track.shortcutBarrierOffset + 1.2f) * (track.shortcutBarrierOffset + 1.2f) &&
            scProj.sample.t in 0.06f..0.94f

        isOnShortcut = onShortcutNow
        if (onShortcutNow && !wasOnShortcut) {
            showAlert("EXPRESS SHORTCUT!", 1.5f)
        }
        wasOnShortcut = onShortcutNow

        trackHintIdx = mainProj.sample.index
        var groundY: Float
        var activeSample: TrackSample

        if (onShortcutNow) {
            activeSample = scProj.sample
            groundY = activeSample.position.y
            val maxScLat = track.shortcutBarrierOffset - playerSpec.width * 0.52f
            if (abs(scProj.lateralOffset) > maxScLat) {
                val sign = if (scProj.lateralOffset > 0f) 1f else -1f
                val clamped = activeSample.position + activeSample.right * (sign * maxScLat)
                posX = clamped.x
                posZ = clamped.z
                handleBarrierImpact(activeSample.right, sign)
            }
        } else {
            activeSample = mainProj.sample
            groundY = activeSample.position.y
            val maxMainLat = track.barrierOffset - playerSpec.width * 0.52f
            if (abs(mainProj.lateralOffset) > maxMainLat) {
                val sign = if (mainProj.lateralOffset > 0f) 1f else -1f
                // Do not block car when entering/exiting the shortcut junction!
                if (!track.isMainBarrierOpenAt(activeSample.index, sign)) {
                    val clamped = activeSample.position + activeSample.right * (sign * maxMainLat)
                    posX = clamped.x
                    posZ = clamped.z
                    handleBarrierImpact(activeSample.right, sign)
                }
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

        // Vertical Jump & Gravity Physics
        if (posY > groundY + 0.03f || velY > 0.08f) {
            velY -= 19.5f * dt
            posY += velY * dt
            if (posY <= groundY) {
                if (velY < -8.0f) {
                    shakeIntensity = max(shakeIntensity, 0.45f)
                    pendingSparks.add(Vec3(posX, groundY + 0.15f, posZ))
                }
                posY = groundY
                velY = 0f
            }
        } else {
            posY += (groundY - posY) * (20f * dt).coerceIn(0f, 1f)
            velY = 0f
        }

        isAirborne = (posY - groundY) > 0.45f && !onRampSlope

        // Wrong-way check
        val fwdDotTrack = nFwdX * activeSample.forward.x + nFwdZ * activeSample.forward.z
        isWrongWay = fwdDotTrack < -0.35f && speedAbs > 4f

        // Smooth lap progress (maps shortcut progress seamlessly across main circuit)
        val mappedDist = if (onShortcutNow) {
            track.shortcutEntryDist + scProj.sample.t * (track.shortcutExitDist - track.shortcutEntryDist)
        } else {
            mainProj.sample.distance
        }

        var deltaDist = mappedDist - lastTrackDist
        if (deltaDist < -track.totalLength * 0.5f) {
            deltaDist += track.totalLength
            if (totalProgressMeters > track.totalLength * 0.60f && !raceFinished) {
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

        // Visual pitch & roll (including mid-air & ramp incline pitch!)
        val targetPitch = when {
            isAirborne -> (-velY * 1.45f).coerceIn(-24f, 18f)
            onRampSlope -> -13.5f
            else -> (-accel * 0.09f).coerceIn(-3.2f, 3.2f)
        }
        val targetRoll = if (isAirborne) {
            (-steerSmoothed * 6f).coerceIn(-7f, 7f)
        } else {
            (-steerSmoothed * (speedAbs / maxSpeedMs).coerceIn(0f, 1f) * 4.5f).coerceIn(-4.8f, 4.8f)
        }
        pitchDeg += (targetPitch - pitchDeg) * (10f * dt).coerceIn(0f, 1f)
        rollDeg += (targetRoll - rollDeg) * (9f * dt).coerceIn(0f, 1f)

        wheelSpinDeg = (wheelSpinDeg + (newForwardSpeed / 0.36f) * (180f / PI.toFloat()) * dt) % 360f
    }

    private fun handleBarrierImpact(rightVec: Vec3, sign: Float) {
        val outDot = velX * rightVec.x + velZ * rightVec.z
        if (outDot * sign > 0f) {
            val impactSpeed = outDot * sign
            velX -= rightVec.x * outDot * 1.25f
            velZ -= rightVec.z * outDot * 1.25f
            velX *= 0.86f
            velZ *= 0.86f

            if (impactSpeed > 4.2f && wallHitCooldown <= 0f) {
                val dmg = ((impactSpeed - 3.6f) * 1.15f).toInt().coerceIn(8, 28)
                applyDamage(dmg, "WALL HIT -$dmg%")
                wallHitCooldown = 0.45f
                shakeIntensity = max(shakeIntensity, (impactSpeed / 28f).coerceIn(0.25f, 0.85f))
                pendingSparks.add(Vec3(posX + rightVec.x * sign * 0.9f, posY + 0.55f, posZ + rightVec.z * sign * 0.9f))
            }
        }
    }

    private fun checkBombCollisions() {
        for (bomb in bombs) {
            if (bomb.respawnTimer > 0f) continue
            val dx = posX - bomb.spawn.x
            val dz = posZ - bomb.spawn.z
            val dy = abs(posY - bomb.spawn.y)
            if (dx * dx + dz * dz < 2.35f * 2.35f && dy < 1.8f) {
                bomb.respawnTimer = 14f
                velY = max(velY, 6.8f)
                velX *= 0.58f
                velZ *= 0.58f
                shakeIntensity = 1.05f
                pendingExplosions.add(Vec3(bomb.spawn.x, bomb.spawn.y + 0.5f, bomb.spawn.z))
                applyDamage(20, "BOMB BLAST -20%!")
                break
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
                        shakeIntensity = max(shakeIntensity, 0.22f)
                        pendingSparks.add(Vec3((posX + ai.x) * 0.5f, posY + 0.6f, (posZ + ai.z) * 0.5f))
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

    fun getCurrentSpeedMs(): Float = sqrt(velX * velX + velZ * velZ)

    private fun normalizeAngle(angle: Float): Float {
        var a = angle
        while (a > PI) a -= (2.0 * PI).toFloat()
        while (a < -PI) a += (2.0 * PI).toFloat()
        return a
    }
}
