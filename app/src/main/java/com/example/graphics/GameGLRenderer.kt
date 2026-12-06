package com.example.graphics

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.CarPhysicsEngine
import com.example.game.CarPose
import com.example.game.TrackSpline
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
import com.example.model.WeatherEnvironment
import com.example.model.WheelStyle
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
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
    @Volatile var controlInputs: ControlInputs = ControlInputs()

    @Volatile private var pendingReset: ResetRequest? = null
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
    private lateinit var roadShader: GlShader
    private lateinit var skyShader: GlShader
    private lateinit var particleShader: GlShader
    private lateinit var weatherShader: GlShader

    private val carMeshes = HashMap<CarClassId, SurfaceMesh>()
    private val spoilerMeshes = HashMap<Pair<CarClassId, SpoilerStyle>, SurfaceMesh>()
    private val exhaustMeshes = HashMap<Pair<CarClassId, ExhaustStyle>, SurfaceMesh>()
    private val liveryMeshes = HashMap<Pair<CarClassId, LiveryStyle>, SurfaceMesh>()
    private val wheelMeshes = HashMap<WheelStyle, SurfaceMesh>()
    private lateinit var roadMesh: RoadMesh
    private lateinit var shortcutRoadMesh: RoadMesh
    private lateinit var bombMesh: SurfaceMesh
    private lateinit var propsMesh: SurfaceMesh
    private lateinit var showroomFloorMesh: SurfaceMesh
    private lateinit var skyMesh: SkyMesh
    private var builtEnvForProps: WeatherEnvironment? = null

    private val particles = ParticleSystem()
    private val weatherEffects = WeatherEffectsRenderer()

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

    // Smooth camera state
    private var camPos = Vec3(0f, 3f, 8f)
    private var camLook = Vec3(0f, 1f, 0f)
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

    fun returnToGarage() {
        isGarageMode = true
        isPaused = false
        particles.clear()
        weatherEffects.reset()
        soundManager.updateTelemetry(0.14f, drifting = false, nitro = false)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.04f, 0.05f, 0.08f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        surfaceShader = GlShader(ShaderSources.SURFACE_VERTEX, ShaderSources.SURFACE_FRAGMENT)
        roadShader = GlShader(ShaderSources.ROAD_VERTEX, ShaderSources.ROAD_FRAGMENT)
        skyShader = GlShader(ShaderSources.SKY_VERTEX, ShaderSources.SKY_FRAGMENT)
        particleShader = GlShader(ShaderSources.PARTICLE_VERTEX, ShaderSources.PARTICLE_FRAGMENT)
        weatherShader = GlShader(ShaderSources.WEATHER_VERTEX, ShaderSources.WEATHER_FRAGMENT)

        for (spec in CarSpec.ALL) {
            carMeshes[spec.id] = MeshBuilder.buildCarBodyMesh(spec)
            for (sp in SpoilerStyle.entries) {
                spoilerMeshes[spec.id to sp] = MeshBuilder.buildSpoilerMesh(spec, sp)
            }
            for (ex in ExhaustStyle.entries) {
                exhaustMeshes[spec.id to ex] = MeshBuilder.buildExhaustMesh(spec, ex)
            }
            for (lv in LiveryStyle.entries) {
                liveryMeshes[spec.id to lv] = MeshBuilder.buildLiveryOverlayMesh(spec, lv)
            }
        }
        for (ws in WheelStyle.entries) {
            wheelMeshes[ws] = MeshBuilder.buildWheelMesh(ws)
        }
        roadMesh = MeshBuilder.buildTrackRoadMesh(track)
        shortcutRoadMesh = MeshBuilder.buildShortcutRoadMesh(track)
        bombMesh = MeshBuilder.buildBombMesh()
        showroomFloorMesh = MeshBuilder.buildShowroomFloorMesh()
        skyMesh = MeshBuilder.buildSkyDomeMesh()
        propsMesh = MeshBuilder.buildTrackPropsMesh(track, environment.terrainGrass)
        builtEnvForProps = environment

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenWidth = width.coerceAtLeast(1)
        screenHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, screenWidth, screenHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs
        animClockSec += dt

        val env = environment
        if (builtEnvForProps != env) {
            propsMesh.release()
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

        // Bright studio lighting inside the enclosed 3D industrial garage
        flashedZenith[0] = 0.04f; flashedZenith[1] = 0.05f; flashedZenith[2] = 0.09f
        flashedHorizon[0] = 0.08f; flashedHorizon[1] = 0.11f; flashedHorizon[2] = 0.17f
        flashedSunColor[0] = 1.0f; flashedSunColor[1] = 0.96f; flashedSunColor[2] = 0.90f
        flashedAmbientSky[0] = 0.56f; flashedAmbientSky[1] = 0.62f; flashedAmbientSky[2] = 0.74f
        flashedFogColor[0] = 0.05f; flashedFogColor[1] = 0.06f; flashedFogColor[2] = 0.10f

        drawSkyDome(cameraPosition, studioEnv)

        // Draw enclosed 3D Industrial Garage Stage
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
    }

    private fun renderRaceWorld(dt: Float, env: WeatherEnvironment) {
        if (!isPaused) {
            physics.wetGripFactor = 1.0f - env.wetness * 0.10f
            val telemetry = physics.update(dt, controlInputs)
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

            // Emit explosions & wall/landing sparks
            for (exp in physics.drainExplosions()) {
                particles.spawnExplosion(exp.x, exp.y, exp.z)
            }
            for (sp in physics.drainSparks()) {
                particles.spawnSparks(sp.x, sp.y, sp.z)
            }

            // Emit drift smoke, nitro flames, rain tire spray & engine fire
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
        updateLightningColors(env, weatherEffects.lightningFlashIntensity)

        val shake = maxOf(physics.shakeIntensity, weatherEffects.lightningFlashIntensity * 0.22f)
        val shakeX = if (shake > 0.01f) sin(animClockSec * 52f) * shake * 0.34f else 0f
        val shakeY = if (shake > 0.01f) cos(animClockSec * 61f) * shake * 0.28f else 0f

        val aspect = screenWidth.toFloat() / screenHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, currentFov, aspect, 0.25f, 1200f)
        Matrix.setLookAtM(
            viewMatrix, 0,
            camPos.x + shakeX, camPos.y + shakeY, camPos.z,
            camLook.x + shakeX * 0.5f, camLook.y + shakeY * 0.5f, camLook.z,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Sky dome
        drawSkyDome(camPos, env)

        // 2. Terrain, curbs, guardrails, shortcut gates, jump ramps, skyscrapers
        Matrix.setIdentityM(modelMatrix, 0)
        drawSurfaceMesh(
            mesh = propsMesh,
            modelMat = modelMatrix,
            camPos = camPos,
            env = env,
            paint = playerPose.paint,
            headlightIntensity = env.headlightIntensity,
            brakeGlow = 0f,
            isShowroomFloor = false,
        )

        // 3. Procedural asphalt road surface + Express Shortcut road
        drawRoadMesh(roadMesh, camPos, env, playerPose)
        drawRoadMesh(shortcutRoadMesh, camPos, env, playerPose)

        // 4. Spinning 3D Hazard Bombs on the road
        val bob = sin(animClockSec * 4.2f) * 0.14f
        val spinDeg = (animClockSec * 75f) % 360f
        for (bomb in physics.bombs) {
            if (bomb.respawnTimer > 0f) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, bomb.spawn.x, bomb.spawn.y + 0.64f + bob, bomb.spawn.z)
            Matrix.rotateM(modelMatrix, 0, spinDeg, 0f, 1f, 0f)
            drawSurfaceMesh(
                mesh = bombMesh,
                modelMat = modelMatrix,
                camPos = camPos,
                env = env,
                paint = playerPose.paint,
                headlightIntensity = env.headlightIntensity,
                brakeGlow = 1.0f,
                isShowroomFloor = false,
            )
        }

        // 5. Player + AI 3D Cars
        val allCars = ArrayList<CarPose>(1 + physics.aiRacers.size)
        allCars.add(playerPose)
        allCars.addAll(physics.getAiPoses())

        val shadows = ArrayList<Triple<Vec3, Float, Float>>(allCars.size)
        for (pose in allCars) {
            drawCar(pose, camPos, env)
            shadows.add(Triple(Vec3(pose.x, pose.y, pose.z), pose.headingRad, 1.0f))
        }

        // 6. Shadows + Drift Smoke + Nitro + Engine Fire + Bomb Explosions
        particles.drawShadowsAndParticles(
            shader = particleShader,
            vpMatrix = vpMatrix,
            cameraPos = camPos,
            carShadowPositions = shadows,
        )

        // 7. 3D Rain Streaks & Sky Lightning Bolts
        weatherEffects.draw(weatherShader, vpMatrix, camPos, env)
    }

    private fun updateChaseCamera(dt: Float, pose: CarPose) {
        val fwdX = sin(pose.headingRad)
        val fwdZ = cos(pose.headingRad)
        val speedNorm = (physics.getCurrentSpeedMs() / (pose.spec.topSpeedKmh / 3.6f)).coerceIn(0f, 1.2f)

        val targetFov = when {
            pose.isNitroActive -> 70f
            cameraMode == CameraMode.HOOD -> 66f
            else -> 56f + speedNorm * 8f
        }
        currentFov += (targetFov - currentFov) * (6f * dt).coerceIn(0f, 1f)

        val desiredPos: Vec3
        val desiredLook: Vec3
        when (cameraMode) {
            CameraMode.CHASE -> {
                val distBack = 6.4f + speedNorm * 0.9f
                desiredPos = Vec3(pose.x - fwdX * distBack, pose.y + 2.45f, pose.z - fwdZ * distBack)
                desiredLook = Vec3(pose.x + fwdX * 8.5f, pose.y + 0.95f, pose.z + fwdZ * 8.5f)
            }
            CameraMode.FAR_CHASE -> {
                val distBack = 9.0f + speedNorm * 1.2f
                desiredPos = Vec3(pose.x - fwdX * distBack, pose.y + 3.45f, pose.z - fwdZ * distBack)
                desiredLook = Vec3(pose.x + fwdX * 10.5f, pose.y + 1.05f, pose.z + fwdZ * 10.5f)
            }
            CameraMode.HOOD -> {
                desiredPos = Vec3(pose.x + fwdX * 0.55f, pose.y + 1.12f, pose.z + fwdZ * 0.55f)
                desiredLook = Vec3(pose.x + fwdX * 20f, pose.y + 0.85f, pose.z + fwdZ * 20f)
            }
        }

        if (!cameraInitialized || cameraMode == CameraMode.HOOD) {
            camPos = desiredPos
            camLook = desiredLook
            cameraInitialized = true
        } else {
            val posLerp = (9.5f * dt).coerceIn(0f, 1f)
            val lookLerp = (14.0f * dt).coerceIn(0f, 1f)
            camPos = Vec3(
                camPos.x + (desiredPos.x - camPos.x) * posLerp,
                camPos.y + (desiredPos.y - camPos.y) * posLerp,
                camPos.z + (desiredPos.z - camPos.z) * posLerp,
            )
            camLook = Vec3(
                camLook.x + (desiredLook.x - camLook.x) * lookLerp,
                camLook.y + (desiredLook.y - camLook.y) * lookLerp,
                camLook.z + (desiredLook.z - camLook.z) * lookLerp,
            )
        }
    }

    private fun drawSkyDome(camPos: Vec3, env: WeatherEnvironment) {
        GLES20.glDepthMask(false)
        skyShader.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camPos.x, camPos.y, camPos.z)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(skyShader.uniform("uMvpMatrix"), 1, false, mvpMatrix, 0)
        GLES20.glUniform3fv(skyShader.uniform("uSkyZenith"), 1, flashedZenith, 0)
        GLES20.glUniform3fv(skyShader.uniform("uSkyHorizon"), 1, flashedHorizon, 0)
        GLES20.glUniform3fv(skyShader.uniform("uSunDir"), 1, env.sunDir, 0)
        GLES20.glUniform3fv(skyShader.uniform("uSunColor"), 1, flashedSunColor, 0)

        skyMesh.draw(skyShader.attr("aPosition"))
        GLES20.glDepthMask(true)
    }

    private fun drawRoadMesh(
        mesh: RoadMesh,
        camPos: Vec3,
        env: WeatherEnvironment,
        playerPose: CarPose,
    ) {
        roadShader.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(roadShader.uniform("uMvpMatrix"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(roadShader.uniform("uModelMatrix"), 1, false, modelMatrix, 0)
        GLES20.glUniform3f(roadShader.uniform("uCameraPos"), camPos.x, camPos.y, camPos.z)
        GLES20.glUniform3fv(roadShader.uniform("uSunDir"), 1, env.sunDir, 0)
        GLES20.glUniform3fv(roadShader.uniform("uSunColor"), 1, flashedSunColor, 0)
        GLES20.glUniform3fv(roadShader.uniform("uAmbientSky"), 1, flashedAmbientSky, 0)
        GLES20.glUniform3fv(roadShader.uniform("uAmbientGround"), 1, env.ambientGround, 0)
        GLES20.glUniform3fv(roadShader.uniform("uFogColor"), 1, flashedFogColor, 0)
        GLES20.glUniform1f(roadShader.uniform("uFogDensity"), env.fogDensity)
        GLES20.glUniform3f(roadShader.uniform("uCarPos"), playerPose.x, playerPose.y, playerPose.z)
        GLES20.glUniform3f(
            roadShader.uniform("uCarForward"),
            sin(playerPose.headingRad),
            0f,
            cos(playerPose.headingRad),
        )
        GLES20.glUniform1f(roadShader.uniform("uHeadlightIntensity"), env.headlightIntensity)
        GLES20.glUniform1f(roadShader.uniform("uWetness"), env.wetness)
        GLES20.glUniform1f(roadShader.uniform("uLightningFlash"), weatherEffects.lightningFlashIntensity)

        mesh.draw(
            roadShader.attr("aPosition"),
            roadShader.attr("aNormal"),
            roadShader.attr("aRoadCoord"),
        )
    }

    private fun drawCar(
        pose: CarPose,
        camPos: Vec3,
        env: WeatherEnvironment,
        garageHeadlightBoost: Float? = null,
    ) {
        val bodyMesh = carMeshes[pose.spec.id] ?: return

        // Base car world transform
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(modelMatrix, 0, (pose.headingRad * 180f / PI.toFloat()), 0f, 1f, 0f)

        // Apply suspension pitch & roll to chassis only
        val bodyMatrix = FloatArray(16)
        System.arraycopy(modelMatrix, 0, bodyMatrix, 0, 16)
        Matrix.rotateM(bodyMatrix, 0, pose.pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(bodyMatrix, 0, pose.rollDeg, 0f, 0f, 1f)

        val brakeGlow = if (pose.isBraking) 1.0f else 0.12f
        val activePaint = if (pose.isExploded) CarPaint.OBSIDIAN else pose.paint
        val headLight = if (pose.isExploded) 0f else (garageHeadlightBoost ?: env.headlightIntensity)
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
            spoilerMeshes[pose.spec.id to pose.refit.spoiler]?.let { spMesh ->
                drawSurfaceMesh(spMesh, bodyMatrix, camPos, env, activePaint, headLight, tailGlow, false)
            }
            exhaustMeshes[pose.spec.id to pose.refit.exhaust]?.let { exMesh ->
                drawSurfaceMesh(exMesh, bodyMatrix, camPos, env, activePaint, headLight, tailGlow, false)
            }
            liveryMeshes[pose.spec.id to pose.refit.livery]?.let { lvMesh ->
                if (lvMesh.vertexCount > 0) {
                    drawSurfaceMesh(lvMesh, bodyMatrix, camPos, env, activePaint, headLight, tailGlow, false)
                }
            }
        }

        // Draw 4 wheels anchored to base car transform
        val activeWheelMesh = wheelMeshes[pose.refit.wheels] ?: wheelMeshes[WheelStyle.ALLOY_SILVER] ?: return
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
        GLES20.glUniform3fv(surfaceShader.uniform("uSunDir"), 1, env.sunDir, 0)
        GLES20.glUniform3fv(surfaceShader.uniform("uSunColor"), 1, flashedSunColor, 0)
        GLES20.glUniform3fv(surfaceShader.uniform("uAmbientSky"), 1, flashedAmbientSky, 0)
        GLES20.glUniform3fv(surfaceShader.uniform("uAmbientGround"), 1, env.ambientGround, 0)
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

    private fun updateLightningColors(env: WeatherEnvironment, flash: Float) {
        lerpRgb(flashedZenith, env.skyZenith, 0.45f, 0.58f, 0.85f, flash * 0.78f)
        lerpRgb(flashedHorizon, env.skyHorizon, 0.72f, 0.84f, 1.0f, flash * 0.82f)
        lerpRgb(flashedSunColor, env.sunColor, 0.88f, 0.95f, 1.0f, flash * 0.88f)
        lerpRgb(flashedAmbientSky, env.ambientSky, 0.70f, 0.82f, 0.98f, flash * 0.80f)
        lerpRgb(flashedFogColor, env.fogColor, 0.48f, 0.60f, 0.78f, flash * 0.74f)
    }

    private fun lerpRgb(out: FloatArray, src: FloatArray, tr: Float, tg: Float, tb: Float, t: Float) {
        val k = t.coerceIn(0f, 1f)
        out[0] = src[0] + (tr - src[0]) * k
        out[1] = src[1] + (tg - src[1]) * k
        out[2] = src[2] + (tb - src[2]) * k
    }
}
