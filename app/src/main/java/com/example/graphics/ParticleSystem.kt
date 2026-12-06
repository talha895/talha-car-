package com.example.graphics

import android.opengl.GLES20
import com.example.game.Vec3
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight zero-GC particle pool rendering soft radial 3D quads for:
 * - Soft dark ground shadows beneath cars
 * - Tire drift smoke puffs & Nitro flames
 * - Car engine fire & black smoke
 * - Bomb & car explosions + collision sparks
 */
class ParticleSystem(private val maxParticles: Int = 320) {
    private class Particle {
        var active = false
        var x = 0f
        var y = 0f
        var z = 0f
        var vx = 0f
        var vy = 0f
        var vz = 0f
        var life = 0f
        var maxLife = 1f
        var size = 1f
        var growth = 1.3f
        var r = 1f
        var g = 1f
        var b = 1f
        var a = 1f
    }

    private val pool = Array(maxParticles) { Particle() }
    private var cursor = 0

    // 9 floats per vertex: pos(3) + uv(2) + rgba(4); 6 vertices per particle quad
    private val vertexArray = FloatArray((maxParticles + 16) * 6 * 9)
    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertexArray.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    private fun alloc(): Particle {
        val p = pool[cursor]
        cursor = (cursor + 1) % maxParticles
        p.active = true
        p.life = 0f
        p.growth = 1.3f
        return p
    }

    fun spawnSmoke(x: Float, y: Float, z: Float) {
        val p = alloc()
        p.x = x + (Random.nextFloat() - 0.5f) * 0.25f
        p.y = y + 0.15f
        p.z = z + (Random.nextFloat() - 0.5f) * 0.25f
        p.vx = (Random.nextFloat() - 0.5f) * 1.2f
        p.vy = 0.9f + Random.nextFloat() * 0.7f
        p.vz = (Random.nextFloat() - 0.5f) * 1.2f
        p.maxLife = 0.55f + Random.nextFloat() * 0.25f
        p.size = 0.65f
        p.r = 0.86f; p.g = 0.88f; p.b = 0.92f; p.a = 0.42f
    }

    fun spawnNitroFlame(x: Float, y: Float, z: Float, backX: Float, backZ: Float) {
        // Inner hot cyan-white plasma jet at exhaust nozzle
        val core = alloc()
        core.x = x + (Random.nextFloat() - 0.5f) * 0.06f
        core.y = y + (Random.nextFloat() - 0.5f) * 0.05f
        core.z = z + (Random.nextFloat() - 0.5f) * 0.06f
        core.vx = backX * (8.5f + Random.nextFloat() * 4.5f)
        core.vy = (Random.nextFloat() - 0.4f) * 0.3f
        core.vz = backZ * (8.5f + Random.nextFloat() * 4.5f)
        core.maxLife = 0.11f + Random.nextFloat() * 0.05f
        core.size = 0.44f
        core.growth = 0.35f
        core.r = 0.35f; core.g = 0.88f; core.b = 1.0f; core.a = 0.96f

        // Outer blue-amber-orange afterburner cone trailing behind
        val trail = alloc()
        trail.x = x + backX * 0.28f + (Random.nextFloat() - 0.5f) * 0.10f
        trail.y = y + (Random.nextFloat() - 0.5f) * 0.08f
        trail.z = z + backZ * 0.28f + (Random.nextFloat() - 0.5f) * 0.10f
        trail.vx = backX * (11.0f + Random.nextFloat() * 6.0f)
        trail.vy = (Random.nextFloat() - 0.3f) * 0.45f
        trail.vz = backZ * (11.0f + Random.nextFloat() * 6.0f)
        trail.maxLife = 0.16f + Random.nextFloat() * 0.08f
        trail.size = 0.54f
        trail.growth = -0.7f
        if (Random.nextFloat() < 0.55f) {
            trail.r = 1.0f; trail.g = 0.48f; trail.b = 0.10f; trail.a = 0.88f
        } else {
            trail.r = 0.16f; trail.g = 0.62f; trail.b = 1.0f; trail.a = 0.86f
        }
    }

