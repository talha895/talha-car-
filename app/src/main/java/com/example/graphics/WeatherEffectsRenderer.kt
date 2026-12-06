package com.example.graphics

import android.opengl.GLES20
import com.example.game.Vec3
import com.example.model.WeatherEnvironment
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders 3D volumetric rain streaks falling around the player/camera
 * and dramatic sky-to-ground jagged branching lightning bolts with flash illumination.
 */
class WeatherEffectsRenderer(private val maxDrops: Int = 340) {
    private class RainDrop {
        var x = 0f
        var y = 0f
        var z = 0f
        var speed = 30f
        var length = 1.35f
        var alpha = 0.42f
    }

    private val drops = Array(maxDrops) { RainDrop() }
    private var dropsInitialized = false

    // Lightning state
    private var nextBoltTimer = 3.5f
    private var activeBoltLife = 0f
    private var activeBoltMaxLife = 0.42f
    var lightningFlashIntensity: Float = 0f
        private set
    private val boltSegments = ArrayList<Pair<Vec3, Vec3>>(36)

    // Each quad = 6 vertices * 7 floats (x, y, z, r, g, b, a)
    private val maxQuads = maxDrops + 72
    private val vertexArray = FloatArray(maxQuads * 6 * 7)
    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertexArray.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    fun reset() {
        dropsInitialized = false
        activeBoltLife = 0f
        lightningFlashIntensity = 0f
        boltSegments.clear()
        nextBoltTimer = 2.8f
    }

    fun update(
        dt: Float,
        env: WeatherEnvironment,
        focusPos: Vec3,
        headingRad: Float,
    ) {
        val intensity = env.rainIntensity
        if (intensity > 0.02f) {
            if (!dropsInitialized) {
                for (d in drops) {
                    respawnDrop(d, focusPos, randomHeight = true)
                }
                dropsInitialized = true
            }

            val activeCount = (maxDrops * intensity).toInt().coerceIn(0, maxDrops)
            val windX = 3.2f
            val windZ = -1.6f
            for (i in 0 until activeCount) {
                val d = drops[i]
                d.x += windX * dt
                d.y -= d.speed * dt
                d.z += windZ * dt

                val dx = d.x - focusPos.x
                val dz = d.z - focusPos.z
                if (d.y < focusPos.y - 1.2f || dx * dx + dz * dz > 44f * 44f) {
                    respawnDrop(d, focusPos, randomHeight = false)
                }
            }
        } else {
            dropsInitialized = false
        }

        // Lightning strike timing & flicker decay
        if (env.hasLightning) {
            if (activeBoltLife > 0f) {
                activeBoltLife = (activeBoltLife - dt).coerceAtLeast(0f)
                val norm = (activeBoltLife / activeBoltMaxLife).coerceIn(0f, 1f)
                // Realistic double-flicker flash envelope
                val flicker = if (norm in 0.45f..0.62f) 0.92f else norm * norm
                lightningFlashIntensity = flicker.coerceIn(0f, 1f)
                if (activeBoltLife <= 0f) {
                    boltSegments.clear()
                    lightningFlashIntensity = 0f
                }
            } else {
                lightningFlashIntensity = 0f
                nextBoltTimer -= dt
                if (nextBoltTimer <= 0f) {
                    spawnLightningBolt(focusPos, headingRad)
                    nextBoltTimer = env.lightningIntervalSec * (0.65f + Random.nextFloat() * 0.75f)
                }
            }
        } else {
            activeBoltLife = 0f
            lightningFlashIntensity = 0f
            boltSegments.clear()
        }
    }

    private fun respawnDrop(d: RainDrop, focusPos: Vec3, randomHeight: Boolean) {
        val angle = Random.nextFloat() * (2f * PI.toFloat())
        val radius = 2.0f + Random.nextFloat() * 34f
        d.x = focusPos.x + cos(angle) * radius
        d.z = focusPos.z + sin(angle) * radius
        d.y = if (randomHeight) {
            focusPos.y + Random.nextFloat() * 24f
        } else {
            focusPos.y + 18f + Random.nextFloat() * 7f
        }
        d.speed = 26f + Random.nextFloat() * 12f
        d.length = 1.05f + Random.nextFloat() * 0.65f
        d.alpha = 0.28f + Random.nextFloat() * 0.28f
    }

