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
import com.example.model.CarSpec
import com.example.model.ControlInputs
import com.example.model.RaceMode
import com.example.model.TelemetryState
import com.example.model.WeatherEnvironment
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
    @Volatile var environment: WeatherEnvironment = WeatherEnvironment.SUNSET
    @Volatile var controlInputs: ControlInputs = ControlInputs()

    @Volatile private var pendingReset: ResetRequest? = null
    @Volatile private var garageTurntableAngle = 35f

    private data class ResetRequest(
        val spec: CarSpec,
        val paint: CarPaint,
        val mode: RaceMode,
        val savedBestMs: Long?,
    )

    private lateinit var surfaceShader: GlShader
    private lateinit var roadShader: GlShader
    private lateinit var skyShader: GlShader
    private lateinit var particleShader: GlShader

    private val carMeshes = HashMap<CarClassId, SurfaceMesh>()
    private lateinit var wheelMesh: SurfaceMesh
    private lateinit var roadMesh: RoadMesh
    private lateinit var shortcutRoadMesh: RoadMesh
    private lateinit var bombMesh: SurfaceMesh
    private lateinit var propsMesh: SurfaceMesh
    private lateinit var showroomFloorMesh: SurfaceMesh
    private lateinit var skyMesh: SkyMesh
    private var builtEnvForProps: WeatherEnvironment? = null

    private val particles = ParticleSystem()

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

    fun requestRaceStart(
        spec: CarSpec,
        paint: CarPaint,
        mode: RaceMode,
        savedBestMs: Long?,
    ) {
        pendingReset = ResetRequest(spec, paint, mode, savedBestMs)
        isGarageMode = false
        isPaused = false
        cameraInitialized = false
        particles.clear()
    }

    fun returnToGarage() {
        isGarageMode = true
        isPaused = false
        particles.clear()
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

        for (spec in CarSpec.ALL) {
            carMeshes[spec.id] = MeshBuilder.buildCarBodyMesh(spec)
        }
        wheelMesh = MeshBuilder.buildWheelMesh()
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
            physics.resetSession(req.spec, req.paint, req.mode, req.savedBestMs)
            pendingReset = null
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        if (isGarageMode) {
            renderGarageTurntable(dt, env)
        } else {
            renderRaceWorld(dt, env)
        }
    }

    private fun renderGarageTurntable(dt: Float, env: WeatherEnvironment) {
        garageTurntableAngle = (garageTurntableAngle + dt * 22f) % 360f
        val spec = CarSpec.byId(previewCarId)
        val paint = previewPaint

        val aspect = screenWidth.toFloat() / screenHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.2f, 1200f)

        val camDist = if (aspect < 1f) 7.4f else 6.1f
        val camY = if (aspect < 1f) 2.25f else 1.85f
        val cameraPosition = Vec3(0f, camY, camDist)
        val lookAt = Vec3(0f, 0.62f, 0f)
        Matrix.setLookAtM(
            viewMatrix, 0,
            cameraPosition.x, cameraPosition.y, cameraPosition.z,
            lookAt.x, lookAt.y, lookAt.z,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        drawSkyDome(cameraPosition, env)

        // Draw reflective dark showroom floor
        Matrix.setIdentityM(modelMatrix, 0)
        drawSurfaceMesh(
            mesh = showroomFloorMesh,
            modelMat = modelMatrix,
            camPos = cameraPosition,
            env = env,
            paint = paint,
            headlightIntensity = env.headlightIntensity,
            brakeGlow = 0.2f,
            isShowroomFloor = true,
        )

        val pose = CarPose(
            x = 0f,
            y = 0f,
            z = 0f,
            headingRad = (garageTurntableAngle * PI.toFloat() / 180f),
            pitchDeg = 0f,
            rollDeg = 0f,
            wheelSteerDeg = 16f,
            wheelSpinDeg = 0f,
            isBraking = false,
            isNitroActive = false,
            isExploded = false,
            isOnFire = false,
            paint = paint,
            spec = spec,
        )
        drawCar(pose, cameraPosition, env)

        particles.drawShadowsAndParticles(
            shader = particleShader,
            vpMatrix = vpMatrix,
            cameraPos = cameraPosition,
            carShadowPositions = listOf(Triple(Vec3(0f, 0f, 0f), pose.headingRad, 1.05f)),
        )
    }

    private fun renderRaceWorld(dt: Float, env: WeatherEnvironment) {
        if (!isPaused) {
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

            // Emit drift smoke, nitro flames & engine fire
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
            if (telemetry.isNitroActive) {
                for (side in listOf(-0.42f, 0.42f)) {
                    val ex = playerPose.x + sinH * (-playerPose.spec.length * 0.52f) + rightX * side
                    val ez = playerPose.z + cosH * (-playerPose.spec.length * 0.52f) + rightZ * side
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
        }

        val playerPose = physics.getPlayerPose()
        updateChaseCamera(dt, playerPose)

        val shake = physics.shakeIntensity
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
        GLES20.glUniform3fv(skyShader.uniform("uSkyZenith"), 1, env.skyZenith, 0)
        GLES20.glUniform3fv(skyShader.uniform("uSkyHorizon"), 1, env.skyHorizon, 0)
        GLES20.glUniform3fv(skyShader.uniform("uSunDir"), 1, env.sunDir, 0)
        GLES20.glUniform3fv(skyShader.uniform("uSunColor"), 1, env.sunColor, 0)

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
        GLES20.glUniform3fv(roadShader.uniform("uSunColor"), 1, env.sunColor, 0)
        GLES20.glUniform3fv(roadShader.uniform("uAmbientSky"), 1, env.ambientSky, 0)
        GLES20.glUniform3fv(roadShader.uniform("uAmbientGround"), 1, env.ambientGround, 0)
        GLES20.glUniform3fv(roadShader.uniform("uFogColor"), 1, env.fogColor, 0)
        GLES20.glUniform1f(roadShader.uniform("uFogDensity"), env.fogDensity)
        GLES20.glUniform3f(roadShader.uniform("uCarPos"), playerPose.x, playerPose.y, playerPose.z)
        GLES20.glUniform3f(
            roadShader.uniform("uCarForward"),
            sin(playerPose.headingRad),
            0f,
            cos(playerPose.headingRad),
        )
        GLES20.glUniform1f(roadShader.uniform("uHeadlightIntensity"), env.headlightIntensity)

        mesh.draw(
            roadShader.attr("aPosition"),
            roadShader.attr("aNormal"),
            roadShader.attr("aRoadCoord"),
        )
    }

    private fun drawCar(pose: CarPose, camPos: Vec3, env: WeatherEnvironment) {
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
        drawSurfaceMesh(
            mesh = bodyMesh,
            modelMat = bodyMatrix,
            camPos = camPos,
            env = env,
            paint = activePaint,
            headlightIntensity = if (pose.isExploded) 0f else env.headlightIntensity,
            brakeGlow = if (pose.isExploded) 0f else brakeGlow,
            isShowroomFloor = false,
        )

        // Draw 4 wheels anchored to base car transform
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
                mesh = wheelMesh,
                modelMat = wheelMatrix,
                camPos = camPos,
                env = env,
                paint = pose.paint,
                headlightIntensity = env.headlightIntensity,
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
        GLES20.glUniform3fv(surfaceShader.uniform("uSunColor"), 1, env.sunColor, 0)
        GLES20.glUniform3fv(surfaceShader.uniform("uAmbientSky"), 1, env.ambientSky, 0)
        GLES20.glUniform3fv(surfaceShader.uniform("uAmbientGround"), 1, env.ambientGround, 0)
        GLES20.glUniform3fv(surfaceShader.uniform("uFogColor"), 1, env.fogColor, 0)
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
}