    fun spawnEngineFire(x: Float, y: Float, z: Float) {
        // Bright orange-red flame
        val flame = alloc()
        flame.x = x + (Random.nextFloat() - 0.5f) * 0.55f
        flame.y = y + 0.15f
        flame.z = z + (Random.nextFloat() - 0.5f) * 0.55f
        flame.vx = (Random.nextFloat() - 0.5f) * 1.4f
        flame.vy = 2.6f + Random.nextFloat() * 2.2f
        flame.vz = (Random.nextFloat() - 0.5f) * 1.4f
        flame.maxLife = 0.32f + Random.nextFloat() * 0.18f
        flame.size = 0.78f
        flame.growth = 0.9f
        flame.r = 1.0f
        flame.g = 0.32f + Random.nextFloat() * 0.42f
        flame.b = 0.05f
        flame.a = 0.92f

        // Dark charcoal smoke rising above flame
        if (Random.nextFloat() < 0.65f) {
            val smoke = alloc()
            smoke.x = x + (Random.nextFloat() - 0.5f) * 0.5f
            smoke.y = y + 0.55f
            smoke.z = z + (Random.nextFloat() - 0.5f) * 0.5f
            smoke.vx = (Random.nextFloat() - 0.5f) * 1.6f
            smoke.vy = 3.2f + Random.nextFloat() * 1.8f
            smoke.vz = (Random.nextFloat() - 0.5f) * 1.6f
            smoke.maxLife = 0.85f + Random.nextFloat() * 0.4f
            smoke.size = 1.05f
            smoke.growth = 2.1f
            smoke.r = 0.12f; smoke.g = 0.12f; smoke.b = 0.14f; smoke.a = 0.68f
        }
    }

    fun spawnExplosion(x: Float, y: Float, z: Float) {
        // Inner bright fireball burst
        repeat(24) { idx ->
            val p = alloc()
            val angle = (idx / 24f) * (2.0 * PI).toFloat() + Random.nextFloat() * 0.3f
            val speed = 4.5f + Random.nextFloat() * 9.5f
            p.x = x + (Random.nextFloat() - 0.5f) * 0.4f
            p.y = y + 0.25f
            p.z = z + (Random.nextFloat() - 0.5f) * 0.4f
            p.vx = cos(angle) * speed
            p.vy = 3.0f + Random.nextFloat() * 9.0f
            p.vz = sin(angle) * speed
            p.maxLife = 0.45f + Random.nextFloat() * 0.35f
            p.size = 1.45f + Random.nextFloat() * 0.9f
            p.growth = 2.8f
            p.r = 1.0f
            p.g = 0.25f + Random.nextFloat() * 0.65f
            p.b = 0.06f
            p.a = 0.96f
        }
        // Dark blast smoke cloud
        repeat(14) { idx ->
            val p = alloc()
            val angle = (idx / 14f) * (2.0 * PI).toFloat()
            val speed = 2.5f + Random.nextFloat() * 5.0f
            p.x = x
            p.y = y + 0.6f
            p.z = z
            p.vx = cos(angle) * speed
            p.vy = 4.2f + Random.nextFloat() * 5.5f
            p.vz = sin(angle) * speed
            p.maxLife = 0.95f + Random.nextFloat() * 0.55f
            p.size = 1.8f
            p.growth = 3.2f
            p.r = 0.10f; p.g = 0.10f; p.b = 0.12f; p.a = 0.78f
        }
    }

    fun spawnSparks(x: Float, y: Float, z: Float) {
        repeat(10) {
            val p = alloc()
            p.x = x
            p.y = y
            p.z = z
            p.vx = (Random.nextFloat() - 0.5f) * 9.0f
            p.vy = 2.5f + Random.nextFloat() * 4.5f
            p.vz = (Random.nextFloat() - 0.5f) * 9.0f
            p.maxLife = 0.26f + Random.nextFloat() * 0.16f
            p.size = 0.32f
            p.growth = -0.3f
            p.r = 1.0f; p.g = 0.82f; p.b = 0.22f; p.a = 0.95f
        }
    }

    fun spawnWaterSpray(x: Float, y: Float, z: Float, backX: Float, backZ: Float) {
        val p = alloc()
        p.x = x + (Random.nextFloat() - 0.5f) * 0.22f
        p.y = y + 0.14f
        p.z = z + (Random.nextFloat() - 0.5f) * 0.22f
        p.vx = backX * (3.5f + Random.nextFloat() * 3.0f) + (Random.nextFloat() - 0.5f) * 1.4f
        p.vy = 1.2f + Random.nextFloat() * 1.6f
        p.vz = backZ * (3.5f + Random.nextFloat() * 3.0f) + (Random.nextFloat() - 0.5f) * 1.4f
        p.maxLife = 0.28f + Random.nextFloat() * 0.16f
        p.size = 0.52f
        p.growth = 1.6f
        p.r = 0.78f; p.g = 0.86f; p.b = 0.95f; p.a = 0.36f
    }