    private fun spawnLightningBolt(focusPos: Vec3, headingRad: Float) {
        boltSegments.clear()
        val fwdX = sin(headingRad)
        val fwdZ = cos(headingRad)
        val rightX = -cos(headingRad)
        val rightZ = sin(headingRad)

        // Strike in the forward sky arc so the driver sees it clearly above the skyline
        val forwardDist = 55f + Random.nextFloat() * 80f
        val sideOffset = (Random.nextFloat() - 0.5f) * 95f
        val strikeX = focusPos.x + fwdX * forwardDist + rightX * sideOffset
        val strikeZ = focusPos.z + fwdZ * forwardDist + rightZ * sideOffset

        val skyTopY = focusPos.y + 135f
        val groundY = (focusPos.y - 2f).coerceAtLeast(0f)
        val mainSteps = 14
        var prev = Vec3(strikeX + (Random.nextFloat() - 0.5f) * 14f, skyTopY, strikeZ + (Random.nextFloat() - 0.5f) * 14f)

        for (s in 1..mainSteps) {
            val t = s.toFloat() / mainSteps.toFloat()
            val jitter = (1f - t * 0.5f) * 8.5f
            val next = Vec3(
                strikeX + (Random.nextFloat() - 0.5f) * jitter * 2f,
                skyTopY + (groundY - skyTopY) * t,
                strikeZ + (Random.nextFloat() - 0.5f) * jitter * 2f,
            )
            boltSegments.add(prev to next)

            // Add 2–3 dramatic sky forks branching off upper segments
            if (s in 3..9 && Random.nextFloat() < 0.45f) {
                var bPrev = next
                val dirX = (Random.nextFloat() - 0.5f) * 16f
                val dirZ = (Random.nextFloat() - 0.5f) * 16f
                for (b in 1..3) {
                    val bNext = Vec3(
                        bPrev.x + dirX * 0.55f + (Random.nextFloat() - 0.5f) * 4f,
                        bPrev.y - 9f - Random.nextFloat() * 5f,
                        bPrev.z + dirZ * 0.55f + (Random.nextFloat() - 0.5f) * 4f,
                    )
                    boltSegments.add(bPrev to bNext)
                    bPrev = bNext
                }
            }
            prev = next
        }

        activeBoltMaxLife = 0.40f + Random.nextFloat() * 0.14f
        activeBoltLife = activeBoltMaxLife
        lightningFlashIntensity = 1.0f
    }

    fun draw(
        shader: GlShader,
        vpMatrix: FloatArray,
        cameraPos: Vec3,
        env: WeatherEnvironment,
    ) {
        val activeDrops = if (env.rainIntensity > 0.02f && dropsInitialized) {
            (maxDrops * env.rainIntensity).toInt().coerceIn(0, maxDrops)
        } else 0
        val hasBolt = activeBoltLife > 0f && boltSegments.isNotEmpty()
        if (activeDrops == 0 && !hasBolt) return

        var idx = 0

        // 1. Rain streaks (camera-aligned thin slanted ribbons)
        for (i in 0 until activeDrops) {
            if (idx + 42 >= vertexArray.size) break
            val d = drops[i]
            val toCam = Vec3(cameraPos.x - d.x, 0f, cameraPos.z - d.z).normalized()
            val side = Vec3(toCam.z, 0f, -toCam.x) * 0.026f
            val top = Vec3(d.x + 0.10f, d.y + d.length, d.z - 0.05f)
            val bot = Vec3(d.x, d.y, d.z)

            idx = writeQuad(
                idx,
                bot - side, bot + side, top + side, top - side,
                0.76f, 0.86f, 1.0f, d.alpha,
            )
        }

        // 2. Jagged 3D Lightning Bolts (outer cyan glow + bright white core)
        if (hasBolt) {
            val boltAlpha = (lightningFlashIntensity * 1.15f).coerceIn(0.15f, 1.0f)
            for ((p0, p1) in boltSegments) {
                if (idx + 84 >= vertexArray.size) break
                val mid = (p0 + p1) * 0.5f
                val toCam = Vec3(cameraPos.x - mid.x, 0f, cameraPos.z - mid.z).normalized()
                val sideGlow = Vec3(toCam.z, 0f, -toCam.x) * 1.15f
                val sideCore = Vec3(toCam.z, 0f, -toCam.x) * 0.36f

                idx = writeQuad(
                    idx,
                    p0 - sideGlow, p0 + sideGlow, p1 + sideGlow, p1 - sideGlow,
                    0.45f, 0.78f, 1.0f, boltAlpha * 0.45f,
                )
                idx = writeQuad(
                    idx,
                    p0 - sideCore, p0 + sideCore, p1 + sideCore, p1 - sideCore,
                    0.96f, 0.99f, 1.0f, boltAlpha,
                )
            }
        }

        val vertexCount = idx / 7
        if (vertexCount == 0) return

        shader.use()
        val uMvp = shader.uniform("uMvpMatrix")
        val aPos = shader.attr("aPosition")
        val aCol = shader.attr("aColor")

        GLES20.glUniformMatrix4fv(uMvp, 1, false, vpMatrix, 0)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        vertexBuffer.clear()
        vertexBuffer.put(vertexArray, 0, idx)
        vertexBuffer.position(0)

        val stride = 7 * 4
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(aCol)
        GLES20.glVertexAttribPointer(aCol, 4, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aCol)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun writeQuad(
        startIdx: Int,
        p0: Vec3, p1: Vec3, p2: Vec3, p3: Vec3,
        r: Float, g: Float, b: Float, a: Float,
    ): Int {
        var i = startIdx
        i = writeVert(i, p0, r, g, b, a)
        i = writeVert(i, p1, r, g, b, a)
        i = writeVert(i, p2, r, g, b, a)
        i = writeVert(i, p0, r, g, b, a)
        i = writeVert(i, p2, r, g, b, a)
        i = writeVert(i, p3, r, g, b, a)
        return i
    }

    private fun writeVert(
        startIdx: Int,
        p: Vec3,
        r: Float, g: Float, b: Float, a: Float,
    ): Int {
        var i = startIdx
        vertexArray[i++] = p.x
        vertexArray[i++] = p.y
        vertexArray[i++] = p.z
        vertexArray[i++] = r
        vertexArray[i++] = g
        vertexArray[i++] = b
        vertexArray[i++] = a
        return i
    }
}
