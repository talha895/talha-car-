package com.example.graphics

import android.opengl.GLES20
import com.example.game.TrackSpline
import com.example.game.Vec3
import com.example.model.CarClassId
import com.example.model.CarSpec
import com.example.model.ExhaustStyle
import com.example.model.LiveryStyle
import com.example.model.SpoilerStyle
import com.example.model.TrafficVehicleType
import com.example.model.WheelStyle
import com.example.model.WorldZone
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
 * [px, py, pz, nx, ny, nz, u, v, zoneKind] = 9 floats (36 bytes).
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
        GLES20.glVertexAttribPointer(aRoadCoord, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 24)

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
        const val FLOATS_PER_VERTEX = 9
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

/**
 * Interleaved VBO Mesh for WaterShader (Ocean, River, Waterfalls):
 * [px, py, pz, u, v, isWaterfall] = 6 floats (24 bytes).
 */
class WaterMesh(vertexData: FloatArray) {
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

    fun draw(aPos: Int, aWaterCoord: Int) {
        if (vertexCount == 0 || vboId == 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)

        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 0)

        GLES20.glEnableVertexAttribArray(aWaterCoord)
        GLES20.glVertexAttribPointer(aWaterCoord, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 12)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aWaterCoord)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun release() {
        if (vboId != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(vboId), 0)
            vboId = 0
        }
    }

    companion object {
        const val FLOATS_PER_VERTEX = 6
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

    private fun zoneKindId(zone: WorldZone): Float = when (zone) {
        WorldZone.CITY -> 0f
        WorldZone.HIGHWAY -> 1f
        WorldZone.COASTAL_BRIDGE, WorldZone.VALLEY_BRIDGE -> 2f
        WorldZone.MOUNTAIN, WorldZone.TUNNEL -> 3f
    }

    /**
     * Builds the procedural multi-zone open-world asphalt/bridge/highway mesh along the spline.
     */
    fun buildTrackRoadMesh(track: TrackSpline): RoadMesh {
        val samples = track.samples
        val count = samples.size
        val floats = ArrayList<Float>(count * 6 * RoadMesh.FLOATS_PER_VERTEX)

        fun pushVertex(pos: Vec3, norm: Vec3, u: Float, v: Float, zId: Float) {
            floats.add(pos.x); floats.add(pos.y + 0.03f); floats.add(pos.z)
            floats.add(norm.x); floats.add(norm.y); floats.add(norm.z)
            floats.add(u); floats.add(v); floats.add(zId)
        }

        for (i in 0 until count) {
            val s0 = samples[i]
            val nextIdx = (i + 1) % count
            val s1 = samples[nextIdx]
            val v0 = s0.distance
            val v1 = if (nextIdx == 0) track.totalLength else s1.distance
            val zk0 = zoneKindId(s0.zone)
            val zk1 = zoneKindId(s1.zone)

            val l0 = s0.position - s0.right * s0.halfWidth
            val r0 = s0.position + s0.right * s0.halfWidth
            val l1 = s1.position - s1.right * s1.halfWidth
            val r1 = s1.position + s1.right * s1.halfWidth

            pushVertex(l0, s0.up, -1f, v0, zk0)
            pushVertex(r0, s0.up, 1f, v0, zk0)
            pushVertex(r1, s1.up, 1f, v1, zk1)
            pushVertex(l0, s0.up, -1f, v0, zk0)
            pushVertex(r1, s1.up, 1f, v1, zk1)
            pushVertex(l1, s1.up, -1f, v1, zk1)
        }

        return RoadMesh(floats.toFloatArray())
    }

    fun buildShortcutRoadMesh(track: TrackSpline): RoadMesh =
        buildOpenBranchRoadMesh(track.shortcutSamples, zoneKind = 1f, vOffset = 60f)

    fun buildConnectorRoadMesh(track: TrackSpline): RoadMesh =
        buildOpenBranchRoadMesh(track.connectorSamples, zoneKind = 1f, vOffset = 120f)

    private fun buildOpenBranchRoadMesh(
        samples: List<com.example.game.TrackSample>,
        zoneKind: Float,
        vOffset: Float,
    ): RoadMesh {
        val floats = ArrayList<Float>((samples.size - 1) * 6 * RoadMesh.FLOATS_PER_VERTEX)
        fun pushVertex(pos: Vec3, norm: Vec3, u: Float, v: Float) {
            floats.add(pos.x); floats.add(pos.y + 0.04f); floats.add(pos.z)
            floats.add(norm.x); floats.add(norm.y); floats.add(norm.z)
            floats.add(u); floats.add(v); floats.add(zoneKind)
        }

        for (i in 0 until samples.size - 1) {
            val s0 = samples[i]
            val s1 = samples[i + 1]
            val v0 = s0.distance + vOffset
            val v1 = s1.distance + vOffset

            val l0 = s0.position - s0.right * s0.halfWidth
            val r0 = s0.position + s0.right * s0.halfWidth
            val l1 = s1.position - s1.right * s1.halfWidth
            val r1 = s1.position + s1.right * s1.halfWidth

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
     * Builds reflective water planes (Harbor Bay under Coastal Bridge, Pacific Coast beside Highway,
     * Canyon Gorge River under Valley Bridge) plus animated cascading 3D Waterfalls!
     */
    fun buildWaterMesh(track: TrackSpline): WaterMesh {
        val floats = ArrayList<Float>(4096)

        fun pushW(pos: Vec3, u: Float, v: Float, isWf: Float) {
            floats.add(pos.x); floats.add(pos.y); floats.add(pos.z)
            floats.add(u); floats.add(v); floats.add(isWf)
        }

        fun addWaterQuad(p1: Vec3, p2: Vec3, p3: Vec3, p4: Vec3, isWf: Float) {
            pushW(p1, 0f, 0f, isWf); pushW(p2, 1f, 0f, isWf); pushW(p3, 1f, 1f, isWf)
            pushW(p1, 0f, 0f, isWf); pushW(p3, 1f, 1f, isWf); pushW(p4, 0f, 1f, isWf)
        }

        val waterY = -2.2f
        // 1) Harbor Bay under Coastal Suspension Bridge & East Ocean beyond Coastal Highway
        addWaterQuad(
            Vec3(140f, waterY, -135f),
            Vec3(880f, waterY, -135f),
            Vec3(880f, waterY, -440f),
            Vec3(140f, waterY, -440f),
            0f,
        )
        addWaterQuad(
            Vec3(655f, waterY, 270f),
            Vec3(920f, waterY, 270f),
            Vec3(920f, waterY, -145f),
            Vec3(655f, waterY, -145f),
            0f,
        )
        // 2) Mountain Canyon River flowing beneath Valley Arch Bridge & Waterfall Basin
        addWaterQuad(
            Vec3(-310f, waterY, 375f),
            Vec3(-48f, waterY, 375f),
            Vec3(-48f, waterY, 85f),
            Vec3(-310f, waterY, 85f),
            0f,
        )

        // 3) Cascading 3D Alpine Waterfalls with multi-segment curved lip & spray ribbon
        for (wf in track.waterfalls) {
            val hw = wf.width * 0.5f
            val rVec = wf.rightVec
            val steps = 8
            for (s in 0 until steps) {
                val t0 = s.toFloat() / steps
                val t1 = (s + 1).toFloat() / steps
                // Smooth overhang parabolic curve at top lip -> sheer cascade down into basin
                val y0 = wf.topPos.y + (wf.bottomPos.y - wf.topPos.y) * (t0 * 0.72f + t0 * t0 * 0.28f)
                val y1 = wf.topPos.y + (wf.bottomPos.y - wf.topPos.y) * (t1 * 0.72f + t1 * t1 * 0.28f)
                val x0 = wf.topPos.x + (wf.bottomPos.x - wf.topPos.x) * t0
                val x1 = wf.topPos.x + (wf.bottomPos.x - wf.topPos.x) * t1
                val z0 = wf.topPos.z + (wf.bottomPos.z - wf.topPos.z) * t0
                val z1 = wf.topPos.z + (wf.bottomPos.z - wf.topPos.z) * t1

                val c0 = Vec3(x0, y0, z0)
                val c1 = Vec3(x1, y1, z1)
                val bl = c1 - rVec * hw
                val br = c1 + rVec * hw
                val tr = c0 + rVec * hw
                val tl = c0 - rVec * hw

                val vTop = 1f - t0
                val vBot = 1f - t1
                pushW(bl, 0f, vBot, 1f); pushW(br, 1f, vBot, 1f); pushW(tr, 1f, vTop, 1f)
                pushW(bl, 0f, vBot, 1f); pushW(tr, 1f, vTop, 1f); pushW(tl, 0f, vTop, 1f)
            }
        }

        return WaterMesh(floats.toFloatArray())
    }

    /**
     * Builds AI civilian traffic meshes (Sedan, City/Highway Bus, Cargo Hauler Truck).
     */
    fun buildTrafficVehicleMesh(type: TrafficVehicleType): SurfaceMesh {
        val acc = SurfaceAccumulator()
        when (type) {
            TrafficVehicleType.SEDAN -> {
                // Sleek 4-door civilian sedan (body painted via uPaintColor, cabin glass, lamps)
                acc.addBox(0f, 0.56f, 0f, 1.88f, 0.58f, 4.35f, 0.94f, 0.94f, 0.95f, 80f, MAT_PAINT)
                acc.addBox(0f, 1.04f, -0.15f, 1.56f, 0.50f, 2.15f, 0.94f, 0.94f, 0.95f, 80f, MAT_PAINT)
                acc.addBox(0f, 1.03f, 0.94f, 1.46f, 0.40f, 0.14f, 1f, 1f, 1f, 120f, MAT_GLASS)
                acc.addBox(0f, 1.03f, -1.24f, 1.46f, 0.40f, 0.14f, 1f, 1f, 1f, 120f, MAT_GLASS)
                // Headlights & Taillights
                acc.addBox(-0.64f, 0.58f, 2.18f, 0.34f, 0.14f, 0.06f, 1f, 0.96f, 0.85f, 60f, MAT_HEADLIGHT)
                acc.addBox(0.64f, 0.58f, 2.18f, 0.34f, 0.14f, 0.06f, 1f, 0.96f, 0.85f, 60f, MAT_HEADLIGHT)
                acc.addBox(-0.64f, 0.62f, -2.18f, 0.42f, 0.14f, 0.06f, 1f, 0.10f, 0.12f, 60f, MAT_TAILLIGHT)
                acc.addBox(0.64f, 0.62f, -2.18f, 0.42f, 0.14f, 0.06f, 1f, 0.10f, 0.12f, 60f, MAT_TAILLIGHT)
                // Side wheels
                for (wx in listOf(-0.88f, 0.88f)) {
                    for (wz in listOf(1.32f, -1.32f)) {
                        acc.addBox(wx, 0.34f, wz, 0.24f, 0.66f, 0.66f, 0.10f, 0.11f, 0.13f, 16f, MAT_STATIC)
                    }
                }
            }
            TrafficVehicleType.BUS -> {
                // Tall 9.6m City / Highway Passenger Coach Bus
                acc.addBox(0f, 1.68f, 0f, 2.48f, 2.65f, 9.6f, 0.95f, 0.96f, 0.98f, 64f, MAT_PAINT)
                // Wrap-around dark tinted window band
                acc.addBox(0f, 2.08f, 0.10f, 2.52f, 0.95f, 8.9f, 1f, 1f, 1f, 130f, MAT_GLASS)
                // Roof HVAC units
                acc.addBox(0f, 3.12f, 1.6f, 1.55f, 0.28f, 1.9f, 0.78f, 0.80f, 0.84f, 24f, MAT_STATIC)
                acc.addBox(0f, 3.12f, -1.8f, 1.55f, 0.28f, 1.9f, 0.78f, 0.80f, 0.84f, 24f, MAT_STATIC)
                // Destination LED header + dual headlights + vertical taillights
                acc.addBox(0f, 2.75f, 4.82f, 1.65f, 0.24f, 0.06f, 1.0f, 0.68f, 0.12f, 60f, MAT_NEON)
                acc.addBox(-0.88f, 0.72f, 4.82f, 0.42f, 0.22f, 0.06f, 1f, 0.96f, 0.85f, 60f, MAT_HEADLIGHT)
                acc.addBox(0.88f, 0.72f, 4.82f, 0.42f, 0.22f, 0.06f, 1f, 0.96f, 0.85f, 60f, MAT_HEADLIGHT)
                acc.addBox(-0.96f, 0.95f, -4.82f, 0.30f, 0.56f, 0.06f, 1f, 0.08f, 0.10f, 60f, MAT_TAILLIGHT)
                acc.addBox(0.96f, 0.95f, -4.82f, 0.30f, 0.56f, 0.06f, 1f, 0.08f, 0.10f, 60f, MAT_TAILLIGHT)
                // Heavy coach tires
                for (wx in listOf(-1.14f, 1.14f)) {
                    for (wz in listOf(3.1f, -2.5f, -3.5f)) {
                        acc.addBox(wx, 0.48f, wz, 0.32f, 0.94f, 0.94f, 0.10f, 0.11f, 0.13f, 16f, MAT_STATIC)
                    }
                }
            }
            TrafficVehicleType.TRUCK -> {
                // Highway Cargo Hauler Box Truck + Sleeper Cab
                // Front Tractor Cab
                acc.addBox(0f, 1.48f, 3.1f, 2.38f, 2.15f, 2.4f, 0.92f, 0.94f, 0.98f, 70f, MAT_PAINT)
                acc.addBox(0f, 1.98f, 4.31f, 2.08f, 0.80f, 0.08f, 1f, 1f, 1f, 120f, MAT_GLASS)
                acc.addBox(0f, 0.68f, 4.35f, 2.42f, 0.38f, 0.18f, 0.78f, 0.80f, 0.84f, 110f, MAT_CHROME)
                // Exhaust stacks
                acc.addBox(-1.15f, 2.35f, 2.0f, 0.14f, 2.1f, 0.14f, 0.82f, 0.85f, 0.90f, 120f, MAT_CHROME)
                acc.addBox(1.15f, 2.35f, 2.0f, 0.14f, 2.1f, 0.14f, 0.82f, 0.85f, 0.90f, 120f, MAT_CHROME)
                // Long white-aluminum Cargo Container Trailer
                acc.addBox(0f, 2.05f, -1.6f, 2.48f, 2.95f, 6.8f, 0.86f, 0.88f, 0.92f, 42f, MAT_STATIC)
                acc.addBox(0f, 0.62f, -1.6f, 2.10f, 0.32f, 6.6f, 0.18f, 0.20f, 0.24f, 20f, MAT_STATIC)
                // Headlights & Trailer Taillights
                acc.addBox(-0.86f, 0.85f, 4.44f, 0.38f, 0.20f, 0.06f, 1f, 0.96f, 0.85f, 60f, MAT_HEADLIGHT)
                acc.addBox(0.86f, 0.85f, 4.44f, 0.38f, 0.20f, 0.06f, 1f, 0.96f, 0.85f, 60f, MAT_HEADLIGHT)
                acc.addBox(-0.98f, 0.78f, -5.02f, 0.36f, 0.22f, 0.06f, 1f, 0.08f, 0.10f, 60f, MAT_TAILLIGHT)
                acc.addBox(0.98f, 0.78f, -5.02f, 0.36f, 0.22f, 0.06f, 1f, 0.08f, 0.10f, 60f, MAT_TAILLIGHT)
                for (wx in listOf(-1.14f, 1.14f)) {
                    for (wz in listOf(3.2f, -1.2f, -3.7f)) {
                        acc.addBox(wx, 0.50f, wz, 0.32f, 0.98f, 0.98f, 0.10f, 0.11f, 0.13f, 16f, MAT_STATIC)
                    }
                }
            }
        }
        return SurfaceMesh(acc.toFloatArray())
    }

    /**
     * Builds a 3D glowing Checkpoint Arch or Finish Gantry centered at origin.
     */
    fun buildCheckpointGateMesh(isFinish: Boolean): SurfaceMesh {
        val acc = SurfaceAccumulator()
        val halfSpan = 11.2f
        val topY = 7.4f
        val r = if (isFinish) 1.0f else 0.08f
        val g = if (isFinish) 0.78f else 0.90f
        val b = if (isFinish) 0.12f else 1.0f

        acc.addBox(-halfSpan, topY * 0.5f, 0f, 0.75f, topY, 0.75f, r, g, b, 60f, MAT_NEON)
        acc.addBox(halfSpan, topY * 0.5f, 0f, 0.75f, topY, 0.75f, r, g, b, 60f, MAT_NEON)
        acc.addBox(0f, topY + 0.35f, 0f, halfSpan * 2f + 1.2f, 0.85f, 0.85f, 0.16f, 0.18f, 0.22f, 64f, MAT_CHROME)
        acc.addBox(0f, topY + 0.35f, 0.45f, halfSpan * 1.9f, 0.50f, 0.14f, r, g, b, 60f, MAT_NEON)
        acc.addBox(0f, topY + 0.35f, -0.45f, halfSpan * 1.9f, 0.50f, 0.14f, r, g, b, 60f, MAT_NEON)
        return SurfaceMesh(acc.toFloatArray())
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
     * Builds the full 3D Open World scenery across all connected zones:
     * - Downtown City (skyscrapers, houses, roadside shops, gas station, glowing traffic lights, palm & oak trees)
     * - Coastal Suspension Bridge & Canyon Arch Bridge (pylons, stay cables, piers into water, bridge lamps)
     * - Wide 4-Lane Highway (green overhead gantries, chevron construction barriers, street lights)
     * - Mountain Rock & Concrete Tunnel (arched vaulted roof, cliff mountain portal, ceiling lights)
     * - Alpine Mountain Pass (tiered rocky peaks, green hillsides, snow-capped summits, pine forests)
     * - Shortcut & Highway Cross-Connectors, Jump Ramps, and Start/Finish Skybridge
     */
    fun buildTrackPropsMesh(track: TrackSpline, terrainGround: FloatArray): SurfaceMesh {
        val acc = SurfaceAccumulator()
        val samples = track.samples
        val count = samples.size

        // 1. Deep Terrain Floor + Green Valley / Urban Ground Platforms (water basins sit at y = -2.2f cleanly!)
        val cx = (track.minX + track.maxX) * 0.5f
        val cz = (track.minZ + track.maxZ) * 0.5f
        val deepSpan = 1650f
        // Deep seabed / valley floor below water
        acc.addQuad(
            Vec3(cx - deepSpan, -5.2f, cz + deepSpan),
            Vec3(cx + deepSpan, -5.2f, cz + deepSpan),
            Vec3(cx + deepSpan, -5.2f, cz - deepSpan),
            Vec3(cx - deepSpan, -5.2f, cz - deepSpan),
            terrainGround[0] * 0.55f, terrainGround[1] * 0.58f, terrainGround[2] * 0.62f,
            6f, MAT_STATIC,
        )
        // Downtown City concrete basin + Central Meadow Plaza (kept west of bay harbor and east of canyon river)
        acc.addQuad(
            Vec3(-55f, -0.08f, 155f),
            Vec3(150f, -0.08f, 155f),
            Vec3(150f, -0.08f, -310f),
            Vec3(-55f, -0.08f, -310f),
            terrainGround[0], terrainGround[1], terrainGround[2],
            12f, MAT_STATIC,
        )
        // Central Lush Valley Floor under Shortcut & Highway Connector (emerald-tinted earth)
        acc.addQuad(
            Vec3(140f, -0.08f, 290f),
            Vec3(655f, -0.08f, 290f),
            Vec3(655f, -0.08f, -145f),
            Vec3(140f, -0.08f, -145f),
            terrainGround[0] * 0.82f + 0.04f, terrainGround[1] * 0.95f + 0.08f, terrainGround[2] * 0.80f,
            10f, MAT_STATIC,
        )

        // 2. Main Circuit Curbs, Bridge Decks, Tunnel Vaults, Guardrails & Zone Lighting
        for (i in 0 until count) {
            val s0 = samples[i]
            val s1 = samples[(i + 1) % count]
            val hw0 = s0.halfWidth
            val hw1 = s1.halfWidth
            val bo0 = track.barrierOffsetAt(s0)
            val bo1 = track.barrierOffsetAt(s1)
            val isBridge = s0.zone == WorldZone.COASTAL_BRIDGE || s0.zone == WorldZone.VALLEY_BRIDGE
            val isTunnel = s0.zone == WorldZone.TUNNEL
            val isHighway = s0.zone == WorldZone.HIGHWAY
            val isMountain = s0.zone == WorldZone.MOUNTAIN

            // Bridge solid underside concrete deck + deep structural piers into water
            if (isBridge) {
                val deckL0 = s0.position - s0.right * (bo0 + 1.2f) + Vec3(0f, -0.85f, 0f)
                val deckR0 = s0.position + s0.right * (bo0 + 1.2f) + Vec3(0f, -0.85f, 0f)
                val deckL1 = s1.position - s1.right * (bo1 + 1.2f) + Vec3(0f, -0.85f, 0f)
                val deckR1 = s1.position + s1.right * (bo1 + 1.2f) + Vec3(0f, -0.85f, 0f)
                acc.addQuad(deckR0, deckL0, deckL1, deckR1, 0.25f, 0.27f, 0.31f, 20f, MAT_STATIC)

                val topL0 = s0.position - s0.right * (bo0 + 1.2f) + Vec3(0f, 0.18f, 0f)
                val topR0 = s0.position + s0.right * (bo0 + 1.2f) + Vec3(0f, 0.18f, 0f)
                val topL1 = s1.position - s1.right * (bo1 + 1.2f) + Vec3(0f, 0.18f, 0f)
                val topR1 = s1.position + s1.right * (bo1 + 1.2f) + Vec3(0f, 0.18f, 0f)
                acc.addQuad(deckL0, topL0, topL1, deckL1, 0.34f, 0.36f, 0.40f, 24f, MAT_STATIC)
                acc.addQuad(topR0, deckR0, deckR1, topR1, 0.34f, 0.36f, 0.40f, 24f, MAT_STATIC)

                if (i % 6 == 0) {
                    val pierH = (s0.position.y + 5.2f).coerceAtLeast(8f)
                    val pierY = s0.position.y - pierH * 0.5f - 0.8f
                    val pLeft = s0.position - s0.right * (hw0 * 0.68f)
                    val pRight = s0.position + s0.right * (hw0 * 0.68f)
                    acc.addBox(pLeft.x, pierY, pLeft.z, 2.2f, pierH, 2.2f, 0.30f, 0.32f, 0.36f, 18f, MAT_STATIC)
                    acc.addBox(pRight.x, pierY, pRight.z, 2.2f, pierH, 2.2f, 0.30f, 0.32f, 0.36f, 18f, MAT_STATIC)
                }
            }

            // Curved Mountain Rock & Concrete Tunnel Vault (generous 8.8m vertical clearance!)
            if (isTunnel) {
                val archSegs = 6
                val archHeight = 8.8f
                val archWidth0 = bo0 + 0.6f
                val archWidth1 = bo1 + 0.6f
                for (a in 0 until archSegs) {
                    val a0 = PI.toFloat() * (a.toFloat() / archSegs)
                    val a1 = PI.toFloat() * ((a + 1).toFloat() / archSegs)
                    val p00 = s0.position + s0.right * (cos(a0) * archWidth0) + Vec3(0f, sin(a0) * archHeight, 0f)
                    val p01 = s0.position + s0.right * (cos(a1) * archWidth0) + Vec3(0f, sin(a1) * archHeight, 0f)
                    val p10 = s1.position + s1.right * (cos(a0) * archWidth1) + Vec3(0f, sin(a0) * archHeight, 0f)
                    val p11 = s1.position + s1.right * (cos(a1) * archWidth1) + Vec3(0f, sin(a1) * archHeight, 0f)
                    val shade = 0.24f + (a % 2) * 0.04f
                    acc.addQuad(p01, p00, p10, p11, shade, shade + 0.01f, shade + 0.03f, 22f, MAT_STATIC)
                }
                // Warm overhead tunnel ceiling lights every 3 samples
                if (i % 3 == 0) {
                    val lightPos = s0.position + Vec3(0f, archHeight - 0.35f, 0f)
                    acc.addOrientedBox(lightPos, s0.forward, s0.right, 2.4f, 0.20f, 1.4f, 1.0f, 0.88f, 0.62f, 60f, MAT_NEON)
                }
                // Stone & concrete tunnel entrance/exit portals + overlying mountain rock ridge
                if (i == 202 || i == 229) {
                    val portalPos = s0.position + Vec3(0f, archHeight * 0.55f + 1.8f, 0f)
                    acc.addOrientedBox(portalPos, s0.forward, s0.right, (archWidth0 + 4f) * 2f, 4.2f, 3.2f, 0.36f, 0.35f, 0.33f, 16f, MAT_STATIC)
                    acc.addOrientedBox(s0.position + Vec3(0f, archHeight + 0.2f, 0f), s0.forward, s0.right, archWidth0 * 1.4f, 0.45f, 3.3f, 1.0f, 0.72f, 0.14f, 60f, MAT_NEON)
                }
                if (i % 5 == 0) {
                    addMountainPeak(acc, s0.position + Vec3(0f, 7.6f, 0f), 26f, 32f, seed = i * 19, snowCap = false)
                }
            }

            // Curbs, Shoulders & Guardrails / Construction Barriers
            for (side in listOf(-1f, 1f)) {
                if (track.isMainBarrierOpenAt(i, side)) continue

                val curbIn0 = s0.position + s0.right * (side * hw0) + Vec3(0f, 0.02f, 0f)
                val curbIn1 = s1.position + s1.right * (side * hw1) + Vec3(0f, 0.02f, 0f)
                val curbTop0 = s0.position + s0.right * (side * (hw0 + 0.38f)) + Vec3(0f, 0.18f, 0f)
                val curbTop1 = s1.position + s1.right * (side * (hw1 + 0.38f)) + Vec3(0f, 0.18f, 0f)
                val shoulderW = if (isBridge) 1.0f else 6.8f
                val sidewalkOut0 = s0.position + s0.right * (side * (bo0 + shoulderW)) + Vec3(0f, 0.18f, 0f)
                val sidewalkOut1 = s1.position + s1.right * (side * (bo1 + shoulderW)) + Vec3(0f, 0.18f, 0f)
                val dropOut0 = Vec3(sidewalkOut0.x, s0.position.y - 3.8f, sidewalkOut0.z)
                val dropOut1 = Vec3(sidewalkOut1.x, s1.position.y - 3.8f, sidewalkOut1.z)

                val isSharp = abs(s0.curvature) > 0.18f
                val curbR = if (isSharp && i % 2 == 0) 0.88f else 0.48f
                val curbG = if (isSharp && i % 2 == 0) 0.16f else 0.50f
                val curbB = if (isSharp && i % 2 == 0) 0.20f else 0.54f

                if (side > 0f) {
                    acc.addQuad(curbIn0, curbTop0, curbTop1, curbIn1, curbR, curbG, curbB, 18f, MAT_STATIC)
                    acc.addQuad(curbTop0, sidewalkOut0, sidewalkOut1, curbTop1, 0.30f, 0.31f, 0.35f, 16f, MAT_STATIC)
                    if (!isBridge) {
                        acc.addQuad(sidewalkOut0, dropOut0, dropOut1, sidewalkOut1, 0.22f, 0.23f, 0.26f, 10f, MAT_STATIC)
                    }
                } else {
                    acc.addQuad(curbTop0, curbIn0, curbIn1, curbTop1, curbR, curbG, curbB, 18f, MAT_STATIC)
                    acc.addQuad(sidewalkOut0, curbTop0, curbTop1, sidewalkOut1, 0.30f, 0.31f, 0.35f, 16f, MAT_STATIC)
                    if (!isBridge) {
                        acc.addQuad(dropOut0, sidewalkOut0, sidewalkOut1, dropOut1, 0.22f, 0.23f, 0.26f, 10f, MAT_STATIC)
                    }
                }

                // Side Guardrail / Highway Yellow-Black Chevron Barrier
                val bBot0 = s0.position + s0.right * (side * bo0) + Vec3(0f, 0.22f, 0f)
                val bTop0 = s0.position + s0.right * (side * bo0) + Vec3(0f, 0.92f, 0f)
                val bBot1 = s1.position + s1.right * (side * bo1) + Vec3(0f, 0.22f, 0f)
                val bTop1 = s1.position + s1.right * (side * bo1) + Vec3(0f, 0.92f, 0f)

                val railCol = when {
                    isHighway && i % 2 == 0 -> floatArrayOf(0.96f, 0.76f, 0.14f)
                    isHighway -> floatArrayOf(0.16f, 0.17f, 0.20f)
                    isSharp && i % 2 == 0 -> floatArrayOf(0.88f, 0.20f, 0.24f)
                    isBridge -> floatArrayOf(0.62f, 0.66f, 0.72f)
                    else -> floatArrayOf(0.45f, 0.48f, 0.54f)
                }
                if (side > 0f) {
                    acc.addQuad(bBot0, bTop0, bTop1, bBot1, railCol[0], railCol[1], railCol[2], 64f, MAT_STATIC)
                } else {
                    acc.addQuad(bTop0, bBot0, bBot1, bTop1, railCol[0], railCol[1], railCol[2], 64f, MAT_STATIC)
                }

                if (i % 2 == 0) {
                    val pBase = s0.position + s0.right * (side * (bo0 + 0.16f))
                    acc.addBox(pBase.x, pBase.y + 0.45f, pBase.z, 0.18f, 0.90f, 0.18f, 0.22f, 0.24f, 0.28f, 32f, MAT_STATIC)
                }
            }

            // Tall Suspension Bridge Pylon Towers & Diagonal Steel Stay Cables
            if (i in listOf(84, 114, 322, 334)) {
                val towerH = if (i < 200) 36f else 28f
                val lTower = s0.position - s0.right * (bo0 + 0.4f)
                val rTower = s0.position + s0.right * (bo0 + 0.4f)
                val towerR = if (i < 200) 0.78f else 0.56f
                val towerG = if (i < 200) 0.24f else 0.58f
                val towerB = if (i < 200) 0.16f else 0.64f
                acc.addBox(lTower.x, lTower.y + towerH * 0.5f - 3f, lTower.z, 1.8f, towerH + 6f, 1.8f, towerR, towerG, towerB, 55f, MAT_CHROME)
                acc.addBox(rTower.x, rTower.y + towerH * 0.5f - 3f, rTower.z, 1.8f, towerH + 6f, 1.8f, towerR, towerG, towerB, 55f, MAT_CHROME)
                // Cross-beams near top & mid pylon
                acc.addOrientedBox(s0.position + Vec3(0f, towerH - 3f, 0f), s0.forward, s0.right, (bo0 + 1f) * 2f, 1.6f, 1.6f, towerR, towerG, towerB, 55f, MAT_CHROME)
                acc.addOrientedBox(s0.position + Vec3(0f, towerH * 0.58f, 0f), s0.forward, s0.right, (bo0 + 0.6f) * 2f, 1.2f, 1.3f, towerR, towerG, towerB, 55f, MAT_CHROME)
                // Red aviation beacon lights atop towers
                acc.addBox(lTower.x, lTower.y + towerH + 0.5f, lTower.z, 0.6f, 0.6f, 0.6f, 1f, 0.18f, 0.14f, 60f, MAT_NEON)
                acc.addBox(rTower.x, rTower.y + towerH + 0.5f, rTower.z, 0.6f, 0.6f, 0.6f, 1f, 0.18f, 0.14f, 60f, MAT_NEON)

                // Fan of Diagonal Steel Stay Cables anchored along bridge deck ahead & behind
                for (cOff in listOf(-6, -4, -2, 2, 4, 6)) {
                    val anchorIdx = (i + cOff + count) % count
                    val aSample = samples[anchorIdx]
                    val aBo = track.barrierOffsetAt(aSample)
                    for (cSide in listOf(-1f, 1f)) {
                        val topPt = (if (cSide > 0) rTower else lTower) + Vec3(0f, towerH - 3.5f - abs(cOff) * 1.4f, 0f)
                        val botPt = aSample.position + aSample.right * (cSide * (aBo + 0.25f)) + Vec3(0f, 0.9f, 0f)
                        val midPt = (topPt + botPt) * 0.5f
                        val dir = (botPt - topPt).normalized()
                        val cLen = (botPt - topPt).length()
                        val cableRight = dir.cross(Vec3(0f, 1f, 0f)).normalized()
                        acc.addOrientedBox(midPt, dir, cableRight, 0.12f, 0.12f, cLen, 0.80f, 0.84f, 0.90f, 95f, MAT_CHROME)
                    }
                }
            }

            // Overhead Green Highway Gantries ("SPEED LIMIT 120" / "DOWNTOWN RACE")
            if (i in listOf(128, 152, 184)) {
                val glPillar = s0.position - s0.right * (bo0 + 0.7f)
                val grPillar = s0.position + s0.right * (bo0 + 0.7f)
                acc.addBox(glPillar.x, glPillar.y + 3.8f, glPillar.z, 0.55f, 7.6f, 0.55f, 0.68f, 0.72f, 0.76f, 70f, MAT_CHROME)
                acc.addBox(grPillar.x, grPillar.y + 3.8f, grPillar.z, 0.55f, 7.6f, 0.55f, 0.68f, 0.72f, 0.76f, 70f, MAT_CHROME)
                val beamPos = s0.position + Vec3(0f, 7.4f, 0f)
                acc.addOrientedBox(beamPos, s0.forward, s0.right, (bo0 + 0.9f) * 2f, 0.45f, 0.50f, 0.65f, 0.70f, 0.75f, 70f, MAT_CHROME)
                // Green Highway Sign Boards + bright white direction trim
                val signLeft = beamPos - s0.right * 4.8f
                val signRight = beamPos + s0.right * 4.8f
                acc.addOrientedBox(signLeft, s0.forward, s0.right, 6.2f, 2.3f, 0.24f, 0.06f, 0.48f, 0.24f, 36f, MAT_STATIC)
                acc.addOrientedBox(signRight, s0.forward, s0.right, 6.2f, 2.3f, 0.24f, 0.06f, 0.48f, 0.24f, 36f, MAT_STATIC)
                acc.addOrientedBox(signLeft + Vec3(0f, 0.3f, 0f) - s0.forward * 0.14f, s0.forward, s0.right, 4.4f, 0.34f, 0.06f, 0.96f, 0.98f, 1.0f, 60f, MAT_NEON)
                acc.addOrientedBox(signRight + Vec3(0f, 0.3f, 0f) - s0.forward * 0.14f, s0.forward, s0.right, 4.4f, 0.34f, 0.06f, 0.96f, 0.98f, 1.0f, 60f, MAT_NEON)
            }

            // Cantilevered 3-Bulb Traffic Signals at City Intersections
            if (s0.zone == WorldZone.CITY && i in listOf(18, 44, 356)) {
                for (side in listOf(-1f, 1f)) {
                    val pBase = s0.position + s0.right * (side * (bo0 + 0.9f))
                    acc.addBox(pBase.x, pBase.y + 3.2f, pBase.z, 0.26f, 6.4f, 0.26f, 0.20f, 0.22f, 0.25f, 48f, MAT_CHROME)
                    val armPos = pBase - s0.right * (side * 2.6f) + Vec3(0f, 6.1f, 0f)
                    acc.addOrientedBox(armPos, s0.forward, s0.right, 5.2f, 0.22f, 0.22f, 0.22f, 0.24f, 0.28f, 48f, MAT_CHROME)
                    val boxPos = pBase - s0.right * (side * 4.0f) + Vec3(0f, 5.5f, 0f)
                    acc.addOrientedBox(boxPos, s0.forward, s0.right, 0.55f, 1.35f, 0.40f, 0.12f, 0.13f, 0.15f, 24f, MAT_STATIC)
                    val greenColor = if (i % 2 == 0) floatArrayOf(0.12f, 0.96f, 0.35f) else floatArrayOf(1.0f, 0.72f, 0.10f)
                    acc.addOrientedBox(boxPos + Vec3(0f, 0.36f, 0f) - s0.forward * 0.22f, s0.forward, s0.right, 0.26f, 0.26f, 0.08f, 1.0f, 0.14f, 0.14f, 60f, MAT_NEON)
                    acc.addOrientedBox(boxPos - s0.forward * 0.22f, s0.forward, s0.right, 0.26f, 0.26f, 0.08f, 1.0f, 0.72f, 0.10f, 60f, MAT_NEON)
                    acc.addOrientedBox(boxPos + Vec3(0f, -0.36f, 0f) - s0.forward * 0.22f, s0.forward, s0.right, 0.26f, 0.26f, 0.08f, greenColor[0], greenColor[1], greenColor[2], 60f, MAT_NEON)
                }
            }

            // Streetlights across City, Bridges & Highway
            if (!isTunnel && !isMountain && i % 6 == 0) {
                for (side in listOf(-1f, 1f)) {
                    if (track.isMainBarrierOpenAt(i, side)) continue
                    if (!isBridge && (i / 6 + (if (side > 0) 0 else 1)) % 2 != 0) continue
                    val poleBase = s0.position + s0.right * (side * (bo0 + 0.95f))
                    val poleH = if (isBridge) 5.8f else 7.0f
                    acc.addBox(poleBase.x, poleBase.y + poleH * 0.5f, poleBase.z, 0.20f, poleH, 0.20f, 0.22f, 0.24f, 0.28f, 48f, MAT_STATIC)
                    val armCenter = poleBase - s0.right * (side * 1.15f) + Vec3(0f, poleH, 0f)
                    acc.addOrientedBox(armCenter, s0.forward, s0.right, 2.3f, 0.14f, 0.22f, 0.22f, 0.24f, 0.28f, 48f, MAT_STATIC)
                    val lampHead = poleBase - s0.right * (side * 2.15f) + Vec3(0f, poleH - 0.10f, 0f)
                    acc.addOrientedBox(lampHead, s0.forward, s0.right, 0.85f, 0.14f, 0.45f, 1.0f, 0.94f, 0.80f, 60f, MAT_NEON)
                }
            }

            // Boulevard Oak/Palm Trees & Alpine Pine Forests
            if (!isTunnel && !isBridge && i % 4 == 0) {
                for (treeSide in listOf(-1f, 1f)) {
                    if (track.isMainBarrierOpenAt(i, treeSide)) continue
                    if (isCityOrHighwaySparse(s0.zone, i, treeSide)) continue
                    val offsetDist = bo0 + 3.4f + ((i * 7 + if (treeSide > 0) 3 else 1) % 6)
                    val tPos = s0.position + s0.right * (treeSide * offsetDist)
                    val nearProj = track.projectPoint(tPos.x, tPos.z)
                    val nearSc = track.projectShortcut(tPos.x, tPos.z)
                    val nearConn = track.projectConnector(tPos.x, tPos.z)
                    if (nearProj.distanceSquared > (track.barrierOffsetAt(nearProj.sample) + 2.2f) * (track.barrierOffsetAt(nearProj.sample) + 2.2f) &&
                        nearSc.distanceSquared > (track.shortcutBarrierOffset + 2.2f) * (track.shortcutBarrierOffset + 2.2f) &&
                        nearConn.distanceSquared > (track.connectorBarrierOffset + 2.2f) * (track.connectorBarrierOffset + 2.2f)
                    ) {
                        val baseY = tPos.y + 0.10f
                        if (isMountain || (isHighway && i > 170)) {
                            // Tall layered Alpine Evergreen Pine Tree
                            acc.addBox(tPos.x, baseY + 1.8f, tPos.z, 0.45f, 3.6f, 0.45f, 0.28f, 0.18f, 0.12f, 8f, MAT_STATIC)
                            addPyramidCone(acc, Vec3(tPos.x, baseY + 2.6f, tPos.z), 2.3f, 4.0f, 0.08f, 0.30f, 0.14f)
                            addPyramidCone(acc, Vec3(tPos.x, baseY + 4.8f, tPos.z), 1.8f, 3.6f, 0.10f, 0.35f, 0.16f)
                            addPyramidCone(acc, Vec3(tPos.x, baseY + 6.8f, tPos.z), 1.2f, 2.8f, 0.12f, 0.40f, 0.19f)
                        } else if (isHighway && i % 8 == 0) {
                            // Coastal Palm Tree along sun-drenched highway
                            acc.addBox(tPos.x, baseY + 3.5f, tPos.z, 0.40f, 7.0f, 0.40f, 0.42f, 0.30f, 0.20f, 8f, MAT_STATIC)
                            addPyramidCone(acc, Vec3(tPos.x, baseY + 6.6f, tPos.z), 2.8f, 1.5f, 0.14f, 0.46f, 0.16f)
                        } else {
                            // City Oak Tree in planter
                            acc.addBox(tPos.x, baseY + 0.22f, tPos.z, 1.5f, 0.45f, 1.5f, 0.45f, 0.47f, 0.50f, 16f, MAT_STATIC)
                            acc.addBox(tPos.x, baseY + 1.5f, tPos.z, 0.36f, 2.5f, 0.36f, 0.30f, 0.20f, 0.14f, 8f, MAT_STATIC)
                            addPyramidCone(acc, Vec3(tPos.x, baseY + 2.5f, tPos.z), 1.85f, 3.2f, 0.12f, 0.38f, 0.18f)
                        }
                    }
                }
            }
        }

        // 2B. Shortcut & Highway Cross-Connector Curbs, Guardrails & Portals
        addBranchSideGeometry(acc, track.shortcutSamples, track.shortcutHalfWidth, track.shortcutBarrierOffset, isCyan = true)
        addBranchSideGeometry(acc, track.connectorSamples, track.connectorHalfWidth, track.connectorBarrierOffset, isCyan = false)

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

            acc.addQuad(bl, br, frTop, flTop, 0.22f, 0.25f, 0.30f, 52f, MAT_STATIC)
            acc.addQuad(flBot, frBot, frTop, flTop, 1.0f, 0.65f, 0.08f, 60f, MAT_NEON)
            acc.addTriangle(bl, flTop, flBot, 0.16f, 0.18f, 0.22f, 24f, MAT_STATIC)
            acc.addTriangle(br, frBot, frTop, 0.16f, 0.18f, 0.22f, 24f, MAT_STATIC)

            for (stepIdx in 1..4) {
                val u = stepIdx / 4.5f
                val stripPos = center + fwd * (-hlRamp + u * ramp.length) + Vec3(0f, u * hRamp + 0.06f, 0f)
                val colR = if (stepIdx == 4) 0.06f else 1.0f
                val colG = if (stepIdx == 4) 0.92f else 0.72f
                val colB = if (stepIdx == 4) 1.0f else 0.10f
                acc.addOrientedBox(stripPos, fwd, right, ramp.width * 0.76f, 0.06f, 0.48f, colR, colG, colB, 60f, MAT_NEON)
            }
            for (sSide in listOf(-1f, 1f)) {
                val s0 = center - fwd * hlRamp + right * (sSide * (hwRamp - 0.14f)) + Vec3(0f, 0.16f, 0f)
                val s1 = center + fwd * hlRamp + right * (sSide * (hwRamp - 0.14f)) + Vec3(0f, hRamp + 0.16f, 0f)
                val railMid = (s0 + s1) * 0.5f
                val slopeDir = (s1 - s0).normalized()
                val slopeRight = slopeDir.cross(Vec3(0f, 1f, 0f)).normalized()
                acc.addOrientedBox(railMid, slopeDir, slopeRight, 0.20f, 0.22f, ramp.length, 1.0f, 0.62f, 0.08f, 60f, MAT_NEON)
            }
        }

        // 3. Roadside City Skyscrapers, Residential Houses, Shops & Gas Stations
        val buildingPalettes = listOf(
            floatArrayOf(0.24f, 0.29f, 0.36f),
            floatArrayOf(0.38f, 0.34f, 0.31f),
            floatArrayOf(0.22f, 0.23f, 0.27f),
            floatArrayOf(0.30f, 0.35f, 0.40f),
            floatArrayOf(0.42f, 0.38f, 0.34f),
        )
        val neonColors = listOf(
            floatArrayOf(0.05f, 0.88f, 1.0f),
            floatArrayOf(1.0f, 0.18f, 0.35f),
            floatArrayOf(1.0f, 0.72f, 0.10f),
        )
        val placedBuildings = ArrayList<Triple<Float, Float, Float>>()

        fun canPlaceStructure(bx: Float, bz: Float, halfDiag: Float): Boolean {
            val proj = track.projectPoint(bx, bz)
            val safeClearance = track.barrierOffsetAt(proj.sample) + halfDiag + 4.0f
            if (proj.distanceSquared < safeClearance * safeClearance) return false
            val scProj = track.projectShortcut(bx, bz)
            val scClr = track.shortcutBarrierOffset + halfDiag + 3.5f
            if (scProj.distanceSquared < scClr * scClr) return false
            val connProj = track.projectConnector(bx, bz)
            val connClr = track.connectorBarrierOffset + halfDiag + 3.5f
            if (connProj.distanceSquared < connClr * connClr) return false
            for ((ox, oz, oRad) in placedBuildings) {
                val dx = bx - ox
                val dz = bz - oz
                val minSep = halfDiag + oRad - 0.5f
                if (dx * dx + dz * dz < minSep * minSep) return false
            }
            placedBuildings.add(Triple(bx, bz, halfDiag))
            return true
        }

        // Gas Station & Convenience Shop near Highway / City Boulevard
        for (gsIdx in listOf(36, 134, 368)) {
            val gsSample = samples[gsIdx]
            val side = if (gsIdx == 134) 1f else -1f
            val dist = track.barrierOffsetAt(gsSample) + 12.5f
            val gPos = gsSample.position + gsSample.right * (side * dist)
            if (canPlaceStructure(gPos.x, gPos.z, 11f)) {
                val baseY = gsSample.position.y - 0.1f
                // Red-canopy Fuel Station Roof & Pillars
                acc.addOrientedBox(Vec3(gPos.x, baseY + 4.4f, gPos.z), gsSample.forward, gsSample.right, 10.5f, 0.75f, 13.5f, 0.86f, 0.14f, 0.16f, 55f, MAT_STATIC)
                acc.addOrientedBox(Vec3(gPos.x, baseY + 4.4f, gPos.z) - gsSample.right * (side * 5.2f), gsSample.forward, gsSample.right, 0.35f, 0.38f, 13.2f, 1.0f, 0.92f, 0.35f, 60f, MAT_NEON)
                for (pz in listOf(-4.2f, 4.2f)) {
                    val p = Vec3(gPos.x, baseY + 2.1f, gPos.z) + gsSample.forward * pz
                    acc.addBox(p.x, p.y, p.z, 0.55f, 4.2f, 0.55f, 0.85f, 0.87f, 0.90f, 64f, MAT_CHROME)
                    // Fuel pump islands
                    val pump = Vec3(gPos.x, baseY + 0.95f, gPos.z) + gsSample.forward * (pz * 0.45f)
                    acc.addBox(pump.x, pump.y, pump.z, 1.1f, 1.9f, 0.8f, 0.20f, 0.52f, 0.88f, 48f, MAT_STATIC)
                }
                // Mini-Mart Shop behind pumps
                val shopPos = gPos + gsSample.right * (side * 6.5f)
                acc.addOrientedBox(Vec3(shopPos.x, baseY + 2.4f, shopPos.z), gsSample.forward, gsSample.right, 6.2f, 4.8f, 12.0f, 0.86f, 0.82f, 0.76f, 40f, MAT_BUILDING)
            }
        }

        // Downtown Skyscrapers, Suburb Houses & Shops along City & West Highway
        for (i in 0 until count step 4) {
            val s = samples[i]
            if (s.zone == WorldZone.COASTAL_BRIDGE || s.zone == WorldZone.VALLEY_BRIDGE ||
                s.zone == WorldZone.TUNNEL || s.zone == WorldZone.MOUNTAIN
            ) continue

            for (side in listOf(-1f, 1f)) {
                // Keep East Ocean vista clear on outer side of Coastal Highway (side = -1f)
                if (s.zone == WorldZone.HIGHWAY && side < 0f) continue
                val seed = i * 31 + if (side > 0) 7 else 19
                val boLocal = track.barrierOffsetAt(s)
                val isSuburbOrShop = (i > 340 || (s.zone == WorldZone.HIGHWAY && i % 8 == 0))

                if (isSuburbOrShop) {
                    // Charming Pitched-Roof House or Roadside Shop
                    val bw = 9.5f + (abs(seed * 5) % 4)
                    val bd = 9.5f + (abs(seed * 7) % 4)
                    val bh = 5.2f + (abs(seed) % 3) * 1.4f
                    val distFromRoad = boLocal + 6.5f + bd * 0.5f
                    val bPos = s.position + s.right * (side * distFromRoad)
                    val hd = sqrt(bw * bw + bd * bd) * 0.5f
                    if (canPlaceStructure(bPos.x, bPos.z, hd)) {
                        val by = s.position.y - 0.1f
                        val wallR = 0.72f + (abs(seed) % 3) * 0.08f
                        val wallG = 0.66f + (abs(seed * 3) % 3) * 0.07f
                        val wallB = 0.58f + (abs(seed * 5) % 3) * 0.08f
                        acc.addOrientedBox(Vec3(bPos.x, by + bh * 0.5f, bPos.z), s.forward, s.right * (-side), bw, bh, bd, wallR, wallG, wallB, 28f, MAT_BUILDING)
                        // Pitched terracotta / charcoal gable roof
                        val roofCol = if (seed % 2 == 0) floatArrayOf(0.68f, 0.24f, 0.18f) else floatArrayOf(0.24f, 0.28f, 0.34f)
                        addPyramidCone(acc, Vec3(bPos.x, by + bh, bPos.z), max(bw, bd) * 0.68f, 3.2f, roofCol[0], roofCol[1], roofCol[2])
                    }
                } else {
                    // Modern Downtown Skyscraper
                    val bw = 13f + (abs(seed * 7) % 8).toFloat()
                    val bd = 13f + (abs(seed * 11) % 7).toFloat()
                    val bh = 22f + (abs(seed * 17) % 58).toFloat()
                    val distFromRoad = boLocal + 7.8f + bd * 0.5f + (abs(seed) % 4)
                    val bPos = s.position + s.right * (side * distFromRoad)
                    val hd = sqrt(bw * bw + bd * bd) * 0.5f
                    if (canPlaceStructure(bPos.x, bPos.z, hd)) {
                        val pal = buildingPalettes[abs(seed) % buildingPalettes.size]
                        val by = -0.05f
                        acc.addOrientedBox(Vec3(bPos.x, by + bh * 0.5f, bPos.z), s.forward, s.right * (-side), bw, bh, bd, pal[0], pal[1], pal[2], 64f, MAT_BUILDING)
                        if (bh > 34f) {
                            val topH = bh * 0.22f
                            acc.addOrientedBox(Vec3(bPos.x, by + bh + topH * 0.5f, bPos.z), s.forward, s.right * (-side), bw * 0.70f, topH, bd * 0.70f, pal[0] * 1.08f, pal[1] * 1.08f, pal[2] * 1.08f, 72f, MAT_BUILDING)
                            val neon = neonColors[abs(seed) % neonColors.size]
                            acc.addBox(bPos.x, by + bh + topH + 3.0f, bPos.z, 0.45f, 6.0f, 0.45f, 0.7f, 0.75f, 0.8f, 80f, MAT_CHROME)
                            acc.addBox(bPos.x, by + bh + topH + 6.2f, bPos.z, 0.8f, 0.8f, 0.8f, neon[0], neon[1], neon[2], 60f, MAT_NEON)
                        }
                        if (i % 8 == 0) {
                            val neon = neonColors[abs(seed + 1) % neonColors.size]
                            val signCenter = Vec3(bPos.x, by + 5.2f, bPos.z) + s.right * (side * (bd * 0.52f))
                            acc.addOrientedBox(signCenter, s.forward, s.right * (-side), bw * 0.55f, 1.5f, 0.35f, neon[0], neon[1], neon[2], 60f, MAT_NEON)
                        }
                    }
                }
            }
        }

        // Dense Downtown Urban Core Skyscrapers (confined cleanly to City District x in -140..135, z in -290..115)
        var gx = -125f
        var gridSeed = 101
        while (gx <= 130f) {
            var gz = -280f
            while (gz <= 105f) {
                gridSeed += 17
                val jx = gx + ((gridSeed * 13) % 9 - 4).toFloat()
                val jz = gz + ((gridSeed * 23) % 9 - 4).toFloat()
                val bw = 15f + (abs(gridSeed * 5) % 10).toFloat()
                val bd = 15f + (abs(gridSeed * 9) % 10).toFloat()
                val bh = 24f + (abs(gridSeed * 19) % 66).toFloat()
                val hd = sqrt(bw * bw + bd * bd) * 0.5f
                if (canPlaceStructure(jx, jz, hd)) {
                    val pal = buildingPalettes[abs(gridSeed) % buildingPalettes.size]
                    acc.addBox(jx, bh * 0.5f - 0.05f, jz, bw, bh, bd, pal[0], pal[1], pal[2], 64f, MAT_BUILDING)
                }
                gz += 36f
            }
            gx += 36f
        }

        // 4. Sculpted 3D Alpine Mountains, Green Hills, Snow-Capped Peaks & Waterfall Cliffs
        for (i in 210 until 322 step 7) {
            val s = samples[i]
            val outerPos = s.position - s.right * (36f + (i % 3) * 14f)
            val height = 42f + ((i * 13) % 44).toFloat()
            val radius = 28f + ((i * 7) % 18).toFloat()
            addMountainPeak(acc, Vec3(outerPos.x, -4f, outerPos.z), radius, height + s.position.y * 0.7f, seed = i, snowCap = height > 52f)

            if (i in 248..296 && i % 14 == 0) {
                val innerPos = s.position + s.right * (34f + (i % 2) * 10f)
                addMountainPeak(acc, Vec3(innerPos.x, -4f, innerPos.z), 24f, 34f + s.position.y * 0.65f, seed = i + 55, snowCap = false)
            }
        }
        // Grand Snow-Capped Alpine Range framing the distant North-South mountain horizon
        val mountainBackdrops = listOf(
            Vec3(190f, -4f, 495f) to 95f,
            Vec3(85f, -4f, 520f) to 122f,
            Vec3(-30f, -4f, 515f) to 114f,
            Vec3(-145f, -4f, 485f) to 105f,
            Vec3(-245f, -4f, 405f) to 92f,
            Vec3(320f, -4f, 455f) to 86f,
            Vec3(450f, -4f, 425f) to 80f,
            Vec3(555f, -4f, 345f) to 68f,
        )
        mountainBackdrops.forEachIndexed { idx, (pos, h) ->
            addMountainPeak(acc, pos, radius = 58f + (idx % 3) * 12f, height = h, seed = idx + 300, snowCap = true)
        }
        // Green Foothills framing inland side of Coastal Highway & Canyon Valley
        val greenHills = listOf(
            Vec3(520f, -2f, -45f), Vec3(515f, -2f, 55f), Vec3(495f, -2f, 155f),
            Vec3(335f, -2f, 20f), Vec3(175f, -2f, 210f), Vec3(-40f, -2f, 235f),
        )
        greenHills.forEachIndexed { idx, pos ->
            addMountainPeak(acc, pos, radius = 36f, height = 22f + (idx % 3) * 7f, seed = idx + 700, snowCap = false, isGreenHill = true)
        }

        // 5. Downtown Glass & Steel Pedestrian Skybridge Overpass at Start/Finish (sample 0)
        val start = samples[0]
        val startBo = track.barrierOffsetAt(start)
        val leftPillar = start.position - start.right * (startBo + 1.2f)
        val rightPillar = start.position + start.right * (startBo + 1.2f)
        val bridgeY = 6.6f
        acc.addBox(leftPillar.x, leftPillar.y + 4.4f, leftPillar.z, 2.2f, 8.8f, 2.4f, 0.24f, 0.26f, 0.30f, 60f, MAT_BUILDING)
        acc.addBox(rightPillar.x, rightPillar.y + 4.4f, rightPillar.z, 2.2f, 8.8f, 2.4f, 0.24f, 0.26f, 0.30f, 60f, MAT_BUILDING)
        val spanCenter = start.position + Vec3(0f, bridgeY + 1.1f, 0f)
        acc.addOrientedBox(spanCenter, start.forward, start.right, (startBo + 1.2f) * 2f, 0.5f, 2.6f, 0.22f, 0.24f, 0.28f, 70f, MAT_CHROME)
        acc.addOrientedBox(spanCenter + Vec3(0f, 1.3f, 0f), start.forward, start.right, (startBo + 1.2f) * 2f, 2.0f, 2.2f, 1f, 1f, 1f, 130f, MAT_GLASS)
        acc.addOrientedBox(spanCenter + Vec3(0f, 2.4f, 0f), start.forward, start.right, (startBo + 1.2f) * 2f, 0.35f, 2.7f, 0.20f, 0.22f, 0.26f, 70f, MAT_CHROME)
        acc.addOrientedBox(spanCenter + Vec3(0f, 0.1f, 0f) + start.forward * 1.35f, start.forward, start.right, 14f, 0.45f, 0.15f, 1.0f, 0.18f, 0.30f, 60f, MAT_NEON)
        acc.addOrientedBox(spanCenter + Vec3(0f, 0.1f, 0f) - start.forward * 1.35f, start.forward, start.right, 14f, 0.45f, 0.15f, 0.10f, 0.85f, 1.0f, 60f, MAT_NEON)

        return SurfaceMesh(acc.toFloatArray())
    }

    private fun isCityOrHighwaySparse(zone: WorldZone, idx: Int, side: Float): Boolean {
        if (zone == WorldZone.HIGHWAY && side < 0f && idx % 8 != 0) return true
        if (zone == WorldZone.CITY && idx % 8 != 0) return true
        return false
    }

    private fun addBranchSideGeometry(
        acc: SurfaceAccumulator,
        branch: List<com.example.game.TrackSample>,
        hw: Float,
        bo: Float,
        isCyan: Boolean,
    ) {
        val gR = if (isCyan) 0.15f else 0.92f
        val gG = if (isCyan) 0.72f else 0.58f
        val gB = if (isCyan) 0.92f else 0.14f
        for (i in 4 until branch.size - 5) {
            val s0 = branch[i]
            val s1 = branch[i + 1]
            for (side in listOf(-1f, 1f)) {
                val curbIn0 = s0.position + s0.right * (side * hw) + Vec3(0f, 0.02f, 0f)
                val curbIn1 = s1.position + s1.right * (side * hw) + Vec3(0f, 0.02f, 0f)
                val curbTop0 = s0.position + s0.right * (side * (hw + 0.32f)) + Vec3(0f, 0.16f, 0f)
                val curbTop1 = s1.position + s1.right * (side * (hw + 0.32f)) + Vec3(0f, 0.16f, 0f)
                val swOut0 = s0.position + s0.right * (side * (bo + 4.0f)) + Vec3(0f, 0.16f, 0f)
                val swOut1 = s1.position + s1.right * (side * (bo + 4.0f)) + Vec3(0f, 0.16f, 0f)
                val drop0 = Vec3(swOut0.x, -0.25f, swOut0.z)
                val drop1 = Vec3(swOut1.x, -0.25f, swOut1.z)

                val cR = if (i % 2 == 0) gR else 0.38f
                val cG = if (i % 2 == 0) gG else 0.42f
                val cB = if (i % 2 == 0) gB else 0.46f
                if (side > 0f) {
                    acc.addQuad(curbIn0, curbTop0, curbTop1, curbIn1, cR, cG, cB, 20f, MAT_STATIC)
                    acc.addQuad(curbTop0, swOut0, swOut1, curbTop1, 0.28f, 0.30f, 0.34f, 14f, MAT_STATIC)
                    acc.addQuad(swOut0, drop0, drop1, swOut1, 0.18f, 0.20f, 0.23f, 10f, MAT_STATIC)
                } else {
                    acc.addQuad(curbTop0, curbIn0, curbIn1, curbTop1, cR, cG, cB, 20f, MAT_STATIC)
                    acc.addQuad(swOut0, curbTop0, curbTop1, swOut1, 0.28f, 0.30f, 0.34f, 14f, MAT_STATIC)
                    acc.addQuad(drop0, swOut0, swOut1, drop1, 0.18f, 0.20f, 0.23f, 10f, MAT_STATIC)
                }

                val bBot0 = s0.position + s0.right * (side * bo) + Vec3(0f, 0.30f, 0f)
                val bTop0 = s0.position + s0.right * (side * bo) + Vec3(0f, 0.74f, 0f)
                val bBot1 = s1.position + s1.right * (side * bo) + Vec3(0f, 0.30f, 0f)
                val bTop1 = s1.position + s1.right * (side * bo) + Vec3(0f, 0.74f, 0f)
                if (side > 0f) {
                    acc.addQuad(bBot0, bTop0, bTop1, bBot1, gR, gG, gB, 52f, MAT_STATIC)
                } else {
                    acc.addQuad(bTop0, bBot0, bBot1, bTop1, gR, gG, gB, 52f, MAT_STATIC)
                }
            }
        }
        for (gateSampleIdx in listOf(4, branch.size - 5)) {
            val gs = branch[gateSampleIdx.coerceIn(branch.indices)]
            val glPillar = gs.position - gs.right * (bo + 0.4f)
            val grPillar = gs.position + gs.right * (bo + 0.4f)
            acc.addBox(glPillar.x, glPillar.y + 3.0f, glPillar.z, 0.75f, 6.0f, 0.75f, 0.24f, 0.27f, 0.32f, 64f, MAT_CHROME)
            acc.addBox(grPillar.x, grPillar.y + 3.0f, grPillar.z, 0.75f, 6.0f, 0.75f, 0.24f, 0.27f, 0.32f, 64f, MAT_CHROME)
            val beamPos = gs.position + Vec3(0f, 5.75f, 0f)
            acc.addOrientedBox(beamPos, gs.forward, gs.right, (bo + 0.8f) * 2f, 0.75f, 0.75f, 0.20f, 0.24f, 0.29f, 64f, MAT_CHROME)
            acc.addOrientedBox(beamPos - gs.forward * 0.40f, gs.forward, gs.right, (bo - 0.5f) * 2f, 0.42f, 0.14f, gR, gG, gB, 60f, MAT_NEON)
            acc.addOrientedBox(beamPos + gs.forward * 0.40f, gs.forward, gs.right, (bo - 0.5f) * 2f, 0.42f, 0.14f, 1.0f, 0.72f, 0.10f, 60f, MAT_NEON)
        }
    }

    private fun addMountainPeak(
        acc: SurfaceAccumulator,
        baseCenter: Vec3,
        radius: Float,
        height: Float,
        seed: Int,
        snowCap: Boolean,
        isGreenHill: Boolean = false,
    ) {
        val sides = 7
        val snowFrac = if (snowCap) 0.68f else 1.0f
        val splitY = height * snowFrac
        val splitR = radius * (1f - snowFrac * 0.92f)

        val baseR = if (isGreenHill) 0.14f else 0.22f
        val baseG = if (isGreenHill) 0.34f else 0.28f
        val baseB = if (isGreenHill) 0.14f else 0.17f

        val midR = if (isGreenHill) 0.18f else 0.38f
        val midG = if (isGreenHill) 0.42f else 0.32f
        val midB = if (isGreenHill) 0.17f else 0.25f

        for (k in 0 until sides) {
            val a0 = (k.toFloat() / sides) * (2f * PI.toFloat()) + (seed % 5) * 0.2f
            val a1 = ((k + 1).toFloat() / sides) * (2f * PI.toFloat()) + (seed % 5) * 0.2f
            val jitter0 = 0.86f + ((seed * (k + 3)) % 5) * 0.06f
            val jitter1 = 0.86f + ((seed * ((k + 1) % sides + 3)) % 5) * 0.06f
            val b0 = baseCenter + Vec3(cos(a0) * radius * jitter0, 0f, sin(a0) * radius * jitter0)
            val b1 = baseCenter + Vec3(cos(a1) * radius * jitter1, 0f, sin(a1) * radius * jitter1)

            if (snowCap) {
                val m0 = baseCenter + Vec3(cos(a0) * splitR * jitter0, splitY, sin(a0) * splitR * jitter0)
                val m1 = baseCenter + Vec3(cos(a1) * splitR * jitter1, splitY, sin(a1) * splitR * jitter1)
                val apex = baseCenter + Vec3(0f, height, 0f)
                val rColR = if (k % 2 == 0) baseR else midR
                val rColG = if (k % 2 == 0) baseG else midG
                val rColB = if (k % 2 == 0) baseB else midB
                acc.addQuad(b0, m0, m1, b1, rColR, rColG, rColB, 8f, MAT_STATIC)
                acc.addTriangle(m0, apex, m1, 0.90f, 0.93f, 0.97f, 18f, MAT_STATIC)
            } else {
                val apex = baseCenter + Vec3(0f, height, 0f)
                val colR = if (k % 2 == 0) baseR else midR
                val colG = if (k % 2 == 0) baseG else midG
                val colB = if (k % 2 == 0) baseB else midB
                acc.addTriangle(b0, apex, b1, colR, colG, colB, 8f, MAT_STATIC)
            }
        }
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