    fun update(dt: Float) {
        for (p in pool) {
            if (!p.active) continue
            p.life += dt
            if (p.life >= p.maxLife) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.size = (p.size + dt * p.growth).coerceAtLeast(0.08f)
        }
    }

    fun clear() {
        for (p in pool) p.active = false
    }

    fun drawShadowsAndParticles(
        shader: GlShader,
        vpMatrix: FloatArray,
        cameraPos: Vec3,
        carShadowPositions: List<Triple<Vec3, Float, Float>>, // center, headingRad, scale
    ) {
        shader.use()
        val uMvp = shader.uniform("uMvpMatrix")
        val aPos = shader.attr("aPosition")
        val aUv = shader.attr("aTexCoord")
        val aCol = shader.attr("aColor")

        GLES20.glUniformMatrix4fv(uMvp, 1, false, vpMatrix, 0)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        var idx = 0

        // 1. Ground contact shadows beneath every car
        for ((pos, heading, scale) in carShadowPositions) {
            val sinH = sin(heading)
            val cosH = cos(heading)
            val fwdX = sinH * (2.65f * scale)
            val fwdZ = cosH * (2.65f * scale)
            val rightX = -cosH * (1.35f * scale)
            val rightZ = sinH * (1.35f * scale)
            val sy = pos.y + 0.055f

            val fl = Vec3(pos.x + fwdX - rightX, sy, pos.z + fwdZ - rightZ)
            val fr = Vec3(pos.x + fwdX + rightX, sy, pos.z + fwdZ + rightZ)
            val rr = Vec3(pos.x - fwdX + rightX, sy, pos.z - fwdZ + rightZ)
            val rl = Vec3(pos.x - fwdX - rightX, sy, pos.z - fwdZ - rightZ)

            idx = writeQuad(idx, fl, fr, rr, rl, 0.02f, 0.02f, 0.04f, 0.62f)
        }

        // 2. Camera-facing billboard particles
        for (p in pool) {
            if (!p.active) continue
            if (idx + 54 >= vertexArray.size) break
            val progress = (p.life / p.maxLife).coerceIn(0f, 1f)
            val alpha = p.a * (1f - progress)
            val toCam = Vec3(cameraPos.x - p.x, 0f, cameraPos.z - p.z).normalized()
            val right = Vec3(toCam.z, 0f, -toCam.x) * (p.size * 0.5f)
            val up = Vec3(0f, p.size * 0.5f, 0f)
            val center = Vec3(p.x, p.y, p.z)

            val bl = center - right - up
            val br = center + right - up
            val tr = center + right + up
            val tl = center - right + up

            idx = writeQuad(idx, bl, br, tr, tl, p.r, p.g, p.b, alpha)
        }

        val vertexCount = idx / 9
        if (vertexCount > 0) {
            vertexBuffer.clear()
            vertexBuffer.put(vertexArray, 0, idx)
            vertexBuffer.position(0)

            val stride = 9 * 4
            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

            vertexBuffer.position(3)
            GLES20.glEnableVertexAttribArray(aUv)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, vertexBuffer)

            vertexBuffer.position(5)
            GLES20.glEnableVertexAttribArray(aCol)
            GLES20.glVertexAttribPointer(aCol, 4, GLES20.GL_FLOAT, false, stride, vertexBuffer)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

            GLES20.glDisableVertexAttribArray(aPos)
            GLES20.glDisableVertexAttribArray(aUv)
            GLES20.glDisableVertexAttribArray(aCol)
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun writeQuad(
        startIdx: Int,
        p0: Vec3, p1: Vec3, p2: Vec3, p3: Vec3,
        r: Float, g: Float, b: Float, a: Float,
    ): Int {
        var i = startIdx
        i = writeVert(i, p0, 0f, 0f, r, g, b, a)
        i = writeVert(i, p1, 1f, 0f, r, g, b, a)
        i = writeVert(i, p2, 1f, 1f, r, g, b, a)
        i = writeVert(i, p0, 0f, 0f, r, g, b, a)
        i = writeVert(i, p2, 1f, 1f, r, g, b, a)
        i = writeVert(i, p3, 0f, 1f, r, g, b, a)
        return i
    }

    private fun writeVert(
        startIdx: Int,
        p: Vec3, u: Float, v: Float,
        r: Float, g: Float, b: Float, a: Float,
    ): Int {
        var i = startIdx
        vertexArray[i++] = p.x
        vertexArray[i++] = p.y
        vertexArray[i++] = p.z
        vertexArray[i++] = u
        vertexArray[i++] = v
        vertexArray[i++] = r
        vertexArray[i++] = g
        vertexArray[i++] = b
        vertexArray[i++] = a
        return i
    }
}
