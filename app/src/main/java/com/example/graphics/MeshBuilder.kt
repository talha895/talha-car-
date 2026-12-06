package com.example.graphics

import android.opengl.GLES20
import com.example.game.TrackSpline
import com.example.game.Vec3
import com.example.model.CarClassId
import com.example.model.CarSpec
import com.example.model.ExhaustStyle
import com.example.model.LiveryStyle
import com.example.model.SpoilerStyle
import com.example.model.WheelStyle
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved VBO Mesh for SurfaceShader:
 * [px, py, pz, nx, ny, nz, r, g, b, shininess, matType] = 11 floats (44 bytes).
 */
class SurfaceMesh(vertexData: FloatArray) {
    val vertexCount: Int = vertexData.size / FLOATS_PER_VERTEX
    private var vboId: Int = 0

    init {
        val buffers = IntArray(1)
        GLES20.glGenBuffers(1, buffers, 0)
        vboId = buffers[0]
        val fb = floatBufferOf(vertexData)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertexData.size * 4, fb, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun draw(aPos: Int, aNorm: Int, aCol: Int, aMat: Int) {
        if (vertexCount == 0 || vboId == 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)

        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 0)

        GLES20.glEnableVertexAttribArray(aNorm)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 12)

        GLES20.glEnableVertexAttribArray(aCol)
        GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 24)

        GLES20.glEnableVertexAttribArray(aMat)
        GLES20.glVertexAttribPointer(aMat, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, 36)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNorm)
        GLES20.glDisableVertexAttribArray(aCol)
        GLES20.glDisableVertexAttribArray(aMat)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun release() {
        if (vboId != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(vboId), 0)
            vboId = 0
        }
    }

    companion object {
        const val FLOATS_PER_VERTEX = 11
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

/**
 * Interleaved VBO Mesh for RoadShader:
 * [px, py, pz, nx, ny, nz, u, v] = 8 floats (32 bytes).
 */
class RoadMesh(vertexData: FloatArray) {
    val vertexCount: Int = vertexData.size / FLOATS_PER_VERTEX
    private var vboId: Int = 0

    init {
        val buffers = IntArray(1)
        GLES20.glGenBuffers(1, buffers, 0)
        vboId = buffers[0]
        val fb = floatBufferOf(vertexData)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertexData.size * 4, fb, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun draw(aPos: Int, aNorm: Int, aRoadCoord: Int) {
        if (vertexCount == 0 || vboId == 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)

        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 0)

        GLES20.glEnableVertexAttribArray(aNorm)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 12)

        GLES20.glEnableVertexAttribArray(aRoadCoord)
        GLES20.glVertexAttribPointer(aRoadCoord, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, 24)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNorm)
        GLES20.glDisableVertexAttribArray(aRoadCoord)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun release() {
        if (vboId != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(vboId), 0)
            vboId = 0
        }
    }

    companion object {
        const val FLOATS_PER_VERTEX = 8
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

class SkyMesh(vertexData: FloatArray) {
    val vertexCount: Int = vertexData.size / 3
    private var vboId: Int = 0

    init {
        val buffers = IntArray(1)
        GLES20.glGenBuffers(1, buffers, 0)
        vboId = buffers[0]
        val fb = floatBufferOf(vertexData)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertexData.size * 4, fb, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun draw(aPos: Int) {
        if (vertexCount == 0 || vboId == 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 12, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun release() {
        if (vboId != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(vboId), 0)
            vboId = 0
        }
    }
}

fun floatBufferOf(data: FloatArray): FloatBuffer =
    ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }

object MeshBuilder {
    // Material types matching SurfaceShader
    private const val MAT_STATIC = 0f
    private const val MAT_PAINT = 1f
    private const val MAT_GLASS = 2f
    private const val MAT_HEADLIGHT = 3f
    private const val MAT_TAILLIGHT = 4f
    private const val MAT_NEON = 5f
    private const val MAT_BUILDING = 6f
    private const val MAT_CHROME = 7f

    private class SurfaceAccumulator {
        private val data = ArrayList<Float>(16384)

        fun addTriangle(
            p1: Vec3, p2: Vec3, p3: Vec3,
            r: Float, g: Float, b: Float,
            shininess: Float, matType: Float,
        ) {
            val e1 = p2 - p1
            val e2 = p3 - p1
            val n = e1.cross(e2).normalized()
            push(p1, n, r, g, b, shininess, matType)
            push(p2, n, r, g, b, shininess, matType)
            push(p3, n, r, g, b, shininess, matType)
        }

        fun addSmoothTriangle(
            p1: Vec3, n1: Vec3,
            p2: Vec3, n2: Vec3,
            p3: Vec3, n3: Vec3,
            r: Float, g: Float, b: Float,
            shininess: Float, matType: Float,
        ) {
            push(p1, n1.normalized(), r, g, b, shininess, matType)
            push(p2, n2.normalized(), r, g, b, shininess, matType)
            push(p3, n3.normalized(), r, g, b, shininess, matType)
        }

        fun addQuad(
            p1: Vec3, p2: Vec3, p3: Vec3, p4: Vec3,
            r: Float, g: Float, b: Float,
            shininess: Float, matType: Float,
        ) {
            addTriangle(p1, p2, p3, r, g, b, shininess, matType)
            addTriangle(p1, p3, p4, r, g, b, shininess, matType)
        }

        fun addSmoothQuad(
            p1: Vec3, n1: Vec3,
            p2: Vec3, n2: Vec3,
            p3: Vec3, n3: Vec3,
            p4: Vec3, n4: Vec3,
            r: Float, g: Float, b: Float,
            shininess: Float, matType: Float,
        ) {
            addSmoothTriangle(p1, n1, p2, n2, p3, n3, r, g, b, shininess, matType)
            addSmoothTriangle(p1, n1, p3, n3, p4, n4, r, g, b, shininess, matType)
        }

        fun addBox(
            cx: Float, cy: Float, cz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float, g: Float, b: Float,
            shininess: Float, matType: Float,
        ) {
            val hx = sx * 0.5f
            val hy = sy * 0.5f
            val hz = sz * 0.5f
            val x0 = cx - hx; val x1 = cx + hx
            val y0 = cy - hy; val y1 = cy + hy
            val z0 = cz - hz; val z1 = cz + hz

            addQuad(Vec3(x0, y0, z1), Vec3(x1, y0, z1), Vec3(x1, y1, z1), Vec3(x0, y1, z1), r, g, b, shininess, matType)
            addQuad(Vec3(x1, y0, z0), Vec3(x0, y0, z0), Vec3(x0, y1, z0), Vec3(x1, y1, z0), r, g, b, shininess, matType)
            addQuad(Vec3(x0, y0, z0), Vec3(x0, y0, z1), Vec3(x0, y1, z1), Vec3(x0, y1, z0), r, g, b, shininess, matType)
            addQuad(Vec3(x1, y0, z1), Vec3(x1, y0, z0), Vec3(x1, y1, z0), Vec3(x1, y1, z1), r, g, b, shininess, matType)
            addQuad(Vec3(x0, y1, z1), Vec3(x1, y1, z1), Vec3(x1, y1, z0), Vec3(x0, y1, z0), r, g, b, shininess, matType)
            addQuad(Vec3(x0, y0, z0), Vec3(x1, y0, z0), Vec3(x1, y0, z1), Vec3(x0, y0, z1), r, g, b, shininess, matType)
        }

        fun addOrientedBox(
            center: Vec3,
            forward: Vec3,
            right: Vec3,
            sx: Float, sy: Float, sz: Float,
            r: Float, g: Float, b: Float,
            shininess: Float, matType: Float,
        ) {
            val up = Vec3(0f, 1f, 0f)
            val rx = right * (sx * 0.5f)
            val uy = up * (sy * 0.5f)
            val fz = forward * (sz * 0.5f)

            val flb = center - rx - uy + fz
            val frb = center + rx - uy + fz
            val frt = center + rx + uy + fz
            val flt = center - rx + uy + fz

            val rlb = center - rx - uy - fz
            val rrb = center + rx - uy - fz
            val rrt = center + rx + uy - fz
            val rlt = center - rx + uy - fz

            addQuad(flb, frb, frt, flt, r, g, b, shininess, matType)
            addQuad(rrb, rlb, rlt, rrt, r, g, b, shininess, matType)
            addQuad(rlb, flb, flt, rlt, r, g, b, shininess, matType)
            addQuad(frb, rrb, rrt, frt, r, g, b, shininess, matType)
            addQuad(flt, frt, rrt, rlt, r, g, b, shininess, matType)
            addQuad(rlb, rrb, frb, flb, r, g, b, shininess, matType)
        }

        fun addTaperedPrism(
            zFront: Float, zRear: Float,
            yBotFront: Float, yTopFront: Float, wFrontBot: Float, wFrontTop: Float,
            yBotRear: Float, yTopRear: Float, wRearBot: Float, wRearTop: Float,
            r: Float, g: Float, b: Float,
            shininess: Float, matType: Float,
        ) {
            val flb = Vec3(-wFrontBot, yBotFront, zFront)
            val frb = Vec3(wFrontBot, yBotFront, zFront)
            val frt = Vec3(wFrontTop, yTopFront, zFront)
            val flt = Vec3(-wFrontTop, yTopFront, zFront)

            val rlb = Vec3(-wRearBot, yBotRear, zRear)
            val rrb = Vec3(wRearBot, yBotRear, zRear)
            val rrt = Vec3(wRearTop, yTopRear, zRear)
            val rlt = Vec3(-wRearTop, yTopRear, zRear)

            addQuad(flb, frb, frt, flt, r, g, b, shininess, matType)
            addQuad(rrb, rlb, rlt, rrt, r, g, b, shininess, matType)
            addQuad(flt, frt, rrt, rlt, r, g, b, shininess, matType)
            addQuad(rlb, rrb, frb, flb, r, g, b, shininess, matType)
            addQuad(rlb, flb, flt, rlt, r, g, b, shininess, matType)
            addQuad(frb, rrb, rrt, frt, r, g, b, shininess, matType)
        }

        private fun push(p: Vec3, n: Vec3, r: Float, g: Float, b: Float, shininess: Float, matType: Float) {
            data.add(p.x); data.add(p.y); data.add(p.z)
            data.add(n.x); data.add(n.y); data.add(n.z)
            data.add(r); data.add(g); data.add(b)
            data.add(shininess); data.add(matType)
        }

        fun toFloatArray(): FloatArray = data.toFloatArray()
    }

    private data class BodySection(
        val z: Float,
        val yLow: Float,
        val yBelt: Float,
        val yCrown: Float,
        val wLow: Float,
        val wShoulder: Float,
        val wCrown: Float,
        val aoShade: Float = 1.0f,
    )

    /**
     * Builds a highly detailed, curved 3D supercar facing +Z with sculpted wheel arches,
     * recessed dark wheel wells, hood creases, A/B/C pillars, side windows, aero splitter,
     * quad chrome exhausts, LED DRL headlights, and wraparound taillights.
     */
    fun buildCarBodyMesh(spec: CarSpec): SurfaceMesh {
        val acc = SurfaceAccumulator()
        val hw = spec.width * 0.5f
        val hl = spec.length * 0.5f
        val h = spec.height
        val noseY = 0.24f + spec.noseSlope

        // 1. Carbon underbody floorpan + sculpted front aero splitter + side skirts + rear diffuser
        acc.addBox(0f, 0.17f, 0.0f, spec.width * 0.88f, 0.06f, spec.length * 0.98f, 0.07f, 0.08f, 0.09f, 18f, MAT_STATIC)
        // Front carbon splitter + side canard winglets
        acc.addTaperedPrism(
            zFront = hl * 1.05f, zRear = hl * 0.78f,
            yBotFront = 0.14f, yTopFront = 0.19f, wFrontBot = hw * 0.92f, wFrontTop = hw * 0.88f,
            yBotRear = 0.15f, yTopRear = 0.21f, wRearBot = hw * 0.99f, wRearTop = hw * 0.97f,
            r = 0.11f, g = 0.12f, b = 0.14f, shininess = 36f, matType = MAT_STATIC,
        )
        for (side in listOf(-1f, 1f)) {
            // Side aero skirt blades between wheel arches
            acc.addBox(side * hw * 0.96f, 0.19f, 0f, 0.12f, 0.08f, spec.length * 0.44f, 0.10f, 0.11f, 0.13f, 32f, MAT_STATIC)
            // Front bumper aero canard
            acc.addBox(side * hw * 0.95f, 0.27f, hl * 0.84f, 0.09f, 0.05f, 0.26f, 0.12f, 0.13f, 0.15f, 32f, MAT_STATIC)
        }
        // Rear carbon diffuser + 5 aero strakes
        acc.addTaperedPrism(
            zFront = -hl * 0.82f, zRear = -hl * 1.01f,
            yBotFront = 0.16f, yTopFront = 0.28f, wFrontBot = hw * 0.88f, wFrontTop = hw * 0.90f,
            yBotRear = 0.21f, yTopRear = 0.35f, wRearBot = hw * 0.82f, wRearTop = hw * 0.85f,
            r = 0.09f, g = 0.10f, b = 0.12f, shininess = 28f, matType = MAT_STATIC,
        )
        for (fx in listOf(-0.46f, -0.23f, 0f, 0.23f, 0.46f)) {
            acc.addBox(fx, 0.23f, -hl * 0.96f, 0.035f, 0.16f, 0.26f, 0.12f, 0.13f, 0.15f, 24f, MAT_STATIC)
        }
        // Hypercar-specific front aero fangs & roof shark fin for Veneno / muscle hood scoop for Camaro
        if (spec.id == CarClassId.VENENO_HYPER) {
            for (side in listOf(-1f, 1f)) {
                acc.addBox(side * hw * 0.82f, 0.28f, hl * 1.03f, 0.16f, 0.18f, 0.38f, 0.11f, 0.12f, 0.14f, 64f, MAT_STATIC)
                acc.addBox(side * hw * 0.99f, 0.44f, -hl * 0.12f, 0.10f, 0.32f, 0.78f, 1f, 1f, 1f, 110f, MAT_PAINT)
            }
            // Roof air scoop & spine fin
            acc.addBox(0f, h * 1.08f, -hl * 0.26f, 0.22f, 0.16f, 0.56f, 1f, 1f, 1f, 110f, MAT_PAINT)
            acc.addBox(0f, h * 0.92f, -hl * 0.62f, 0.04f, 0.28f, 0.68f, 0.12f, 0.13f, 0.15f, 54f, MAT_STATIC)
        } else if (spec.id == CarClassId.CAMARO_SS) {
            // Muscle cowl hood bulge
            acc.addBox(0f, h * 0.67f, hl * 0.56f, spec.width * 0.36f, 0.09f, spec.length * 0.30f, 1f, 1f, 1f, 110f, MAT_PAINT)
        }

        // 2. Sculpted Multi-Station Lofted Main Body (smooth curved nose -> flared fenders -> waist -> rear deck)
        val frontWheelZ = hl * 0.62f
        val rearWheelZ = -hl * 0.62f
        val stations = listOf(
            BodySection(hl * 1.02f, 0.21f, noseY * 0.72f, noseY * 0.78f, hw * 0.72f, hw * 0.74f, hw * 0.46f, 0.88f),
            BodySection(hl * 0.92f, 0.20f, noseY * 0.94f, noseY * 1.04f, hw * 0.88f, hw * 0.92f, hw * 0.62f, 0.96f),
            BodySection(frontWheelZ + 0.34f, 0.22f, h * 0.62f, h * 0.66f, hw * 0.84f, hw * 0.99f, hw * 0.68f, 1.0f),
            BodySection(frontWheelZ, 0.56f, h * 0.66f, h * 0.69f, hw * 0.72f, hw * 1.02f, hw * 0.72f, 1.0f),
            BodySection(frontWheelZ - 0.36f, 0.22f, h * 0.65f, h * 0.68f, hw * 0.82f, hw * 0.98f, hw * 0.72f, 1.0f),
            BodySection(hl * 0.14f, 0.22f, h * 0.64f, h * 0.68f, hw * 0.88f, hw * 0.95f, hw * 0.74f, 0.98f),
            BodySection(-hl * 0.18f, 0.22f, h * 0.67f, h * 0.70f, hw * 0.88f, hw * 0.97f, hw * 0.74f, 0.98f),
            BodySection(rearWheelZ + 0.36f, 0.22f, h * 0.71f, h * 0.73f, hw * 0.84f, hw * 1.02f, hw * 0.74f, 1.0f),
            BodySection(rearWheelZ, 0.58f, h * 0.73f, h * 0.74f, hw * 0.72f, hw * 1.04f, hw * 0.72f, 1.0f),
            BodySection(rearWheelZ - 0.34f, 0.26f, h * 0.71f, h * 0.72f, hw * 0.84f, hw * 0.98f, hw * 0.68f, 0.96f),
            BodySection(-hl * 0.99f, 0.34f, h * 0.65f, h * 0.67f, hw * 0.84f, hw * 0.88f, hw * 0.62f, 0.92f),
        )

        for (i in 0 until stations.lastIndex) {
            val a = stations[i]
            val b = stations[i + 1]
            val c = (a.aoShade + b.aoShade) * 0.5f

            // Center Hood / Engine Deck Crown (smooth curved normals across X)
            val aCrownL = Vec3(-a.wCrown, a.yBelt + (a.yCrown - a.yBelt) * 0.5f, a.z)
            val aCrownC = Vec3(0f, a.yCrown, a.z)
            val aCrownR = Vec3(a.wCrown, a.yBelt + (a.yCrown - a.yBelt) * 0.5f, a.z)
            val bCrownL = Vec3(-b.wCrown, b.yBelt + (b.yCrown - b.yBelt) * 0.5f, b.z)
            val bCrownC = Vec3(0f, b.yCrown, b.z)
            val bCrownR = Vec3(b.wCrown, b.yBelt + (b.yCrown - b.yBelt) * 0.5f, b.z)

            val nUpL = Vec3(-0.14f, 1f, 0.08f)
            val nUpC = Vec3(0f, 1f, 0.08f)
            val nUpR = Vec3(0.14f, 1f, 0.08f)

            acc.addSmoothQuad(aCrownL, nUpL, aCrownC, nUpC, bCrownC, nUpC, bCrownL, nUpL, c, c, c, 110f, MAT_PAINT)
            acc.addSmoothQuad(aCrownC, nUpC, aCrownR, nUpR, bCrownR, nUpR, bCrownC, nUpC, c, c, c, 110f, MAT_PAINT)

            // Left & Right Fender Shoulders + Sculpted Side Doors
            for (side in listOf(-1f, 1f)) {
                val aSh = Vec3(side * a.wShoulder, a.yBelt, a.z)
                val bSh = Vec3(side * b.wShoulder, b.yBelt, b.z)
                val aCr = if (side < 0f) aCrownL else aCrownR
                val bCr = if (side < 0f) bCrownL else bCrownR
                val aLw = Vec3(side * a.wLow, a.yLow, a.z)
                val bLw = Vec3(side * b.wLow, b.yLow, b.z)

                val nShoulder = Vec3(side * 0.45f, 0.88f, 0f)
                val nCrown = Vec3(side * 0.16f, 0.98f, 0f)
                val nSideTop = Vec3(side * 0.96f, 0.25f, 0f)
                val nSideBot = Vec3(side * 0.92f, -0.22f, 0f)

                if (side > 0f) {
                    acc.addSmoothQuad(aCr, nCrown, aSh, nShoulder, bSh, nShoulder, bCr, nCrown, c, c, c, 110f, MAT_PAINT)
                    acc.addSmoothQuad(aSh, nSideTop, aLw, nSideBot, bLw, nSideBot, bSh, nSideTop, c * 0.94f, c * 0.94f, c * 0.94f, 100f, MAT_PAINT)
                } else {
                    acc.addSmoothQuad(aSh, nShoulder, aCr, nCrown, bCr, nCrown, bSh, nShoulder, c, c, c, 110f, MAT_PAINT)
                    acc.addSmoothQuad(aLw, nSideBot, aSh, nSideTop, bSh, nSideTop, bLw, nSideBot, c * 0.94f, c * 0.94f, c * 0.94f, 100f, MAT_PAINT)
                }
            }
        }

        // Front & Rear Bumper Caps
        val first = stations.first()
        val last = stations.last()
        acc.addQuad(
            Vec3(-first.wLow, first.yLow, first.z),
            Vec3(first.wLow, first.yLow, first.z),
            Vec3(first.wShoulder, first.yBelt, first.z),
            Vec3(-first.wShoulder, first.yBelt, first.z),
            0.94f, 0.94f, 0.94f, 96f, MAT_PAINT,
        )
        acc.addQuad(
            Vec3(last.wLow, last.yLow, last.z),
            Vec3(-last.wLow, last.yLow, last.z),
            Vec3(-last.wShoulder, last.yBelt, last.z),
            Vec3(last.wShoulder, last.yBelt, last.z),
            0.92f, 0.92f, 0.92f, 96f, MAT_PAINT,
        )

        // 3. Dark Recessed Wheel Wells & Curved Fender Arches around all 4 wheels
        for (wz in listOf(frontWheelZ, rearWheelZ)) {
            for (side in listOf(-1f, 1f)) {
                // Dark inner wheel well liner box
                acc.addBox(side * hw * 0.64f, 0.42f, wz, 0.46f, 0.56f, 0.86f, 0.05f, 0.05f, 0.06f, 8f, MAT_STATIC)
                // Sculpted curved fender flare lip (5-segment arch over tire)
                val archR = 0.43f
                val archW = 0.14f
                for (seg in 0 until 6) {
                    val a0 = (seg.toFloat() / 6f) * PI.toFloat()
                    val a1 = ((seg + 1).toFloat() / 6f) * PI.toFloat()
                    val y0 = 0.34f + sin(a0) * archR
                    val z0 = wz + cos(a0) * archR
                    val y1 = 0.34f + sin(a1) * archR
                    val z1 = wz + cos(a1) * archR
                    val xOut = side * hw * 1.03f
                    val xIn = side * (hw * 1.03f - archW)
                    if (side > 0f) {
                        acc.addQuad(Vec3(xIn, y0, z0), Vec3(xOut, y0, z0), Vec3(xOut, y1, z1), Vec3(xIn, y1, z1), 0.96f, 0.96f, 0.96f, 110f, MAT_PAINT)
                    } else {
                        acc.addQuad(Vec3(xOut, y0, z0), Vec3(xIn, y0, z0), Vec3(xIn, y1, z1), Vec3(xOut, y1, z1), 0.96f, 0.96f, 0.96f, 110f, MAT_PAINT)
                    }
                }
            }
        }

        // 4. Sculpted Greenhouse: Windshield + Side Glass + Painted A/B/C Pillars + Roof + Fastback Engine Louvers
        val glassFrontZ = hl * 0.36f
        val roofFrontZ = -hl * 0.04f
        val roofRearZ = -hl * 0.44f
        val glassRearZ = -hl * 0.80f

        // Windshield
        acc.addTaperedPrism(
            zFront = glassFrontZ, zRear = roofFrontZ,
            yBotFront = h * 0.64f, yTopFront = h * 0.68f, wFrontBot = hw * 0.76f, wFrontTop = hw * 0.72f,
            yBotRear = h * 0.66f, yTopRear = h * 1.05f, wRearBot = hw * 0.78f, wRearTop = hw * 0.61f,
            r = 1f, g = 1f, b = 1f, shininess = 140f, matType = MAT_GLASS,
        )
        // Roof panel (curved slightly higher at center)
        val roofMat = if (spec.id == CarClassId.APEX_R) MAT_STATIC else MAT_PAINT
        val roofCol = if (spec.id == CarClassId.APEX_R) 0.13f else 0.98f
        acc.addTaperedPrism(
            zFront = roofFrontZ, zRear = roofRearZ,
            yBotFront = h * 0.66f, yTopFront = h * 1.05f, wFrontBot = hw * 0.78f, wFrontTop = hw * 0.61f,
            yBotRear = h * 0.68f, yTopRear = h * 1.01f, wRearBot = hw * 0.76f, wRearTop = hw * 0.58f,
            r = roofCol, g = roofCol, b = roofCol, shininess = 110f, matType = roofMat,
        )
        // Side glass cabin + fastback rear glass
        acc.addTaperedPrism(
            zFront = roofRearZ, zRear = glassRearZ,
            yBotFront = h * 0.68f, yTopFront = h * 1.01f, wFrontBot = hw * 0.76f, wFrontTop = hw * 0.58f,
            yBotRear = h * 0.68f, yTopRear = h * 0.72f, wRearBot = hw * 0.68f, wRearTop = hw * 0.58f,
            r = 1f, g = 1f, b = 1f, shininess = 140f, matType = MAT_GLASS,
        )

        // Sculpted A-Pillars, B-Pillars, & Side Window Frame + Wing Mirrors
        for (side in listOf(-1f, 1f)) {
            // A-pillar strip
            acc.addQuad(
                Vec3(side * hw * 0.73f, h * 0.67f, glassFrontZ),
                Vec3(side * hw * 0.78f, h * 0.67f, glassFrontZ),
                Vec3(side * hw * 0.65f, h * 1.05f, roofFrontZ),
                Vec3(side * hw * 0.59f, h * 1.05f, roofFrontZ),
                0.98f, 0.98f, 0.98f, 100f, MAT_PAINT,
            )
            // B-pillar dark carbon divider
            acc.addBox(side * hw * 0.72f, h * 0.85f, -hl * 0.22f, 0.06f, h * 0.34f, 0.11f, 0.09f, 0.10f, 0.11f, 40f, MAT_STATIC)
            // Side intake scoop behind door
            acc.addBox(side * hw * 0.97f, h * 0.46f, -hl * 0.26f, 0.08f, 0.24f, 0.62f, 0.08f, 0.09f, 0.10f, 20f, MAT_STATIC)
            // Aerodynamic wing mirror stalk & sculpted mirror cap
            acc.addBox(side * hw * 0.92f, h * 0.69f, hl * 0.17f, 0.18f, 0.04f, 0.07f, 0.10f, 0.11f, 0.12f, 32f, MAT_STATIC)
            acc.addBox(side * hw * 1.02f, h * 0.73f, hl * 0.14f, 0.19f, 0.09f, 0.14f, 1f, 1f, 1f, 110f, MAT_PAINT)
        }

        // 5. Front Honeycomb Intake Grille, Chrome Badge & Dual LED DRL Headlights
        acc.addBox(0f, 0.31f, hl * 1.02f, spec.width * 0.52f, 0.16f, 0.05f, 0.06f, 0.07f, 0.08f, 16f, MAT_STATIC)
        acc.addBox(0f, noseY * 0.88f, hl * 0.965f, 0.12f, 0.06f, 0.03f, 0.90f, 0.92f, 0.96f, 140f, MAT_CHROME)
        for (side in listOf(-1f, 1f)) {
            acc.addBox(side * hw * 0.70f, 0.30f, hl * 0.985f, 0.28f, 0.13f, 0.06f, 0.05f, 0.06f, 0.07f, 14f, MAT_STATIC)
            acc.addBox(side * hw * 0.64f, 0.49f, hl * 0.96f, 0.34f, 0.075f, 0.11f, 1f, 1f, 1f, 80f, MAT_HEADLIGHT)
            acc.addBox(side * hw * 0.72f, 0.535f, hl * 0.93f, 0.26f, 0.028f, 0.16f, 1f, 1f, 1f, 80f, MAT_HEADLIGHT)
        }

        // 6. Rear Wraparound LED Taillights & License Plate (Spoiler & Exhaust are rendered modularly for Refit!)
        acc.addBox(0f, 0.44f, -hl * 0.992f, 0.44f, 0.13f, 0.03f, 0.88f, 0.90f, 0.94f, 40f, MAT_STATIC)
        for (side in listOf(-1f, 1f)) {
            if (spec.id == CarClassId.CAMARO_SS) {
                // Iconic triple-bar muscle taillights
                for (bar in listOf(-0.14f, 0f, 0.14f)) {
                    acc.addBox(side * hw * 0.64f + bar, h * 0.56f, -hl * 0.992f, 0.08f, 0.11f, 0.06f, 1f, 1f, 1f, 80f, MAT_TAILLIGHT)
                }
            } else {
                acc.addBox(side * hw * 0.63f, h * 0.56f, -hl * 0.992f, 0.48f, 0.085f, 0.06f, 1f, 1f, 1f, 80f, MAT_TAILLIGHT)
                acc.addBox(side * hw * 0.84f, h * 0.56f, -hl * 0.95f, 0.06f, 0.065f, 0.16f, 1f, 1f, 1f, 80f, MAT_TAILLIGHT)
            }
        }
        if (spec.id == CarClassId.APEX_R || spec.id == CarClassId.VENENO_HYPER) {
            acc.addBox(0f, h * 0.56f, -hl * 0.992f, spec.width * 0.84f, 0.035f, 0.05f, 1f, 1f, 1f, 80f, MAT_TAILLIGHT)
        }

        return SurfaceMesh(acc.toFloatArray())
    }

    /**
     * Modular Refit Spoiler/Wing mesh so the player can swap wings live in the Garage.
     */
    fun buildSpoilerMesh(spec: CarSpec, style: SpoilerStyle): SurfaceMesh {
        val acc = SurfaceAccumulator()
        val hl = spec.length * 0.5f
        val h = spec.height
        val wingZ = -hl * 0.90f

        when (style) {
            SpoilerStyle.STOCK_LIP -> {
                acc.addBox(0f, h * 0.70f, -hl * 0.95f, spec.width * 0.82f, 0.055f, 0.14f, 1f, 1f, 1f, 110f, MAT_PAINT)
            }
            SpoilerStyle.GT_WING -> {
                val wingY = h * 0.72f + spec.wingHeight
                for (side in listOf(-0.46f, 0.46f)) {
                    acc.addBox(side, h * 0.70f + spec.wingHeight * 0.5f, wingZ, 0.05f, spec.wingHeight, 0.24f, 0.11f, 0.12f, 0.13f, 24f, MAT_STATIC)
                }
                acc.addBox(0f, wingY, wingZ, spec.width * 0.98f, 0.055f, 0.34f, 0.12f, 0.13f, 0.15f, 52f, MAT_STATIC)
                for (side in listOf(-1f, 1f)) {
                    acc.addBox(side * spec.width * 0.49f, wingY, wingZ, 0.04f, 0.24f, 0.38f, 1f, 1f, 1f, 110f, MAT_PAINT)
                }
            }
            SpoilerStyle.HYPER_CARBON -> {
                val wingY = h * 0.74f + spec.wingHeight * 1.18f
                for (side in listOf(-0.52f, 0.52f)) {
                    acc.addBox(side, h * 0.70f + spec.wingHeight * 0.60f, wingZ, 0.06f, spec.wingHeight * 1.18f, 0.28f, 0.10f, 0.11f, 0.13f, 40f, MAT_STATIC)
                }
                acc.addBox(0f, wingY, wingZ, spec.width * 1.05f, 0.05f, 0.36f, 0.10f, 0.11f, 0.14f, 64f, MAT_STATIC)
                acc.addBox(0f, wingY - 0.11f, wingZ + 0.06f, spec.width * 0.92f, 0.04f, 0.24f, 1f, 1f, 1f, 110f, MAT_PAINT)
                for (side in listOf(-1f, 1f)) {
                    acc.addBox(side * spec.width * 0.525f, wingY - 0.02f, wingZ, 0.045f, 0.30f, 0.42f, 0.12f, 0.13f, 0.15f, 52f, MAT_STATIC)
                }
            }
        }
        return SurfaceMesh(acc.toFloatArray())
    }

    /**
     * Modular Refit Exhaust mesh (`Dual Chrome`, `Quad Titanium`, `Center Jet`).
     */
    fun buildExhaustMesh(spec: CarSpec, style: ExhaustStyle): SurfaceMesh {
        val acc = SurfaceAccumulator()
        val hl = spec.length * 0.5f
        when (style) {
            ExhaustStyle.DUAL_CHROME -> {
                for (ex in listOf(-0.54f, 0.54f)) {
                    acc.addBox(ex, 0.27f, -hl * 1.015f, 0.15f, 0.11f, 0.18f, 0.86f, 0.89f, 0.94f, 130f, MAT_CHROME)
                }
            }
            ExhaustStyle.QUAD_TITANIUM -> {
                for (ex in listOf(-0.62f, -0.44f, 0.44f, 0.62f)) {
                    acc.addBox(ex, 0.27f, -hl * 1.02f, 0.11f, 0.095f, 0.18f, 0.80f, 0.85f, 0.92f, 130f, MAT_CHROME)
                    acc.addBox(ex, 0.27f, -hl * 1.06f, 0.09f, 0.08f, 0.04f, 1.0f, 0.28f, 0.35f, 80f, MAT_TAILLIGHT)
                }
            }
            ExhaustStyle.CENTER_HYPER -> {
                for (ex in listOf(-0.18f, 0f, 0.18f)) {
                    acc.addBox(ex, 0.31f, -hl * 1.025f, 0.13f, 0.11f, 0.20f, 0.88f, 0.90f, 0.95f, 140f, MAT_CHROME)
                }
            }
        }
        return SurfaceMesh(acc.toFloatArray())
    }

    /**
     * Modular Racing Livery & Carbon Aero Trim overlay mesh.
     */
    fun buildLiveryOverlayMesh(spec: CarSpec, style: LiveryStyle): SurfaceMesh {
        val acc = SurfaceAccumulator()
        if (style == LiveryStyle.SOLID_GLOSS) {
            return SurfaceMesh(floatArrayOf())
        }
        val hl = spec.length * 0.5f
        val hw = spec.width * 0.5f
        val h = spec.height
        val noseY = 0.24f + spec.noseSlope

        when (style) {
            LiveryStyle.RACING_STRIPES -> {
                for (sx in listOf(-0.18f, 0.18f)) {
                    acc.addBox(sx, noseY * 0.94f, hl * 0.66f, 0.12f, 0.03f, spec.length * 0.32f, 0.96f, 0.97f, 0.99f, 110f, MAT_STATIC)
                    acc.addBox(sx, h * 1.055f, -hl * 0.24f, 0.12f, 0.025f, spec.length * 0.21f, 0.96f, 0.97f, 0.99f, 110f, MAT_STATIC)
                    acc.addBox(sx, h * 0.72f, -hl * 0.86f, 0.12f, 0.03f, spec.length * 0.12f, 0.96f, 0.97f, 0.99f, 110f, MAT_STATIC)
                }
            }
            LiveryStyle.TWO_TONE_AERO -> {
                // Center carbon hood + side skirt aero accent stripe
                acc.addBox(0f, noseY * 0.94f, hl * 0.66f, spec.width * 0.34f, 0.03f, spec.length * 0.30f, 0.10f, 0.11f, 0.13f, 64f, MAT_STATIC)
                for (side in listOf(-1f, 1f)) {
                    acc.addBox(side * hw * 0.985f, 0.20f, 0f, 0.06f, 0.06f, spec.length * 0.44f, 0.06f, 0.88f, 1.0f, 60f, MAT_NEON)
                }
            }
            LiveryStyle.SOLID_GLOSS -> Unit
        }
        return SurfaceMesh(acc.toFloatArray())
    }

    /**
     * Builds a realistic 3D wheel: curved rubber tire shoulders, 10-spoke machined alloy rim,
     * ventilated metallic brake disc, and crimson brake caliper.
     */
    fun buildWheelMesh(style: WheelStyle = WheelStyle.ALLOY_SILVER, radius: Float = 0.36f, width: Float = 0.29f): SurfaceMesh {
        val acc = SurfaceAccumulator()
        val segments = 22
        val hw = width * 0.5f
        val treadHw = width * 0.42f
        val rimR = radius * 0.66f
        val shoulderR = radius * 0.93f

        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2.0 * PI).toFloat()
            val a1 = ((i + 1).toFloat() / segments) * (2.0 * PI).toFloat()
            val y0 = cos(a0); val z0 = sin(a0)
            val y1 = cos(a1); val z1 = sin(a1)

            // Center flat rubber tread
            acc.addQuad(
                Vec3(-treadHw, y0 * radius, z0 * radius),
                Vec3(treadHw, y0 * radius, z0 * radius),
                Vec3(treadHw, y1 * radius, z1 * radius),
                Vec3(-treadHw, y1 * radius, z1 * radius),
                0.09f, 0.095f, 0.11f, 14f, MAT_STATIC,
            )
            // Curved tire shoulders (left & right)
            acc.addQuad(
                Vec3(treadHw, y0 * radius, z0 * radius),
                Vec3(hw, y0 * shoulderR, z0 * shoulderR),
                Vec3(hw, y1 * shoulderR, z1 * shoulderR),
                Vec3(treadHw, y1 * radius, z1 * radius),
                0.11f, 0.115f, 0.13f, 16f, MAT_STATIC,
            )
            acc.addQuad(
                Vec3(-hw, y0 * shoulderR, z0 * shoulderR),
                Vec3(-treadHw, y0 * radius, z0 * radius),
                Vec3(-treadHw, y1 * radius, z1 * radius),
                Vec3(-hw, y1 * shoulderR, z1 * shoulderR),
                0.11f, 0.115f, 0.13f, 16f, MAT_STATIC,
            )

            // Sidewalls
            acc.addQuad(
                Vec3(hw, y0 * rimR, z0 * rimR),
                Vec3(hw, y1 * rimR, z1 * rimR),
                Vec3(hw, y1 * shoulderR, z1 * shoulderR),
                Vec3(hw, y0 * shoulderR, z0 * shoulderR),
                0.13f, 0.135f, 0.15f, 20f, MAT_STATIC,
            )
            acc.addQuad(
                Vec3(-hw, y1 * rimR, z1 * rimR),
                Vec3(-hw, y0 * rimR, z0 * rimR),
                Vec3(-hw, y0 * shoulderR, z0 * shoulderR),
                Vec3(-hw, y1 * shoulderR, z1 * shoulderR),
                0.13f, 0.135f, 0.15f, 20f, MAT_STATIC,
            )

            // Deep concave machined alloy barrel
            acc.addQuad(
                Vec3(-hw * 0.88f, y0 * rimR, z0 * rimR),
                Vec3(hw * 0.88f, y0 * rimR, z0 * rimR),
                Vec3(hw * 0.88f, y1 * rimR, z1 * rimR),
                Vec3(-hw * 0.88f, y1 * rimR, z1 * rimR),
                style.r * 0.42f, style.g * 0.42f, style.b * 0.45f, 110f, MAT_CHROME,
            )

            // Inner metallic ventilated brake disc rotor
            val rotorR = rimR * 0.78f
            val innerDiscR = 0.08f
            for (dx in listOf(-hw * 0.32f, hw * 0.32f)) {
                acc.addQuad(
                    Vec3(dx, y0 * innerDiscR, z0 * innerDiscR),
                    Vec3(dx, y1 * innerDiscR, z1 * innerDiscR),
                    Vec3(dx, y1 * rotorR, z1 * rotorR),
                    Vec3(dx, y0 * rotorR, z0 * rotorR),
                    0.56f, 0.59f, 0.64f, 120f, MAT_CHROME,
                )
            }
        }

        // 10-spoke Y-split machined alloy spokes
        for (spoke in 0 until 10) {
            val angle = (spoke.toFloat() / 10f) * (2.0 * PI).toFloat()
            val dirY = cos(angle)
            val dirZ = sin(angle)
            val perpY = -dirZ * 0.022f
            val perpZ = dirY * 0.022f
            val innerR = 0.055f
            for (sx in listOf(-hw * 0.86f, hw * 0.86f)) {
                val p1 = Vec3(sx, dirY * innerR - perpY, dirZ * innerR - perpZ)
                val p2 = Vec3(sx, dirY * innerR + perpY, dirZ * innerR + perpZ)
                val p3 = Vec3(sx, dirY * rimR + perpY, dirZ * rimR + perpZ)
                val p4 = Vec3(sx, dirY * rimR - perpY, dirZ * rimR - perpZ)
                if (sx > 0) {
                    acc.addQuad(p1, p4, p3, p2, style.r, style.g, style.b, 130f, MAT_CHROME)
                } else {
                    acc.addQuad(p1, p2, p3, p4, style.r, style.g, style.b, 130f, MAT_CHROME)
                }
            }
        }
        // Center lock hub + crimson brake caliper accent
        acc.addBox(0f, 0f, 0f, width * 0.94f, 0.11f, 0.11f, 0.88f, 0.14f, 0.18f, 90f, MAT_STATIC)
        acc.addBox(0f, 0.14f, 0.08f, width * 0.45f, 0.10f, 0.14f, 0.92f, 0.12f, 0.16f, 70f, MAT_STATIC)

        return SurfaceMesh(acc.toFloatArray())
    }

    /**
     * Builds the procedural urban asphalt road surface mesh along the closed track spline.
     */
    fun buildTrackRoadMesh(track: TrackSpline): RoadMesh {
        val samples = track.samples
        val count = samples.size
        val hw = track.roadHalfWidth
        val floats = ArrayList<Float>(count * 6 * RoadMesh.FLOATS_PER_VERTEX)

        fun pushVertex(pos: Vec3, norm: Vec3, u: Float, v: Float) {
            floats.add(pos.x); floats.add(pos.y + 0.03f); floats.add(pos.z)
            floats.add(norm.x); floats.add(norm.y); floats.add(norm.z)
            floats.add(u); floats.add(v)
        }

        for (i in 0 until count) {
            val s0 = samples[i]
            val nextIdx = (i + 1) % count
            val s1 = samples[nextIdx]
            val v0 = s0.distance
            val v1 = if (nextIdx == 0) track.totalLength else s1.distance

            val l0 = s0.position - s0.right * hw
            val r0 = s0.position + s0.right * hw
            val l1 = s1.position - s1.right * hw
            val r1 = s1.position + s1.right * hw

            pushVertex(l0, s0.up, -1f, v0)
            pushVertex(r0, s0.up, 1f, v0)
            pushVertex(r1, s1.up, 1f, v1)
            pushVertex(l0, s0.up, -1f, v0)
            pushVertex(r1, s1.up, 1f, v1)
            pushVertex(l1, s1.up, -1f, v1)
        }

        return RoadMesh(floats.toFloatArray())
    }

    /**
     * Builds the procedural urban asphalt road surface mesh for the Express Shortcut Lane.
     */
    fun buildShortcutRoadMesh(track: TrackSpline): RoadMesh {
        val samples = track.shortcutSamples
        val hw = track.shortcutHalfWidth
        val floats = ArrayList<Float>((samples.size - 1) * 6 * RoadMesh.FLOATS_PER_VERTEX)

        fun pushVertex(pos: Vec3, norm: Vec3, u: Float, v: Float) {
            floats.add(pos.x); floats.add(pos.y + 0.036f); floats.add(pos.z)
            floats.add(norm.x); floats.add(norm.y); floats.add(norm.z)
            floats.add(u); floats.add(v)
        }

        for (i in 0 until samples.size - 1) {
            val s0 = samples[i]
            val s1 = samples[i + 1]
            // Offset v by +40f so the Start/Finish checker pattern does not draw inside shortcut
            val v0 = s0.distance + 40f
            val v1 = s1.distance + 40f

            val l0 = s0.position - s0.right * hw
            val r0 = s0.position + s0.right * hw
            val l1 = s1.position - s1.right * hw
            val r1 = s1.position + s1.right * hw

            pushVertex(l0, s0.up, -1f, v0)
            pushVertex(r0, s0.up, 1f, v0)
            pushVertex(r1, s1.up, 1f, v1)
            pushVertex(l0, s0.up, -1f, v0)
            pushVertex(r1, s1.up, 1f, v1)
            pushVertex(l1, s1.up, -1f, v1)
        }

        return RoadMesh(floats.toFloatArray())
    }

    /**
     * Builds a 3D spiked naval/road hazard bomb mesh centered at origin (radius ~0.58m).
     */
    fun buildBombMesh(): SurfaceMesh {
        val acc = SurfaceAccumulator()
        val r = 0.48f

        // Core dark metallic octahedron
        val top = Vec3(0f, r, 0f)
        val bot = Vec3(0f, -r, 0f)
        val px = Vec3(r, 0f, 0f)
        val nx = Vec3(-r, 0f, 0f)
        val pz = Vec3(0f, 0f, r)
        val nz = Vec3(0f, 0f, -r)

        acc.addTriangle(top, pz, px, 0.14f, 0.15f, 0.18f, 80f, MAT_CHROME)
        acc.addTriangle(top, px, nz, 0.14f, 0.15f, 0.18f, 80f, MAT_CHROME)
        acc.addTriangle(top, nz, nx, 0.14f, 0.15f, 0.18f, 80f, MAT_CHROME)
        acc.addTriangle(top, nx, pz, 0.14f, 0.15f, 0.18f, 80f, MAT_CHROME)

        acc.addTriangle(bot, px, pz, 0.10f, 0.11f, 0.14f, 80f, MAT_CHROME)
        acc.addTriangle(bot, nz, px, 0.10f, 0.11f, 0.14f, 80f, MAT_CHROME)
        acc.addTriangle(bot, nx, nz, 0.10f, 0.11f, 0.14f, 80f, MAT_CHROME)
        acc.addTriangle(bot, pz, nx, 0.10f, 0.11f, 0.14f, 80f, MAT_CHROME)

        // Glowing amber caution band & metallic casing
        acc.addBox(0f, 0f, 0f, r * 1.62f, 0.16f, r * 1.62f, 1.0f, 0.58f, 0.08f, 60f, MAT_NEON)
        // Protruding hazard spikes + glowing red detonator tips
        acc.addBox(0f, 0f, 0f, r * 2.45f, 0.14f, 0.14f, 0.55f, 0.58f, 0.65f, 90f, MAT_CHROME)
        acc.addBox(0f, 0f, 0f, 0.14f, 0.14f, r * 2.45f, 0.55f, 0.58f, 0.65f, 90f, MAT_CHROME)
        acc.addBox(0f, 0.20f, 0f, 0.14f, r * 2.15f, 0.14f, 0.55f, 0.58f, 0.65f, 90f, MAT_CHROME)

        // Glowing crimson top & side warning beacons
        acc.addBox(0f, r + 0.18f, 0f, 0.22f, 0.20f, 0.22f, 1.0f, 0.12f, 0.15f, 60f, MAT_TAILLIGHT)
        acc.addBox(r + 0.12f, 0f, 0f, 0.16f, 0.16f, 0.16f, 1.0f, 0.12f, 0.15f, 60f, MAT_TAILLIGHT)
        acc.addBox(-r - 0.12f, 0f, 0f, 0.16f, 0.16f, 0.16f, 1.0f, 0.12f, 0.15f, 60f, MAT_TAILLIGHT)
        acc.addBox(0f, 0f, r + 0.12f, 0.16f, 0.16f, 0.16f, 1.0f, 0.12f, 0.15f, 60f, MAT_TAILLIGHT)
        acc.addBox(0f, 0f, -r - 0.12f, 0.16f, 0.16f, 0.16f, 1.0f, 0.12f, 0.15f, 60f, MAT_TAILLIGHT)

        return SurfaceMesh(acc.toFloatArray())
    }

    /**
     * Builds a dense 3D Downtown City around the entire driving circuit:
     * concrete sidewalks, curbs, streetlamps, neon billboards, skyscrapers & mid-rise
     * buildings with procedural lit windows, glass pedestrian skybridge, shortcut lane,
     * 3D jump ramps, and skyline ring.
     */
    fun buildTrackPropsMesh(track: TrackSpline, terrainGround: FloatArray): SurfaceMesh {
        val acc = SurfaceAccumulator()
        val samples = track.samples
        val count = samples.size
        val hw = track.roadHalfWidth
        val bo = track.barrierOffset

        // 1. Wide Urban Concrete Ground Plane under the city
        val cx = (track.minX + track.maxX) * 0.5f
        val cz = (track.minZ + track.maxZ) * 0.5f
        val groundSpan = 1400f
        acc.addQuad(
            Vec3(cx - groundSpan, -0.05f, cz + groundSpan),
            Vec3(cx + groundSpan, -0.05f, cz + groundSpan),
            Vec3(cx + groundSpan, -0.05f, cz - groundSpan),
            Vec3(cx - groundSpan, -0.05f, cz - groundSpan),
            terrainGround[0], terrainGround[1], terrainGround[2],
            12f, MAT_STATIC,
        )

        // 2. Elevated Concrete Sidewalks, Street Curbs, Safety Barriers & Urban Streetlights
        for (i in 0 until count) {
            val s0 = samples[i]
            val s1 = samples[(i + 1) % count]

            for (side in listOf(-1f, 1f)) {
                if (track.isMainBarrierOpenAt(i, side)) {
                    // Leave junction open for the Express Shortcut Lane!
                    continue
                }

                // Raised concrete street curb step
                val curbIn0 = s0.position + s0.right * (side * hw) + Vec3(0f, 0.02f, 0f)
                val curbIn1 = s1.position + s1.right * (side * hw) + Vec3(0f, 0.02f, 0f)
                val curbTop0 = s0.position + s0.right * (side * (hw + 0.35f)) + Vec3(0f, 0.18f, 0f)
                val curbTop1 = s1.position + s1.right * (side * (hw + 0.35f)) + Vec3(0f, 0.18f, 0f)
                val sidewalkOut0 = s0.position + s0.right * (side * (bo + 7.0f)) + Vec3(0f, 0.18f, 0f)
                val sidewalkOut1 = s1.position + s1.right * (side * (bo + 7.0f)) + Vec3(0f, 0.18f, 0f)
                val dropOut0 = Vec3(sidewalkOut0.x, -0.05f, sidewalkOut0.z)
                val dropOut1 = Vec3(sidewalkOut1.x, -0.05f, sidewalkOut1.z)

                val curbR = if (abs(s0.curvature) > 0.20f && i % 2 == 0) 0.85f else 0.45f
                val curbG = if (abs(s0.curvature) > 0.20f && i % 2 == 0) 0.16f else 0.46f
                val curbB = if (abs(s0.curvature) > 0.20f && i % 2 == 0) 0.20f else 0.49f

                if (side > 0f) {
                    acc.addQuad(curbIn0, curbTop0, curbTop1, curbIn1, curbR, curbG, curbB, 18f, MAT_STATIC)
                    acc.addQuad(curbTop0, sidewalkOut0, sidewalkOut1, curbTop1, 0.30f, 0.31f, 0.35f, 16f, MAT_STATIC)
                    acc.addQuad(sidewalkOut0, dropOut0, dropOut1, sidewalkOut1, 0.20f, 0.21f, 0.24f, 10f, MAT_STATIC)
                } else {
                    acc.addQuad(curbTop0, curbIn0, curbIn1, curbTop1, curbR, curbG, curbB, 18f, MAT_STATIC)
                    acc.addQuad(sidewalkOut0, curbTop0, curbTop1, sidewalkOut1, 0.30f, 0.31f, 0.35f, 16f, MAT_STATIC)
                    acc.addQuad(dropOut0, sidewalkOut0, sidewalkOut1, dropOut1, 0.20f, 0.21f, 0.24f, 10f, MAT_STATIC)
                }

                // Sleek urban metal street guardrail along sidewalk edge
                val bBot0 = s0.position + s0.right * (side * bo) + Vec3(0f, 0.32f, 0f)
                val bTop0 = s0.position + s0.right * (side * bo) + Vec3(0f, 0.78f, 0f)
                val bBot1 = s1.position + s1.right * (side * bo) + Vec3(0f, 0.32f, 0f)
                val bTop1 = s1.position + s1.right * (side * bo) + Vec3(0f, 0.78f, 0f)

                val railCol = if (abs(s0.curvature) > 0.26f && i % 2 == 0) floatArrayOf(0.88f, 0.20f, 0.24f) else floatArrayOf(0.42f, 0.45f, 0.50f)
                if (side > 0f) {
                    acc.addQuad(bBot0, bTop0, bTop1, bBot1, railCol[0], railCol[1], railCol[2], 64f, MAT_STATIC)
                } else {
                    acc.addQuad(bTop0, bBot0, bBot1, bTop1, railCol[0], railCol[1], railCol[2], 64f, MAT_STATIC)
                }

                if (i % 2 == 0) {
                    val pBase = s0.position + s0.right * (side * (bo + 0.16f))
                    acc.addBox(pBase.x, pBase.y + 0.40f, pBase.z, 0.16f, 0.80f, 0.16f, 0.22f, 0.24f, 0.28f, 32f, MAT_STATIC)
                }
            }

            // Tall Urban Boulevard Streetlights every 6 samples
            if (i % 6 == 0) {
                for (side in listOf(-1f, 1f)) {
                    if (track.isMainBarrierOpenAt(i, side)) continue
                    if ((i / 6 + (if (side > 0) 0 else 1)) % 2 != 0) continue
                    val poleBase = s0.position + s0.right * (side * (bo + 1.15f))
                    val poleH = 6.8f
                    acc.addBox(poleBase.x, poleBase.y + poleH * 0.5f, poleBase.z, 0.20f, poleH, 0.20f, 0.20f, 0.22f, 0.26f, 48f, MAT_STATIC)
                    val armCenter = poleBase - s0.right * (side * 1.15f) + Vec3(0f, poleH, 0f)
                    acc.addOrientedBox(armCenter, s0.forward, s0.right, 2.3f, 0.14f, 0.22f, 0.22f, 0.24f, 0.28f, 48f, MAT_STATIC)
                    val lampHead = poleBase - s0.right * (side * 2.15f) + Vec3(0f, poleH - 0.10f, 0f)
                    acc.addOrientedBox(lampHead, s0.forward, s0.right, 0.85f, 0.14f, 0.45f, 1.0f, 0.93f, 0.78f, 60f, MAT_NEON)
                }
            }

            // Urban Sidewalk Trees in concrete planters along wide sections
            if (i % 7 == 0) {
                val treeSide = if (i % 14 == 0) 1f else -1f
                val tPos = s0.position + s0.right * (treeSide * (bo + 3.2f))
                val nearProj = track.projectPoint(tPos.x, tPos.z)
                val nearSc = track.projectShortcut(tPos.x, tPos.z)
                if (nearProj.distanceSquared > (bo + 2.2f) * (bo + 2.2f) &&
                    nearSc.distanceSquared > (track.shortcutBarrierOffset + 2.4f) * (track.shortcutBarrierOffset + 2.4f)
                ) {
                    val baseY = tPos.y + 0.18f
                    acc.addBox(tPos.x, baseY + 0.22f, tPos.z, 1.5f, 0.45f, 1.5f, 0.45f, 0.47f, 0.50f, 16f, MAT_STATIC)
                    acc.addBox(tPos.x, baseY + 1.5f, tPos.z, 0.36f, 2.5f, 0.36f, 0.30f, 0.20f, 0.14f, 8f, MAT_STATIC)
                    addPyramidCone(acc, Vec3(tPos.x, baseY + 2.5f, tPos.z), 1.75f, 3.0f, 0.12f, 0.36f, 0.17f)
                }
            }
        }

        // 2B. Express Shortcut Side-Road Curbs, Cyan Guardrails & Neon Entrance/Exit Gates
        val scSamples = track.shortcutSamples
        val scHw = track.shortcutHalfWidth
        val scBo = track.shortcutBarrierOffset
        for (i in 4 until scSamples.size - 5) {
            val s0 = scSamples[i]
            val s1 = scSamples[i + 1]
            for (side in listOf(-1f, 1f)) {
                val curbIn0 = s0.position + s0.right * (side * scHw) + Vec3(0f, 0.02f, 0f)
                val curbIn1 = s1.position + s1.right * (side * scHw) + Vec3(0f, 0.02f, 0f)
                val curbTop0 = s0.position + s0.right * (side * (scHw + 0.30f)) + Vec3(0f, 0.16f, 0f)
                val curbTop1 = s1.position + s1.right * (side * (scHw + 0.30f)) + Vec3(0f, 0.16f, 0f)
                val swOut0 = s0.position + s0.right * (side * (scBo + 4.5f)) + Vec3(0f, 0.16f, 0f)
                val swOut1 = s1.position + s1.right * (side * (scBo + 4.5f)) + Vec3(0f, 0.16f, 0f)
                val drop0 = Vec3(swOut0.x, -0.05f, swOut0.z)
                val drop1 = Vec3(swOut1.x, -0.05f, swOut1.z)

                val cR = if (i % 2 == 0) 0.08f else 0.38f
                val cG = if (i % 2 == 0) 0.80f else 0.42f
                val cB = if (i % 2 == 0) 0.96f else 0.46f
                if (side > 0f) {
                    acc.addQuad(curbIn0, curbTop0, curbTop1, curbIn1, cR, cG, cB, 20f, MAT_STATIC)
                    acc.addQuad(curbTop0, swOut0, swOut1, curbTop1, 0.28f, 0.30f, 0.34f, 14f, MAT_STATIC)
                    acc.addQuad(swOut0, drop0, drop1, swOut1, 0.18f, 0.20f, 0.23f, 10f, MAT_STATIC)
                } else {
                    acc.addQuad(curbTop0, curbIn0, curbIn1, curbTop1, cR, cG, cB, 20f, MAT_STATIC)
                    acc.addQuad(swOut0, curbTop0, curbTop1, swOut1, 0.28f, 0.30f, 0.34f, 14f, MAT_STATIC)
                    acc.addQuad(drop0, swOut0, swOut1, drop1, 0.18f, 0.20f, 0.23f, 10f, MAT_STATIC)
                }

                val bBot0 = s0.position + s0.right * (side * scBo) + Vec3(0f, 0.30f, 0f)
                val bTop0 = s0.position + s0.right * (side * scBo) + Vec3(0f, 0.74f, 0f)
                val bBot1 = s1.position + s1.right * (side * scBo) + Vec3(0f, 0.30f, 0f)
                val bTop1 = s1.position + s1.right * (side * scBo) + Vec3(0f, 0.74f, 0f)
                if (side > 0f) {
                    acc.addQuad(bBot0, bTop0, bTop1, bBot1, 0.15f, 0.72f, 0.92f, 52f, MAT_STATIC)
                } else {
                    acc.addQuad(bTop0, bBot0, bBot1, bTop1, 0.15f, 0.72f, 0.92f, 52f, MAT_STATIC)
                }
            }
        }

        // Glowing Cyan Shortcut Entrance & Exit Gantries
        for (gateSampleIdx in listOf(4, scSamples.size - 5)) {
            val gs = scSamples[gateSampleIdx.coerceIn(scSamples.indices)]
            val glPillar = gs.position - gs.right * (scBo + 0.4f)
            val grPillar = gs.position + gs.right * (scBo + 0.4f)
            acc.addBox(glPillar.x, glPillar.y + 3.0f, glPillar.z, 0.75f, 6.0f, 0.75f, 0.24f, 0.27f, 0.32f, 64f, MAT_CHROME)
            acc.addBox(grPillar.x, grPillar.y + 3.0f, grPillar.z, 0.75f, 6.0f, 0.75f, 0.24f, 0.27f, 0.32f, 64f, MAT_CHROME)
            val beamPos = gs.position + Vec3(0f, 5.75f, 0f)
            acc.addOrientedBox(beamPos, gs.forward, gs.right, (scBo + 0.8f) * 2f, 0.75f, 0.75f, 0.20f, 0.24f, 0.29f, 64f, MAT_CHROME)
            acc.addOrientedBox(beamPos - gs.forward * 0.40f, gs.forward, gs.right, (scBo - 0.5f) * 2f, 0.42f, 0.14f, 0.05f, 0.90f, 1.0f, 60f, MAT_NEON)
            acc.addOrientedBox(beamPos + gs.forward * 0.40f, gs.forward, gs.right, (scBo - 0.5f) * 2f, 0.42f, 0.14f, 1.0f, 0.72f, 0.10f, 60f, MAT_NEON)
        }

        // 2C. 3D High-Launch Jump Ramps
        for (ramp in track.jumpRamps) {
            val fwd = Vec3(ramp.fwdX, 0f, ramp.fwdZ)
            val right = Vec3(ramp.rightX, 0f, ramp.rightZ)
            val center = Vec3(ramp.x, ramp.y, ramp.z)
            val hwRamp = ramp.width * 0.5f
            val hlRamp = ramp.length * 0.5f
            val hRamp = ramp.height

            val bl = center - fwd * hlRamp - right * hwRamp + Vec3(0f, 0.03f, 0f)
            val br = center - fwd * hlRamp + right * hwRamp + Vec3(0f, 0.03f, 0f)
            val flBot = center + fwd * hlRamp - right * hwRamp + Vec3(0f, 0.03f, 0f)
            val frBot = center + fwd * hlRamp + right * hwRamp + Vec3(0f, 0.03f, 0f)
            val flTop = center + fwd * hlRamp - right * hwRamp + Vec3(0f, hRamp, 0f)
            val frTop = center + fwd * hlRamp + right * hwRamp + Vec3(0f, hRamp, 0f)

            // Main steel ramp deck & front support wall
            acc.addQuad(bl, br, frTop, flTop, 0.22f, 0.25f, 0.30f, 52f, MAT_STATIC)
            acc.addQuad(flBot, frBot, frTop, flTop, 1.0f, 0.65f, 0.08f, 60f, MAT_NEON)
            // Left & right triangular wedge sides
            acc.addTriangle(bl, flTop, flBot, 0.16f, 0.18f, 0.22f, 24f, MAT_STATIC)
            acc.addTriangle(br, frBot, frTop, 0.16f, 0.18f, 0.22f, 24f, MAT_STATIC)

            // Glowing chevron launch strips along the ramp surface
            for (stepIdx in 1..4) {
                val u = stepIdx / 4.5f
                val stripPos = center + fwd * (-hlRamp + u * ramp.length) + Vec3(0f, u * hRamp + 0.06f, 0f)
                val colR = if (stepIdx == 4) 0.06f else 1.0f
                val colG = if (stepIdx == 4) 0.92f else 0.72f
                val colB = if (stepIdx == 4) 1.0f else 0.10f
                acc.addOrientedBox(stripPos, fwd, right, ramp.width * 0.76f, 0.06f, 0.48f, colR, colG, colB, 60f, MAT_NEON)
            }
            // Side neon guide bars
            for (sSide in listOf(-1f, 1f)) {
                val s0 = center - fwd * hlRamp + right * (sSide * (hwRamp - 0.14f)) + Vec3(0f, 0.16f, 0f)
                val s1 = center + fwd * hlRamp + right * (sSide * (hwRamp - 0.14f)) + Vec3(0f, hRamp + 0.16f, 0f)
                val railMid = (s0 + s1) * 0.5f
                val slopeDir = (s1 - s0).normalized()
                val slopeRight = slopeDir.cross(Vec3(0f, 1f, 0f)).normalized()
                acc.addOrientedBox(railMid, slopeDir, slopeRight, 0.20f, 0.22f, ramp.length, 1.0f, 0.62f, 0.08f, 60f, MAT_NEON)
            }
        }

        // 3. Roadside Downtown Buildings & Skyscrapers lining BOTH sides of the streets
        val buildingPalettes = listOf(
            floatArrayOf(0.24f, 0.29f, 0.36f), // Steel blue tower
            floatArrayOf(0.38f, 0.34f, 0.31f), // Warm sandstone / brick
            floatArrayOf(0.22f, 0.23f, 0.27f), // Charcoal granite
            floatArrayOf(0.30f, 0.35f, 0.40f), // Curtain-wall slate glass
            floatArrayOf(0.42f, 0.38f, 0.34f), // Limestone high-rise
        )
        val neonColors = listOf(
            floatArrayOf(0.05f, 0.88f, 1.0f),  // Electric cyan
            floatArrayOf(1.0f, 0.18f, 0.35f),  // Racing crimson
            floatArrayOf(1.0f, 0.72f, 0.10f),  // Warm gold
        )

        val placedBuildings = ArrayList<Triple<Float, Float, Float>>() // x, z, radius

        fun tryPlaceBuilding(
            bx: Float, bz: Float,
            fwd: Vec3, right: Vec3,
            bw: Float, bd: Float, bh: Float,
            seed: Int,
            withBillboard: Boolean,
        ) {
            val halfDiag = sqrt(bw * bw + bd * bd) * 0.5f
            val proj = track.projectPoint(bx, bz)
            val safeClearance = bo + halfDiag + 3.2f
            if (proj.distanceSquared < safeClearance * safeClearance) return

            val scProj = track.projectShortcut(bx, bz)
            val scClearance = scBo + halfDiag + 3.2f
            if (scProj.distanceSquared < scClearance * scClearance) return

            for ((ox, oz, oRad) in placedBuildings) {
                val dx = bx - ox
                val dz = bz - oz
                val minSep = halfDiag + oRad - 1.0f
                if (dx * dx + dz * dz < minSep * minSep) return
            }

            placedBuildings.add(Triple(bx, bz, halfDiag))
            val pal = buildingPalettes[abs(seed) % buildingPalettes.size]
            val baseY = -0.05f

            // Main architectural tower shaft
            acc.addOrientedBox(
                center = Vec3(bx, baseY + bh * 0.5f, bz),
                forward = fwd,
                right = right,
                sx = bw, sy = bh, sz = bd,
                r = pal[0], g = pal[1], b = pal[2],
                shininess = 64f, matType = MAT_BUILDING,
            )

            // Stepped upper crown setback on tall skyscrapers
            if (bh > 32f) {
                val topH = bh * 0.24f
                acc.addOrientedBox(
                    center = Vec3(bx, baseY + bh + topH * 0.5f, bz),
                    forward = fwd,
                    right = right,
                    sx = bw * 0.70f, sy = topH, sz = bd * 0.70f,
                    r = pal[0] * 1.08f, g = pal[1] * 1.08f, b = pal[2] * 1.08f,
                    shininess = 72f, matType = MAT_BUILDING,
                )
                // Glowing rooftop beacon / spire
                val neon = neonColors[abs(seed) % neonColors.size]
                acc.addBox(bx, baseY + bh + topH + 3.0f, bz, 0.45f, 6.0f, 0.45f, 0.7f, 0.75f, 0.8f, 80f, MAT_CHROME)
                acc.addBox(bx, baseY + bh + topH + 6.2f, bz, 0.8f, 0.8f, 0.8f, neon[0], neon[1], neon[2], 60f, MAT_NEON)
            } else {
                // Rooftop HVAC unit on mid-rise buildings
                acc.addOrientedBox(
                    center = Vec3(bx, baseY + bh + 1.1f, bz),
                    forward = fwd, right = right,
                    sx = bw * 0.42f, sy = 2.2f, sz = bd * 0.42f,
                    r = 0.28f, g = 0.30f, b = 0.33f,
                    shininess = 16f, matType = MAT_STATIC,
                )
            }

            // Glowing street-facing Neon Sign / Billboard on ground-floor canopy
            if (withBillboard) {
                val neon = neonColors[abs(seed + 1) % neonColors.size]
                val signCenter = Vec3(bx, baseY + 5.2f, bz) - right * (bd * 0.52f)
                acc.addOrientedBox(
                    center = signCenter,
                    forward = fwd, right = right,
                    sx = bw * 0.55f, sy = 1.6f, sz = 0.35f,
                    r = neon[0], g = neon[1], b = neon[2],
                    shininess = 60f, matType = MAT_NEON,
                )
            }
        }

        // Place dense street-aligned buildings along both sides of the circuit
        for (i in 0 until count step 4) {
            val s = samples[i]
            for (side in listOf(-1f, 1f)) {
                val seed = i * 31 + if (side > 0) 7 else 19
                val bw = 13f + (abs(seed * 7) % 9).toFloat()
                val bd = 13f + (abs(seed * 11) % 8).toFloat()
                val bh = 18f + (abs(seed * 17) % 58).toFloat()
                val distFromRoad = bo + 7.5f + bd * 0.5f + (abs(seed) % 4)
                val bPos = s.position + s.right * (side * distFromRoad)
                tryPlaceBuilding(
                    bx = bPos.x,
                    bz = bPos.z,
                    fwd = s.forward,
                    right = s.right * (-side),
                    bw = bw,
                    bd = bd,
                    bh = bh,
                    seed = seed,
                    withBillboard = (i % 8 == 0),
                )
            }
        }

        // Fill inner & outer downtown city blocks on a grid so city feels deep in every direction
        var gx = track.minX - 90f
        var gridSeed = 101
        while (gx <= track.maxX + 90f) {
            var gz = track.minZ - 90f
            while (gz <= track.maxZ + 90f) {
                gridSeed += 17
                val jx = gx + ((gridSeed * 13) % 9 - 4).toFloat()
                val jz = gz + ((gridSeed * 23) % 9 - 4).toFloat()
                val bw = 16f + (abs(gridSeed * 5) % 12).toFloat()
                val bd = 16f + (abs(gridSeed * 9) % 12).toFloat()
                val bh = 22f + (abs(gridSeed * 19) % 68).toFloat()
                tryPlaceBuilding(
                    bx = jx,
                    bz = jz,
                    fwd = Vec3(0f, 0f, -1f),
                    right = Vec3(1f, 0f, 0f),
                    bw = bw,
                    bd = bd,
                    bh = bh,
                    seed = gridSeed,
                    withBillboard = false,
                )
                gz += 34f
            }
            gx += 34f
        }

        // 4. Downtown Glass & Steel Pedestrian Skybridge Overpass at Start/Finish (sample 0)
        val start = samples[0]
        val leftPillar = start.position - start.right * (bo + 1.2f)
        val rightPillar = start.position + start.right * (bo + 1.2f)
        val bridgeY = 6.6f
        // Elevator/stair towers on sidewalks
        acc.addBox(leftPillar.x, leftPillar.y + 4.4f, leftPillar.z, 2.2f, 8.8f, 2.4f, 0.24f, 0.26f, 0.30f, 60f, MAT_BUILDING)
        acc.addBox(rightPillar.x, rightPillar.y + 4.4f, rightPillar.z, 2.2f, 8.8f, 2.4f, 0.24f, 0.26f, 0.30f, 60f, MAT_BUILDING)

        // Overhead enclosed glass pedestrian skybridge deck
        val spanCenter = start.position + Vec3(0f, bridgeY + 1.1f, 0f)
        acc.addOrientedBox(spanCenter, start.forward, start.right, (bo + 1.2f) * 2f, 0.5f, 2.6f, 0.22f, 0.24f, 0.28f, 70f, MAT_CHROME)
        acc.addOrientedBox(spanCenter + Vec3(0f, 1.3f, 0f), start.forward, start.right, (bo + 1.2f) * 2f, 2.0f, 2.2f, 1f, 1f, 1f, 130f, MAT_GLASS)
        acc.addOrientedBox(spanCenter + Vec3(0f, 2.4f, 0f), start.forward, start.right, (bo + 1.2f) * 2f, 0.35f, 2.7f, 0.20f, 0.22f, 0.26f, 70f, MAT_CHROME)
        // Glowing city banner strip on bridge side
        acc.addOrientedBox(spanCenter + Vec3(0f, 0.1f, 0f) + start.forward * 1.35f, start.forward, start.right, 14f, 0.45f, 0.15f, 1.0f, 0.18f, 0.30f, 60f, MAT_NEON)
        acc.addOrientedBox(spanCenter + Vec3(0f, 0.1f, 0f) - start.forward * 1.35f, start.forward, start.right, 14f, 0.45f, 0.15f, 0.10f, 0.85f, 1.0f, 60f, MAT_NEON)

        // 5. Distant High-Rise City Skyline Silhouette Ring
        val skylineCount = 36
        val ringR = 420f
        for (m in 0 until skylineCount) {
            val angle = (m.toFloat() / skylineCount) * (2.0 * PI).toFloat()
            val sx = cx + cos(angle) * ringR
            val sz = cz + sin(angle) * ringR
            val towerW = 24f + ((m * 13) % 18).toFloat()
            val towerH = 65f + ((m * 43) % 95).toFloat()
            val pal = buildingPalettes[m % buildingPalettes.size]
            acc.addBox(sx, towerH * 0.5f - 1f, sz, towerW, towerH, towerW, pal[0], pal[1], pal[2], 40f, MAT_BUILDING)
        }

        return SurfaceMesh(acc.toFloatArray())
    }

    /**
     * Enclosed 3D Industrial Racing Garage Stage (concrete pit floor, corrugated shutter door,
     * tool cabinets, welding tanks, steel pillars, and studio LED ceiling lights).
     */
    fun buildShowroomFloorMesh(): SurfaceMesh {
        val acc = SurfaceAccumulator()
        val s = 18f
        // Polished dark concrete garage floor
        acc.addQuad(
            Vec3(-s, 0f, s),
            Vec3(s, 0f, s),
            Vec3(s, 0f, -12f),
            Vec3(-s, 0f, -12f),
            0.12f, 0.13f, 0.16f, 110f, MAT_STATIC,
        )
        // Pit bay hazard floor grates under turntable
        acc.addBox(-2.2f, 0.008f, -2.6f, 2.2f, 0.01f, 0.45f, 0.68f, 0.50f, 0.12f, 40f, MAT_STATIC)
        acc.addBox(2.2f, 0.008f, -2.6f, 2.2f, 0.01f, 0.45f, 0.68f, 0.50f, 0.12f, 40f, MAT_STATIC)

        // Back industrial brick/concrete wall + roll-up shutter bay door
        acc.addBox(0f, 4.5f, -9.5f, 28f, 9.0f, 0.6f, 0.18f, 0.20f, 0.24f, 18f, MAT_STATIC)
        // Corrugated steel garage shutter door
        for (slat in 0 until 8) {
            val sy = 0.45f + slat * 0.58f
            val shade = if (slat % 2 == 0) 0.28f else 0.23f
            acc.addBox(0f, sy, -9.12f, 8.8f, 0.52f, 0.18f, shade, shade + 0.01f, shade + 0.03f, 48f, MAT_CHROME)
        }
        // Shutter door yellow/black caution frame pillars
        acc.addBox(-4.7f, 2.8f, -9.05f, 0.55f, 5.6f, 0.40f, 0.78f, 0.58f, 0.12f, 24f, MAT_STATIC)
        acc.addBox(4.7f, 2.8f, -9.05f, 0.55f, 5.6f, 0.40f, 0.78f, 0.58f, 0.12f, 24f, MAT_STATIC)

        // Left & right warehouse walls + vertical steel I-beam columns
        acc.addBox(-11.5f, 4.5f, 0f, 0.6f, 9.0f, 26f, 0.15f, 0.17f, 0.21f, 16f, MAT_STATIC)
        acc.addBox(11.5f, 4.5f, 0f, 0.6f, 9.0f, 26f, 0.15f, 0.17f, 0.21f, 16f, MAT_STATIC)
        for (pz in listOf(-8.5f, -3.5f, 1.5f, 6.5f)) {
            acc.addBox(-11.0f, 4.5f, pz, 0.45f, 9.0f, 0.45f, 0.22f, 0.24f, 0.28f, 42f, MAT_CHROME)
            acc.addBox(11.0f, 4.5f, pz, 0.45f, 9.0f, 0.45f, 0.22f, 0.24f, 0.28f, 42f, MAT_CHROME)
        }

        // Red tool chest + welding gas cylinders + pit tire rack in background
        acc.addBox(-6.6f, 0.85f, -7.8f, 2.1f, 1.7f, 0.9f, 0.72f, 0.12f, 0.16f, 54f, MAT_STATIC)
        acc.addBox(-3.6f, 0.90f, -8.3f, 0.36f, 1.8f, 0.36f, 0.78f, 0.18f, 0.14f, 64f, MAT_CHROME)
        acc.addBox(-3.1f, 0.80f, -8.3f, 0.34f, 1.6f, 0.34f, 0.12f, 0.48f, 0.62f, 64f, MAT_CHROME)
        acc.addBox(6.8f, 1.1f, -7.8f, 2.4f, 2.2f, 0.9f, 0.18f, 0.21f, 0.26f, 32f, MAT_STATIC)

        // Glowing neon garage banner & overhead studio LED light strips
        acc.addBox(0f, 5.75f, -9.05f, 6.4f, 0.38f, 0.16f, 1.0f, 0.20f, 0.34f, 60f, MAT_NEON)
        acc.addBox(-6.8f, 4.2f, -8.95f, 2.8f, 0.16f, 0.12f, 0.10f, 0.86f, 1.0f, 60f, MAT_NEON)
        acc.addBox(6.8f, 4.2f, -8.95f, 2.8f, 0.16f, 0.12f, 0.10f, 0.86f, 1.0f, 60f, MAT_NEON)

        // Dark garage ceiling + glowing studio light bars reflecting above the car
        acc.addBox(0f, 7.6f, 0f, 24f, 0.4f, 24f, 0.08f, 0.09f, 0.11f, 12f, MAT_STATIC)
        for (lx in listOf(-2.8f, 0f, 2.8f)) {
            acc.addBox(lx, 7.25f, -0.5f, 0.45f, 0.14f, 6.2f, 0.95f, 0.97f, 1.0f, 80f, MAT_NEON)
        }

        return SurfaceMesh(acc.toFloatArray())
    }

    /**
     * Builds an inverted sky dome sphere centered at origin.
     */
    fun buildSkyDomeMesh(radius: Float = 850f): SkyMesh {
        val stacks = 12
        val slices = 24
        val verts = ArrayList<Float>(stacks * slices * 18)

        fun push(x: Float, y: Float, z: Float) {
            verts.add(x); verts.add(y); verts.add(z)
        }

        for (i in 0 until stacks) {
            val phi0 = -PI.toFloat() * 0.15f + (i.toFloat() / stacks) * (PI.toFloat() * 0.65f)
            val phi1 = -PI.toFloat() * 0.15f + ((i + 1).toFloat() / stacks) * (PI.toFloat() * 0.65f)
            val y0 = sin(phi0) * radius
            val r0 = cos(phi0) * radius
            val y1 = sin(phi1) * radius
            val r1 = cos(phi1) * radius

            for (j in 0 until slices) {
                val th0 = (j.toFloat() / slices) * (2f * PI.toFloat())
                val th1 = ((j + 1).toFloat() / slices) * (2f * PI.toFloat())
                val x00 = cos(th0) * r0; val z00 = sin(th0) * r0
                val x10 = cos(th1) * r0; val z10 = sin(th1) * r0
                val x01 = cos(th0) * r1; val z01 = sin(th0) * r1
                val x11 = cos(th1) * r1; val z11 = sin(th1) * r1

                push(x00, y0, z00); push(x01, y1, z01); push(x11, y1, z11)
                push(x00, y0, z00); push(x11, y1, z11); push(x10, y0, z10)
            }
        }
        return SkyMesh(verts.toFloatArray())
    }

    private fun addPyramidCone(
        acc: SurfaceAccumulator,
        baseCenter: Vec3,
        radius: Float,
        height: Float,
        r: Float, g: Float, b: Float,
    ) {
        val apex = baseCenter + Vec3(0f, height, 0f)
        val sides = 6
        for (k in 0 until sides) {
            val a0 = (k.toFloat() / sides) * (2f * PI.toFloat())
            val a1 = ((k + 1).toFloat() / sides) * (2f * PI.toFloat())
            val p0 = baseCenter + Vec3(cos(a0) * radius, 0f, sin(a0) * radius)
            val p1 = baseCenter + Vec3(cos(a1) * radius, 0f, sin(a1) * radius)
            acc.addTriangle(p0, apex, p1, r, g, b, 8f, MAT_STATIC)
        }
    }
}
