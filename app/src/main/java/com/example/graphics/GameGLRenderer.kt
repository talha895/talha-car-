package com.example.graphics

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.CarPhysicsEngine
import com.example.game.CarPose
import com.example.game.CheckpointGate
import com.example.game.TrackSpline
import com.example.game.TrafficPose
import com.example.game.Vec3
import com.example.model.CameraMode
import com.example.model.CarClassId
import com.example.model.CarPaint
import com.example.model.CarRefit
import com.example.model.CarSpec
import com.example.model.ControlInputs
import com.example.model.ExhaustStyle
import com.example.model.LiveryStyle
import com.example.model.RaceMode
import com.example.model.SpoilerStyle
import com.example.model.TelemetryState
import com.example.model.TrafficVehicleType
import com.example.model.WeatherEnvironment
import com.example.model.WheelStyle
import com.example.model.WorldZone
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class GameGLRenderer(
    val track: TrackSpline,
    val physics: CarPhysicsEngine,
    private val soundManager: EngineSoundManager,
    private val onTelemetryUpdate: (TelemetryState) -> Unit,
) : GLSurfaceView.Renderer {

    @Volatile var isGarageMode: Boolean = true
    @Volatile var isPaused: Boolean = false
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE
    @Volatile var previewCarId: CarClassId = CarClassId.VELOCE_GT
    @Volatile var previewPaint: CarPaint = CarPaint.CRIMSON
    @Volatile var previewRefit: CarRefit = CarRefit()
    @Volatile var environment: WeatherEnvironment = WeatherEnvironment.ALPINE_DAY
    @Volatile var autoDayNightCycle: Boolean = false
    @Volatile var controlInputs: ControlInputs = ControlInputs()

    @Volatile private var pendingReset: ResetRequest? = null
    @Volatile private var pendingTeleportSample: Int? = null
    @Volatile private var garageTurntableAngle = 35f
    @Volatile private var manualSpinVelocity = 0f

    private data class ResetRequest(
        val spec: CarSpec,
        val paint: CarPaint,
        val mode: RaceMode,
        val savedBestMs: Long?,
        val refit: CarRefit,
        val aiPaceScale: Float,
        val isPvpDuel: Boolean,
    )

    private lateinit var surfaceShader: GlShader
    private var roadShader: GlShader? = null
    private var waterShader: GlShader? = null
    private var skyShader: GlShader? = null
    private lateinit var particleShader: GlShader
    private var weatherShader: GlShader? = null

    private val carMeshes = HashMap<CarClassId, SurfaceMesh>()
    private val spoilerMeshes = HashMap<Pair<CarClassId, SpoilerStyle>, SurfaceMesh>()
    private val exhaustMeshes = HashMap<Pair<CarClassId, ExhaustStyle>, SurfaceMesh>()
    private val liveryMeshes = HashMap<Pair<CarClassId, LiveryStyle>, SurfaceMesh>()
    private val wheelMeshes = HashMap<WheelStyle, SurfaceMesh>()
    private val trafficMeshes = HashMap<TrafficVehicleType, SurfaceMesh>()
    private var checkpointGateMesh: SurfaceMesh? = null
    private var finishGateMesh: SurfaceMesh? = null
    private var roadMesh: RoadMesh? = null
    private var shortcutRoadMesh: RoadMesh? = null
    private var connectorRoadMesh: RoadMesh? = null
    private var waterMesh: WaterMesh? = null
    private var bombMesh: SurfaceMesh? = null
    private var propsMesh: SurfaceMesh? = null
    private lateinit var showroomFloorMesh: SurfaceMesh
    private var skyMesh: SkyMesh? = null
    private var builtEnvForProps: WeatherEnvironment? = null
    private var garageFramesRendered = 0
    private var prewarmStep = 0

    // Background-built CPU vertex buffers so GLThread never stalls generating open-world geometry
    @Volatile private var cpuSkyData: FloatArray? = null
    @Volatile private var cpuRoadData: FloatArray? = null
    @Volatile private var cpuShortcutData: FloatArray? = null
    @Volatile private var cpuConnectorData: FloatArray? = null
    @Volatile private var cpuWaterData: FloatArray? = null
    @Volatile private var cpuPropsData: Pair<WeatherEnvironment, FloatArray>? = null
    private val cpuCarData = java.util.concurrent.ConcurrentHashMap<CarClassId, FloatArray>()
    @Volatile private var cpuPrebuildStarted = false

    private val particles = ParticleSystem()
    private val weatherEffects = WeatherEffectsRenderer()

    // Dynamic lighting arrays (blended for Day/Night Cycle & Lightning flashes)
    private val effZenith = FloatArray(3)
    private val effHorizon = FloatArray(3)
    private val effSunColor = FloatArray(3)
    private val effSunDir = FloatArray(3)
    private val effAmbientSky = FloatArray(3)
    private val effAmbientGround = FloatArray(3)
    private val effFogColor = FloatArray(3)
    private var effHeadlightIntensity = 0.2f
    private var effCloudStrength = 0.65f
    private var effStarStrength = 0f

    private val flashedZenith = FloatArray(3)
    private val flashedHorizon = FloatArray(3)
    private val flashedSunColor = FloatArray(3)
    private val flashedAmbientSky = FloatArray(3)
    private val flashedFogColor = FloatArray(3)

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val wheelMatrix = FloatArray(16)

    private var screenWidth = 1
    private var screenHeight = 1
    private var lastFrameNs = 0L
    private var telemetryEmitAccum = 0f
    private var animClockSec = 0f
    private var dayTimeNorm = 0.28f // Starts in bright morning-noon daylight when auto-cycle starts

    // Smooth camera state
    private var camPos = Vec3(0f, 3f, 8f)
    private var camLook = Vec3(0f, 1f, 0f)
    private var camHeadingRad = PI.toFloat()
    private var camGroundY = 0f
    private var currentFov = 58f
    private var cameraInitialized = false

    fun rotateGarageBy(deltaDeg: Float) {
        garageTurntableAngle = (garageTurntableAngle + deltaDeg) % 360f
        manualSpinVelocity = deltaDeg * 14f
    }

    fun requestRaceStart(
        spec: CarSpec,
        paint: CarPaint,
        mode: RaceMode,
        savedBestMs: Long?,
        refit: CarRefit = CarRefit(),
        aiPaceScale: Float = 1.0f,
        isPvpDuel: Boolean = false,
    ) {
        pendingReset = ResetRequest(spec, paint, mode, savedBestMs, refit, aiPaceScale, isPvpDuel)
        isGarageMode = false
        isPaused = false
        cameraInitialized = false
        particles.clear()
        weatherEffects.reset()
    }

    fun requestTeleportToSample(sampleIdx: Int) {
        pendingTeleportSample = sampleIdx
        isGarageMode = false
        isPaused = false
        cameraInitialized = false
        particles.clear()
    }

    fun returnToGarage() {
        isGarageMode = true
        isPaused = false
        pendingTeleportSample = null
        particles.clear()
        weatherEffects.reset()
        soundManager.updateTelemetry(0.14f, drifting = false, nitro = false)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.04f, 0.05f, 0.08f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        // Reset cached handles on EGL context (re)creation
        carMeshes.clear()
        spoilerMeshes.clear()
        exhaustMeshes.clear()
        liveryMeshes.clear()
        wheelMeshes.clear()
        trafficMeshes.clear()
        roadShader = null
        waterShader = null
        skyShader = null
        weatherShader = null
        checkpointGateMesh = null
        finishGateMesh = null
        roadMesh = null
        shortcutRoadMesh = null
        connectorRoadMesh = null
        waterMesh = null
        bombMesh = null
        propsMesh = null
        skyMesh = null
        builtEnvForProps = null
        garageFramesRendered = 0
        prewarmStep = 0

        // Compile & build ONLY the lightweight assets needed for the initial Garage frame (< 25ms)
        surfaceShader = GlShader(ShaderSources.SURFACE_VERTEX, ShaderSources.SURFACE_FRAGMENT)
        particleShader = GlShader(ShaderSources.PARTICLE_VERTEX, ShaderSources.PARTICLE_FRAGMENT)
        showroomFloorMesh = MeshBuilder.buildShowroomFloorMesh()

        val initialSpec = CarSpec.byId(previewCarId)
        val initialRefit = previewRefit
        getOrBuildCarMesh(initialSpec)
        getOrBuildSpoilerMesh(initialSpec, initialRefit.spoiler)
        getOrBuildExhaustMesh(initialSpec, initialRefit.exhaust)
        if (initialRefit.livery != LiveryStyle.SOLID_GLOSS) {
            getOrBuildLiveryMesh(initialSpec, initialRefit.livery)
        }
        getOrBuildWheelMesh(initialRefit.wheels)

        startBackgroundCpuPrebuild(environment)
        lastFrameNs = System.nanoTime()
    }

    private fun startBackgroundCpuPrebuild(env: WeatherEnvironment) {
        if (cpuPrebuildStarted) return
        cpuPrebuildStarted = true
        Thread(
            {
                runCatching {
                    // Brief pause so initial UI frame & WMS SurfaceSyncGroup finish cleanly first
                    Thread.sleep(350)
                    if (cpuSkyData == null) cpuSkyData = MeshBuilder.buildSkyDomeData()
                    if (cpuRoadData == null) cpuRoadData = MeshBuilder.buildTrackRoadData(track)
                    if (cpuShortcutData == null) cpuShortcutData = MeshBuilder.buildShortcutRoadData(track)
                    if (cpuConnectorData == null) cpuConnectorData = MeshBuilder.buildConnectorRoadData(track)
                    if (cpuWaterData == null) cpuWaterData = MeshBuilder.buildWaterData(track)
                    if (cpuPropsData?.first != env) {
                        cpuPropsData = env to MeshBuilder.buildTrackPropsData(track, env.terrainGrass)
                    }
                    CarSpec.ALL.forEach { spec ->
                        cpuCarData.putIfAbsent(spec.id, MeshBuilder.buildCarBodyData(spec))
                    }
                }
            },
            "ApexMeshPrebuilder",
        ).apply {
            isDaemon = true
            priority = Thread.MIN_PRIORITY + 1
            start()
        }
    }

    private fun getOrBuildCarMesh(spec: CarSpec): SurfaceMesh =
        carMeshes.getOrPut(spec.id) {
            cpuCarData[spec.id]?.let { SurfaceMesh(it) } ?: MeshBuilder.buildCarBodyMesh(spec)
        }

    private fun getOrBuildSpoilerMesh(spec: CarSpec, style: SpoilerStyle): SurfaceMesh =
        spoilerMeshes.getOrPut(spec.id to style) { MeshBuilder.buildSpoilerMesh(spec, style) }

    private fun getOrBuildExhaustMesh(spec: CarSpec, style: ExhaustStyle): SurfaceMesh =
        exhaustMeshes.getOrPut(spec.id to style) { MeshBuilder.buildExhaustMesh(spec, style) }

    private fun getOrBuildLiveryMesh(spec: CarSpec, style: LiveryStyle): SurfaceMesh =
        liveryMeshes.getOrPut(spec.id to style) { MeshBuilder.buildLiveryOverlayMesh(spec, style) }

    private fun getOrBuildWheelMesh(style: WheelStyle): SurfaceMesh =
        wheelMeshes.getOrPut(style) { MeshBuilder.buildWheelMesh(style) }

    private fun getOrBuildTrafficMesh(type: TrafficVehicleType): SurfaceMesh =
        trafficMeshes.getOrPut(type) { MeshBuilder.buildTrafficVehicleMesh(type) }

    private fun prewarmNextRaceAsset(env: WeatherEnvironment) {
        when (prewarmStep) {
            0 -> if (skyShader == null) skyShader = GlShader(ShaderSources.SKY_VERTEX, ShaderSources.SKY_FRAGMENT)
            1 -> if (skyMesh == null) {
                skyMesh = cpuSkyData?.let { SkyMesh(it) } ?: MeshBuilder.buildSkyDomeMesh()
            }
            2 -> if (roadShader == null) roadShader = GlShader(ShaderSources.ROAD_VERTEX, ShaderSources.ROAD_FRAGMENT)
            3 -> if (waterShader == null) waterShader = GlShader(ShaderSources.WATER_VERTEX, ShaderSources.WATER_FRAGMENT)
            4 -> if (weatherShader == null) weatherShader = GlShader(ShaderSources.WEATHER_VERTEX, ShaderSources.WEATHER_FRAGMENT)
            5 -> if (roadMesh == null) {
                roadMesh = cpuRoadData?.let { RoadMesh(it) } ?: MeshBuilder.buildTrackRoadMesh(track)
            }
            6 -> {
                if (shortcutRoadMesh == null) {
                    shortcutRoadMesh = cpuShortcutData?.let { RoadMesh(it) } ?: MeshBuilder.buildShortcutRoadMesh(track)
                }
                if (connectorRoadMesh == null) {
                    connectorRoadMesh = cpuConnectorData?.let { RoadMesh(it) } ?: MeshBuilder.buildConnectorRoadMesh(track)
                }
            }
            7 -> {
                if (waterMesh == null) {
                    waterMesh = cpuWaterData?.let { WaterMesh(it) } ?: MeshBuilder.buildWaterMesh(track)
                }
                if (bombMesh == null) bombMesh = MeshBuilder.buildBombMesh()
            }
            8 -> {
                if (checkpointGateMesh == null) checkpointGateMesh = MeshBuilder.buildCheckpointGateMesh(isFinish = false)
                if (finishGateMesh == null) finishGateMesh = MeshBuilder.buildCheckpointGateMesh(isFinish = true)
            }
            9 -> TrafficVehicleType.entries.forEach { getOrBuildTrafficMesh(it) }
            10 -> {
                if (propsMesh == null || builtEnvForProps != env) {
                    val cached = cpuPropsData
                    val data = if (cached != null && cached.first == env) {
                        cached.second
                    } else {
                        MeshBuilder.buildTrackPropsData(track, env.terrainGrass)
                    }
                    propsMesh?.release()
                    propsMesh = SurfaceMesh(data)
                    builtEnvForProps = env
                }
            }
            11 -> CarSpec.ALL.forEach { getOrBuildCarMesh(it) }
            else -> return
        }
        prewarmStep++
    }

    private fun ensureAllRaceAssetsLoaded(env: WeatherEnvironment) {
        if (skyShader == null) skyShader = GlShader(ShaderSources.SKY_VERTEX, ShaderSources.SKY_FRAGMENT)
        if (skyMesh == null) {
            skyMesh = cpuSkyData?.let { SkyMesh(it) } ?: MeshBuilder.buildSkyDomeMesh()
        }
        if (roadShader == null) roadShader = GlShader(ShaderSources.ROAD_VERTEX, ShaderSources.ROAD_FRAGMENT)
        if (waterShader == null) waterShader = GlShader(ShaderSources.WATER_VERTEX, ShaderSources.WATER_FRAGMENT)
        if (weatherShader == null) weatherShader = GlShader(ShaderSources.WEATHER_VERTEX, ShaderSources.WEATHER_FRAGMENT)
        if (roadMesh == null) {
            roadMesh = cpuRoadData?.let { RoadMesh(it) } ?: MeshBuilder.buildTrackRoadMesh(track)
        }
        if (shortcutRoadMesh == null) {
            shortcutRoadMesh = cpuShortcutData?.let { RoadMesh(it) } ?: MeshBuilder.buildShortcutRoadMesh(track)
        }
        if (connectorRoadMesh == null) {
            connectorRoadMesh = cpuConnectorData?.let { RoadMesh(it) } ?: MeshBuilder.buildConnectorRoadMesh(track)
        }
        if (waterMesh == null) {
            waterMesh = cpuWaterData?.let { WaterMesh(it) } ?: MeshBuilder.buildWaterMesh(track)
        }
        if (bombMesh == null) bombMesh = MeshBuilder.buildBombMesh()
        if (checkpointGateMesh == null) checkpointGateMesh = MeshBuilder.buildCheckpointGateMesh(isFinish = false)
        if (finishGateMesh == null) finishGateMesh = MeshBuilder.buildCheckpointGateMesh(isFinish = true)
        if (propsMesh == null || builtEnvForProps != env) {
            val cached = cpuPropsData
            val data = if (cached != null && cached.first == env) {
                cached.second
            } else {
                MeshBuilder.buildTrackPropsData(track, env.terrainGrass)
            }
            propsMesh?.release()
            propsMesh = SurfaceMesh(data)
            builtEnvForProps = env
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenWidth = width.coerceAtLeast(1)
        screenHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, screenWidth, screenHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.033f)
        lastFrameNs = nowNs
        animClockSec += dt

        val env = environment
        if (!isGarageMode && builtEnvForProps != env) {
            propsMesh?.release()
            propsMesh = MeshBuilder.buildTrackPropsMesh(track, env.terrainGrass)
            builtEnvForProps = env
        }

        pendingReset?.let { req ->
            physics.resetSession(
                spec = req.spec,
                paint = req.paint,
                mode = req.mode,
                savedBestLapMs = req.savedBestMs,
                refit = req.refit,
                aiPaceScale = req.aiPaceScale,
                isPvpDuel = req.isPvpDuel,
            )
            pendingReset = null
        }

        pendingTeleportSample?.let { sampleIdx ->
            physics.teleportToSample(sampleIdx)
            cameraInitialized = false
            pendingTeleportSample = null
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        if (isGarageMode) {
            renderGarageTurntable(dt)
        } else {
            renderRaceWorld(dt, env)
        }
    }

    private fun renderGarageTurntable(dt: Float) {
        garageTurntableAngle = (garageTurntableAngle + dt * 16f + manualSpinVelocity * dt) % 360f
        manualSpinVelocity *= (1f - (dt * 4.5f).coerceIn(0f, 1f))
        val spec = CarSpec.byId(previewCarId)
        val paint = previewPaint
        val refit = previewRefit
        val studioEnv = WeatherEnvironment.NIGHT_NEON

        val aspect = screenWidth.toFloat() / screenHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.2f, 200f)

        val camDist = if (aspect < 1f) 7.1f else 5.85f
        val camY = if (aspect < 1f) 2.05f else 1.68f
        val camX = if (aspect < 1f) 0f else -0.55f
        val cameraPosition = Vec3(camX, camY, camDist)
        val lookAt = Vec3(if (aspect < 1f) 0f else -0.25f, 0.62f, 0f)
        Matrix.setLookAtM(
            viewMatrix, 0,
            cameraPosition.x, cameraPosition.y, cameraPosition.z,
            lookAt.x, lookAt.y, lookAt.z,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        flashedZenith[0] = 0.04f; flashedZenith[1] = 0.05f; flashedZenith[2] = 0.09f
        flashedHorizon[0] = 0.08f; flashedHorizon[1] = 0.11f; flashedHorizon[2] = 0.17f
        flashedSunColor[0] = 1.0f; flashedSunColor[1] = 0.96f; flashedSunColor[2] = 0.90f
        flashedAmbientSky[0] = 0.56f; flashedAmbientSky[1] = 0.62f; flashedAmbientSky[2] = 0.74f
        flashedFogColor[0] = 0.05f; flashedFogColor[1] = 0.06f; flashedFogColor[2] = 0.10f
        System.arraycopy(studioEnv.sunDir, 0, effSunDir, 0, 3)
        System.arraycopy(studioEnv.ambientGround, 0, effAmbientGround, 0, 3)
        effCloudStrength = 0f
        effStarStrength = 0f

        // Garage is an enclosed indoor showroom, so skip expensive sky dome shader on startup frames
        Matrix.setIdentityM(modelMatrix, 0)
        drawSurfaceMesh(
            mesh = showroomFloorMesh,
            modelMat = modelMatrix,
            camPos = cameraPosition,
            env = studioEnv,
            paint = paint,
            headlightIntensity = 0.92f,
            brakeGlow = 0.25f,
            isShowroomFloor = true,
        )

        val pose = CarPose(
            x = 0f,
            y = 0f,
            z = 0f,
            headingRad = (garageTurntableAngle * PI.toFloat() / 180f),
            pitchDeg = 0f,
            rollDeg = 0f,
            wheelSteerDeg = 18f,
            wheelSpinDeg = 0f,
            isBraking = false,
            isNitroActive = false,
            isExploded = false,
            isOnFire = false,
            paint = paint,
            spec = spec,
            refit = refit,
        )
        drawCar(pose, cameraPosition, studioEnv, garageHeadlightBoost = 1.0f)

        particles.drawShadowsAndParticles(
            shader = particleShader,
            vpMatrix = vpMatrix,
            cameraPos = cameraPosition,
            carShadowPositions = listOf(Triple(Vec3(0f, 0f, 0f), pose.headingRad, 1.05f)),
        )

        // Defer open-world VBO uploads safely past the 1000ms startup SurfaceSyncGroup window
        garageFramesRendered++
        if (garageFramesRendered > 90 && garageFramesRendered % 3 == 0) {
            prewarmNextRaceAsset(environment)
        }
    }

    private fun renderRaceWorld(dt: Float, env: WeatherEnvironment) {
        ensureAllRaceAssetsLoaded(env)
        if (!isPaused) {
            if (autoDayNightCycle) {
                dayTimeNorm = (dayTimeNorm + dt / 72f) % 1f
            }
            physics.wetGripFactor = 1.0f - env.wetness * 0.10f
            val baseTelemetry = physics.update(dt, controlInputs)
            val telemetry = baseTelemetry.copy(
                dayTimeLabel = computeDayPhaseLabel(env),
                isAutoDayNight = autoDayNightCycle,
            )
            soundManager.updateTelemetry(
                telemetry.rpmNormalized,
                telemetry.isDrifting,
                telemetry.isNitroActive,
            )

            telemetryEmitAccum += dt
            if (telemetryEmitAccum >= 0.032f) {
                telemetryEmitAccum = 0f
                onTelemetryUpdate(telemetry)
            }

            for (exp in physics.drainExplosions()) {
                particles.spawnExplosion(exp.x, exp.y, exp.z)
            }
            for (sp in physics.drainSparks()) {
                particles.spawnSparks(sp.x, sp.y, sp.z)
            }

            val playerPose = physics.getPlayerPose()
            val sinH = sin(playerPose.headingRad)
            val cosH = cos(playerPose.headingRad)
            val rightX = -cosH
            val rightZ = sinH
            val rearZ = -playerPose.spec.length * 0.44f

            if (telemetry.isDrifting) {
                for (side in listOf(-0.85f, 0.85f)) {
                    val sx = playerPose.x + sinH * rearZ + rightX * side
                    val sz = playerPose.z + cosH * rearZ + rightZ * side
                    particles.spawnSmoke(sx, playerPose.y, sz)
                }
            }
            if (env.rainIntensity > 0.15f && !telemetry.isAirborne && telemetry.speedKmh > 35) {
                for (side in listOf(-0.85f, 0.85f)) {
                    val sx = playerPose.x + sinH * rearZ + rightX * side
                    val sz = playerPose.z + cosH * rearZ + rightZ * side
                    particles.spawnWaterSpray(sx, playerPose.y, sz, -sinH, -cosH)
                }
            }
            if (telemetry.isNitroActive) {
                val offsets = when (playerPose.refit.exhaust) {
                    ExhaustStyle.DUAL_CHROME -> listOf(-0.54f, 0.54f)
                    ExhaustStyle.QUAD_TITANIUM -> listOf(-0.62f, -0.44f, 0.44f, 0.62f)
                    ExhaustStyle.CENTER_HYPER -> listOf(-0.18f, 0.18f)
                }
                for (side in offsets) {
                    val ex = playerPose.x + sinH * (-playerPose.spec.length * 0.53f) + rightX * side
                    val ez = playerPose.z + cosH * (-playerPose.spec.length * 0.53f) + rightZ * side
                    particles.spawnNitroFlame(ex, playerPose.y + 0.28f, ez, -sinH, -cosH)
                }
            }
            if (playerPose.isOnFire || playerPose.isExploded) {
                val hoodZ = playerPose.spec.length * 0.24f
                val fx = playerPose.x + sinH * hoodZ
                val fz = playerPose.z + cosH * hoodZ
                particles.spawnEngineFire(fx, playerPose.y + 0.65f, fz)
            }
            particles.update(dt)
            weatherEffects.update(
                dt = dt,
                env = env,
                focusPos = Vec3(playerPose.x, playerPose.y, playerPose.z),
                headingRad = playerPose.headingRad,
            )
        }

        val playerPose = physics.getPlayerPose()
        updateChaseCamera(dt, playerPose)
        computeEffectiveAtmosphere(env)
        updateLightningColors(weatherEffects.lightningFlashIntensity)

        val shake = physics.shakeIntensity.coerceIn(0f, 0.65f)
        val shakeX = if (shake > 0.01f) sin(animClockSec * 42f) * shake * 0.14f else 0f
        val shakeY = if (shake > 0.01f) cos(animClockSec * 49f) * shake * 0.10f else 0f

        val aspect = screenWidth.toFloat() / screenHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, currentFov, aspect, 0.25f, 1500f)
        Matrix.setLookAtM(
            viewMatrix, 0,
            camPos.x + shakeX, camPos.y + shakeY, camPos.z,
            camLook.x + shakeX * 0.5f, camLook.y + shakeY * 0.5f, camLook.z,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Sky dome with animated volumetric-look clouds & night stars
        drawSkyDome(camPos)

        // 2. Open World Environment (City, Bridges, Highway Gantries, Tunnel, Mountains, Forests, Connectors, Ramps)
        Matrix.setIdentityM(modelMatrix, 0)
        propsMesh?.let { props ->
            drawSurfaceMesh(
                mesh = props,
                modelMat = modelMatrix,
                camPos = camPos,
                env = env,
                paint = playerPose.paint,
                headlightIntensity = effHeadlightIntensity,
                brakeGlow = 0f,
                isShowroomFloor = false,
            )
        }

        // 3. Road Networks (Main Open World Circuit + Express Shortcut + Cross-Highway Connector)
        roadMesh?.let { drawRoadMesh(it, camPos, env, playerPose) }
        shortcutRoadMesh?.let { drawRoadMesh(it, camPos, env, playerPose) }
        connectorRoadMesh?.let { drawRoadMesh(it, camPos, env, playerPose) }

        // 4. Reflective Ocean, Bay, River Water & Cascading 3D Waterfalls
        waterMesh?.let { drawWaterMesh(it, camPos, env) }

        // 5. Glowing 3D Active Checkpoint / Finish Line Gate
        physics.getActiveCheckpointGate()?.let { gate ->
            drawCheckpointGate(gate, camPos, env, playerPose.paint)
        }

        // 6. Spinning 3D Hazard Bombs
        val bob = sin(animClockSec * 4.2f) * 0.14f
        val spinDeg = (animClockSec * 75f) % 360f
        bombMesh?.let { bMesh ->
            for (bomb in physics.bombs) {
                if (bomb.respawnTimer > 0f) continue
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, bomb.spawn.x, bomb.spawn.y + 0.64f + bob, bomb.spawn.z)
                Matrix.rotateM(modelMatrix, 0, spinDeg, 0f, 1f, 0f)
                drawSurfaceMesh(
                    mesh = bMesh,
                    modelMat = modelMatrix,
                    camPos = camPos,
                    env = env,
                    paint = playerPose.paint,
                    headlightIntensity = effHeadlightIntensity,
                    brakeGlow = 1.0f,
                    isShowroomFloor = false,
                )
            }
        }

        // 7. AI Traffic Vehicles (Sedans, Buses & Trucks)
        val shadows = ArrayList<Triple<Vec3, Float, Float>>(1 + physics.aiRacers.size + physics.trafficVehicles.size)
        for (tv in physics.getTrafficPoses()) {
            drawTrafficVehicle(tv, camPos, env)
            val shadowScale = if (tv.type == TrafficVehicleType.SEDAN) 0.95f else 1.45f
            shadows.add(Triple(Vec3(tv.x, tv.y, tv.z), tv.headingRad, shadowScale))
        }

        // 8. Player + AI Rival Sports Cars
        val allCars = ArrayList<CarPose>(1 + physics.aiRacers.size)
        allCars.add(playerPose)
        allCars.addAll(physics.getAiPoses())
        for (pose in allCars) {
            drawCar(pose, camPos, env)
            shadows.add(Triple(Vec3(pose.x, pose.y, pose.z), pose.headingRad, 1.0f))
        }

        // 9. Shadows + Drift Smoke + Nitro + Rain Tire Spray + Engine Fire + Bomb Explosions
        particles.drawShadowsAndParticles(
            shader = particleShader,
            vpMatrix = vpMatrix,
            cameraPos = camPos,
            carShadowPositions = shadows,
        )

        // 10. 3D Rain Streaks & Sky Lightning Bolts
        weatherShader?.let { wShader ->
            weatherEffects.draw(wShader, vpMatrix, camPos, env)
        }
    }

    private fun computeDayPhaseLabel(env: WeatherEnvironment): String {
        if (!autoDayNightCycle) return env.displayName
        return when {
            dayTimeNorm < 0.16f -> "Dawn"
            dayTimeNorm < 0.48f -> "Daylight"
            dayTimeNorm < 0.68f -> "Golden Sunset"
            dayTimeNorm < 0.90f -> "Nighttime"
            else -> "Pre-Dawn"
        }
    }

    private fun computeEffectiveAtmosphere(env: WeatherEnvironment) {
        if (!autoDayNightCycle) {
            System.arraycopy(env.skyZenith, 0, effZenith, 0, 3)
            System.arraycopy(env.skyHorizon, 0, effHorizon, 0, 3)
            System.arraycopy(env.sunColor, 0, effSunColor, 0, 3)
            System.arraycopy(env.sunDir, 0, effSunDir, 0, 3)
            System.arraycopy(env.ambientSky, 0, effAmbientSky, 0, 3)
            System.arraycopy(env.ambientGround, 0, effAmbientGround, 0, 3)
            System.arraycopy(env.fogColor, 0, effFogColor, 0, 3)
            effHeadlightIntensity = env.headlightIntensity
            effCloudStrength = if (env.rainIntensity > 0.2f) 0.92f else if (env.isNight) 0.25f else 0.72f
            effStarStrength = if (env.isNight && env.rainIntensity < 0.2f) 0.95f else 0f
        } else {
            val dayEnv = WeatherEnvironment.ALPINE_DAY
            val sunsetEnv = WeatherEnvironment.SUNSET
            val nightEnv = WeatherEnvironment.NIGHT_NEON

            val (a, b, alpha) = when {
                dayTimeNorm < 0.25f -> Triple(nightEnv, dayEnv, dayTimeNorm / 0.25f)
                dayTimeNorm < 0.52f -> Triple(dayEnv, sunsetEnv, (dayTimeNorm - 0.25f) / 0.27f)
                dayTimeNorm < 0.74f -> Triple(sunsetEnv, nightEnv, (dayTimeNorm - 0.52f) / 0.22f)
                else -> Triple(nightEnv, nightEnv, 0f)
            }
            val smoothT = alpha * alpha * (3f - 2f * alpha)
            lerpVec3(effZenith, a.skyZenith, b.skyZenith, smoothT)
            lerpVec3(effHorizon, a.skyHorizon, b.skyHorizon, smoothT)
            lerpVec3(effSunColor, a.sunColor, b.sunColor, smoothT)
            lerpVec3(effAmbientSky, a.ambientSky, b.ambientSky, smoothT)
            lerpVec3(effAmbientGround, a.ambientGround, b.ambientGround, smoothT)
            lerpVec3(effFogColor, a.fogColor, b.fogColor, smoothT)

            val sunAngle = (dayTimeNorm - 0.1f) * (2f * PI.toFloat())
            effSunDir[0] = cos(sunAngle) * 0.7f
            effSunDir[1] = sin(sunAngle).coerceAtLeast(0.18f)
            effSunDir[2] = -0.45f

            effHeadlightIntensity = a.headlightIntensity + (b.headlightIntensity - a.headlightIntensity) * smoothT
            if (env.rainIntensity > 0.2f) {
                effHeadlightIntensity = maxOf(effHeadlightIntensity, env.headlightIntensity)
                effCloudStrength = 0.92f
                effStarStrength = 0f
            } else {
                val nightWeight = when {
                    dayTimeNorm > 0.68f -> ((dayTimeNorm - 0.68f) / 0.12f).coerceIn(0f, 1f)
                    dayTimeNorm < 0.18f -> (1f - dayTimeNorm / 0.18f).coerceIn(0f, 1f)
                    else -> 0f
                }
                effCloudStrength = 0.72f - nightWeight * 0.45f
                effStarStrength = nightWeight
            }
        }

        if (physics.currentZone == WorldZone.TUNNEL) {
            effHeadlightIntensity = maxOf(effHeadlightIntensity, 1.05f)
        }
    }

    private fun updateChaseCamera(dt: Float, pose: CarPose) {
        val speedNorm = (physics.getCurrentSpeedMs() / (pose.spec.topSpeedKmh / 3.6f)).coerceIn(0f, 1.2f)

        val targetFov = when {
            pose.isNitroActive -> 69f
            cameraMode == CameraMode.HOOD -> 68f
            else -> 56f + speedNorm * 7.5f
        }
        currentFov += (targetFov - currentFov) * (1f - exp(-6.5f * dt))

        val inTunnel = physics.currentZone == WorldZone.TUNNEL
        if (!cameraInitialized) {
            camHeadingRad = pose.headingRad
            camGroundY = pose.y
            cameraInitialized = true
        } else if (cameraMode == CameraMode.HOOD) {
            camHeadingRad = pose.headingRad
            camGroundY = pose.y
        } else {
            var hDiff = (pose.headingRad - camHeadingRad) % (2f * PI.toFloat())
            while (hDiff > PI.toFloat()) hDiff -= 2f * PI.toFloat()
            while (hDiff < -PI.toFloat()) hDiff += 2f * PI.toFloat()
            val headingAlpha = (1f - exp(-8.5f * dt)).coerceIn(0f, 1f)
            camHeadingRad += hDiff * headingAlpha
            val yAlpha = (1f - exp(-14f * dt)).coerceIn(0f, 1f)
            camGroundY += (pose.y - camGroundY) * yAlpha
        }

        val cFwdX = sin(camHeadingRad)
        val cFwdZ = cos(camHeadingRad)
        val pFwdX = sin(pose.headingRad)
        val pFwdZ = cos(pose.headingRad)

        when (cameraMode) {
            CameraMode.CHASE -> {
                val distBack = 6.3f + speedNorm * 0.85f
                val camH = if (inTunnel) 2.15f else 2.52f
                camPos = Vec3(pose.x - cFwdX * distBack, camGroundY + camH, pose.z - cFwdZ * distBack)
                camLook = Vec3(pose.x + cFwdX * 8.5f, camGroundY + 1.02f, pose.z + cFwdZ * 8.5f)
            }
            CameraMode.FAR_CHASE -> {
                val distBack = 8.9f + speedNorm * 1.15f
                val camH = if (inTunnel) 2.55f else 3.45f
                camPos = Vec3(pose.x - cFwdX * distBack, camGroundY + camH, pose.z - cFwdZ * distBack)
                camLook = Vec3(pose.x + cFwdX * 10.5f, camGroundY + 1.10f, pose.z + cFwdZ * 10.5f)
            }
            CameraMode.HOOD -> {
                // First-person cockpit/hood driving view looking over sculpted front aero fenders
                camPos = Vec3(pose.x + pFwdX * 0.25f, pose.y + 1.16f, pose.z + pFwdZ * 0.25f)
                camLook = Vec3(pose.x + pFwdX * 22f, pose.y + 0.92f, pose.z + pFwdZ * 22f)
            }
        }
    }

    private fun drawSkyDome(camPos: Vec3) {
        val shader = skyShader ?: return
        val mesh = skyMesh ?: return
        GLES20.glDepthMask(false)
        shader.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camPos.x, camPos.y, camPos.z)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uniform("uMvpMatrix"), 1, false, mvpMatrix, 0)
        GLES20.glUniform3fv(shader.uniform("uSkyZenith"), 1, flashedZenith, 0)
        GLES20.glUniform3fv(shader.uniform("uSkyHorizon"), 1, flashedHorizon, 0)
        GLES20.glUniform3fv(shader.uniform("uSunDir"), 1, effSunDir, 0)
        GLES20.glUniform3fv(shader.uniform("uSunColor"), 1, flashedSunColor, 0)
        GLES20.glUniform1f(shader.uniform("uTimeSec"), animClockSec)
        GLES20.glUniform1f(shader.uniform("uCloudStrength"), effCloudStrength)
        GLES20.glUniform1f(shader.uniform("uStarStrength"), effStarStrength)

        mesh.draw(shader.attr("aPosition"))
        GLES20.glDepthMask(true)
    }

    private fun drawRoadMesh(
        mesh: RoadMesh,
        camPos: Vec3,
        env: WeatherEnvironment,
        playerPose: CarPose,
    ) {
        val shader = roadShader ?: return
        shader.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uniform("uMvpMatrix"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uniform("uModelMatrix"), 1, false, modelMatrix, 0)
        GLES20.glUniform3f(shader.uniform("uCameraPos"), camPos.x, camPos.y, camPos.z)
        GLES20.glUniform3fv(shader.uniform("uSunDir"), 1, effSunDir, 0)
        GLES20.glUniform3fv(shader.uniform("uSunColor"), 1, flashedSunColor, 0)
        GLES20.glUniform3fv(shader.uniform("uAmbientSky"), 1, flashedAmbientSky, 0)
        GLES20.glUniform3fv(shader.uniform("uAmbientGround"), 1, effAmbientGround, 0)
        GLES20.glUniform3fv(shader.uniform("uFogColor"), 1, flashedFogColor, 0)
        GLES20.glUniform1f(shader.uniform("uFogDensity"), env.fogDensity)
        GLES20.glUniform3f(shader.uniform("uCarPos"), playerPose.x, playerPose.y, playerPose.z)
        GLES20.glUniform3f(
            shader.uniform("uCarForward"),
            sin(playerPose.headingRad),
            0f,
            cos(playerPose.headingRad),
        )
        GLES20.glUniform1f(shader.uniform("uHeadlightIntensity"), effHeadlightIntensity)
        GLES20.glUniform1f(shader.uniform("uWetness"), env.wetness)
        GLES20.glUniform1f(shader.uniform("uLightningFlash"), weatherEffects.lightningFlashIntensity)

        mesh.draw(
            shader.attr("aPosition"),
            shader.attr("aNormal"),
            shader.attr("aRoadCoord"),
        )
    }

    private fun drawWaterMesh(mesh: WaterMesh, camPos: Vec3, env: WeatherEnvironment) {
        val shader = waterShader ?: return
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        shader.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uniform("uMvpMatrix"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uniform("uModelMatrix"), 1, false, modelMatrix, 0)
        GLES20.glUniform3f(shader.uniform("uCameraPos"), camPos.x, camPos.y, camPos.z)
        GLES20.glUniform3fv(shader.uniform("uSunDir"), 1, effSunDir, 0)
        GLES20.glUniform3fv(shader.uniform("uSunColor"), 1, flashedSunColor, 0)
        GLES20.glUniform3fv(shader.uniform("uAmbientSky"), 1, flashedAmbientSky, 0)
        GLES20.glUniform3fv(shader.uniform("uFogColor"), 1, flashedFogColor, 0)
        GLES20.glUniform1f(shader.uniform("uFogDensity"), env.fogDensity)
        GLES20.glUniform1f(shader.uniform("uTimeSec"), animClockSec)
        GLES20.glUniform1f(shader.uniform("uLightningFlash"), weatherEffects.lightningFlashIntensity)

        mesh.draw(shader.attr("aPosition"), shader.attr("aWaterCoord"))
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawCheckpointGate(
        gate: CheckpointGate,
        camPos: Vec3,
        env: WeatherEnvironment,
        paint: CarPaint,
    ) {
        val gateMesh = (if (gate.isFinish) finishGateMesh else checkpointGateMesh) ?: return
        val headingDeg = atan2(gate.fwdX, gate.fwdZ) * 180f / PI.toFloat()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, gate.x, gate.y, gate.z)
        Matrix.rotateM(modelMatrix, 0, headingDeg, 0f, 1f, 0f)
        drawSurfaceMesh(
            mesh = gateMesh,
            modelMat = modelMatrix,
            camPos = camPos,
            env = env,
            paint = paint,
            headlightIntensity = 1.1f,
            brakeGlow = 0f,
            isShowroomFloor = false,
        )
    }

    private fun drawTrafficVehicle(pose: TrafficPose, camPos: Vec3, env: WeatherEnvironment) {
        val mesh = getOrBuildTrafficMesh(pose.type)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(modelMatrix, 0, (pose.headingRad * 180f / PI.toFloat()), 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, pose.rollDeg, 0f, 0f, 1f)
        drawSurfaceMesh(
            mesh = mesh,
            modelMat = modelMatrix,
            camPos = camPos,
            env = env,
            paint = pose.paint,
            headlightIntensity = effHeadlightIntensity,
            brakeGlow = if (pose.isBraking) 1.0f else 0.20f,
            isShowroomFloor = false,
        )
    }

    private fun drawCar(
        pose: CarPose,
        camPos: Vec3,
        env: WeatherEnvironment,
        garageHeadlightBoost: Float? = null,
    ) {
        val bodyMesh = getOrBuildCarMesh(pose.spec)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(modelMatrix, 0, (pose.headingRad * 180f / PI.toFloat()), 0f, 1f, 0f)

        val bodyMatrix = FloatArray(16)
        System.arraycopy(modelMatrix, 0, bodyMatrix, 0, 16)
        Matrix.rotateM(bodyMatrix, 0, pose.pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(bodyMatrix, 0, pose.rollDeg, 0f, 0f, 1f)

        val brakeGlow = if (pose.isBraking) 1.0f else 0.12f
        val activePaint = if (pose.isExploded) CarPaint.OBSIDIAN else pose.paint
        val headLight = if (pose.isExploded) 0f else (garageHeadlightBoost ?: effHeadlightIntensity)
        val tailGlow = if (pose.isExploded) 0f else brakeGlow

        drawSurfaceMesh(
            mesh = bodyMesh,
            modelMat = bodyMatrix,
            camPos = camPos,
            env = env,
            paint = activePaint,
            headlightIntensity = headLight,
            brakeGlow = tailGlow,
            isShowroomFloor = false,
        )

        if (!pose.isExploded) {
            val spMesh = getOrBuildSpoilerMesh(pose.spec, pose.refit.spoiler)
            drawSurfaceMesh(spMesh, bodyMatrix, camPos, env, activePaint, headLight, tailGlow, false)
            val exMesh = getOrBuildExhaustMesh(pose.spec, pose.refit.exhaust)
            drawSurfaceMesh(exMesh, bodyMatrix, camPos, env, activePaint, headLight, tailGlow, false)
            val lvMesh = getOrBuildLiveryMesh(pose.spec, pose.refit.livery)
            if (lvMesh.vertexCount > 0) {
                drawSurfaceMesh(lvMesh, bodyMatrix, camPos, env, activePaint, headLight, tailGlow, false)
            }
        }

        val activeWheelMesh = getOrBuildWheelMesh(pose.refit.wheels)
        val trackHalfW = pose.spec.width * 0.435f
        val wheelBaseFront = pose.spec.length * 0.31f
        val wheelBaseRear = -pose.spec.length * 0.31f
        val wheelY = 0.36f

        val wheelConfigs = listOf(
            Triple(-trackHalfW, wheelBaseFront, true),
            Triple(trackHalfW, wheelBaseFront, true),
            Triple(-trackHalfW, wheelBaseRear, false),
            Triple(trackHalfW, wheelBaseRear, false),
        )

        for ((wx, wz, isFront) in wheelConfigs) {
            System.arraycopy(modelMatrix, 0, wheelMatrix, 0, 16)
            Matrix.translateM(wheelMatrix, 0, wx, wheelY, wz)
            if (isFront) {
                Matrix.rotateM(wheelMatrix, 0, pose.wheelSteerDeg, 0f, 1f, 0f)
            }
            Matrix.rotateM(wheelMatrix, 0, pose.wheelSpinDeg, 1f, 0f, 0f)

            drawSurfaceMesh(
                mesh = activeWheelMesh,
                modelMat = wheelMatrix,
                camPos = camPos,
                env = env,
                paint = pose.paint,
                headlightIntensity = headLight,
                brakeGlow = 0f,
                isShowroomFloor = false,
            )
        }
    }

    private fun drawSurfaceMesh(
        mesh: SurfaceMesh,
        modelMat: FloatArray,
        camPos: Vec3,
        env: WeatherEnvironment,
        paint: CarPaint,
        headlightIntensity: Float,
        brakeGlow: Float,
        isShowroomFloor: Boolean,
    ) {
        surfaceShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMat, 0)

        GLES20.glUniformMatrix4fv(surfaceShader.uniform("uMvpMatrix"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(surfaceShader.uniform("uModelMatrix"), 1, false, modelMat, 0)
        GLES20.glUniform3f(surfaceShader.uniform("uCameraPos"), camPos.x, camPos.y, camPos.z)
        GLES20.glUniform3fv(surfaceShader.uniform("uSunDir"), 1, effSunDir, 0)
        GLES20.glUniform3fv(surfaceShader.uniform("uSunColor"), 1, flashedSunColor, 0)
        GLES20.glUniform3fv(surfaceShader.uniform("uAmbientSky"), 1, flashedAmbientSky, 0)
        GLES20.glUniform3fv(surfaceShader.uniform("uAmbientGround"), 1, effAmbientGround, 0)
        GLES20.glUniform3fv(surfaceShader.uniform("uFogColor"), 1, flashedFogColor, 0)
        GLES20.glUniform1f(surfaceShader.uniform("uFogDensity"), env.fogDensity)
        GLES20.glUniform3f(surfaceShader.uniform("uPaintColor"), paint.r, paint.g, paint.b)
        GLES20.glUniform1f(surfaceShader.uniform("uHeadlightIntensity"), headlightIntensity)
        GLES20.glUniform1f(surfaceShader.uniform("uBrakeGlow"), brakeGlow)
        GLES20.glUniform1f(surfaceShader.uniform("uShowroomFloor"), if (isShowroomFloor) 1f else 0f)

        mesh.draw(
            surfaceShader.attr("aPosition"),
            surfaceShader.attr("aNormal"),
            surfaceShader.attr("aColor"),
            surfaceShader.attr("aMaterial"),
        )
    }

    private fun updateLightningColors(flash: Float) {
        lerpRgb(flashedZenith, effZenith, 0.45f, 0.58f, 0.85f, flash * 0.78f)
        lerpRgb(flashedHorizon, effHorizon, 0.72f, 0.84f, 1.0f, flash * 0.82f)
        lerpRgb(flashedSunColor, effSunColor, 0.88f, 0.95f, 1.0f, flash * 0.88f)
        lerpRgb(flashedAmbientSky, effAmbientSky, 0.70f, 0.82f, 0.98f, flash * 0.80f)
        lerpRgb(flashedFogColor, effFogColor, 0.48f, 0.60f, 0.78f, flash * 0.74f)
    }

    private fun lerpVec3(out: FloatArray, a: FloatArray, b: FloatArray, t: Float) {
        out[0] = a[0] + (b[0] - a[0]) * t
        out[1] = a[1] + (b[1] - a[1]) * t
        out[2] = a[2] + (b[2] - a[2]) * t
    }

    private fun lerpRgb(out: FloatArray, src: FloatArray, tr: Float, tg: Float, tb: Float, t: Float) {
        val k = t.coerceIn(0f, 1f)
        out[0] = src[0] + (tr - src[0]) * k
        out[1] = src[1] + (tg - src[1]) * k
        out[2] = src[2] + (tb - src[2]) * k
    }
}
