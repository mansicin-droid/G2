package com.example.game3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved VBO mesh: [px, py, pz, nx, ny, nz, u, v, r, g, b] = 11 floats (44 bytes).
 */
class Mesh(data: FloatArray) {
    val vertexCount: Int = data.size / 11
    private val vboId: Int

    init {
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        vboId = ids[0]
        val bb = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        bb.put(data).position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, bb, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun draw(aPosition: Int, aNormal: Int = -1, aUv: Int = -1, aColor: Int = -1) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        val stride = 11 * 4
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, stride, 0)
        if (aNormal >= 0) {
            GLES20.glEnableVertexAttribArray(aNormal)
            GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
        }
        if (aUv >= 0) {
            GLES20.glEnableVertexAttribArray(aUv)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, 6 * 4)
        }
        if (aColor >= 0) {
            GLES20.glEnableVertexAttribArray(aColor)
            GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, stride, 8 * 4)
        }
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
        GLES20.glDisableVertexAttribArray(aPosition)
        if (aNormal >= 0) GLES20.glDisableVertexAttribArray(aNormal)
        if (aUv >= 0) GLES20.glDisableVertexAttribArray(aUv)
        if (aColor >= 0) GLES20.glDisableVertexAttribArray(aColor)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }
}

object MeshFactory {

    private class Builder {
        private val list = ArrayList<Float>(2048)

        fun v(
            px: Float, py: Float, pz: Float,
            nx: Float, ny: Float, nz: Float,
            u: Float, vCoord: Float,
            r: Float, g: Float, b: Float
        ) {
            list.add(px); list.add(py); list.add(pz)
            list.add(nx); list.add(ny); list.add(nz)
            list.add(u); list.add(vCoord)
            list.add(r); list.add(g); list.add(b)
        }

        fun triFlat(
            ax: Float, ay: Float, az: Float, au: Float, av: Float,
            bx: Float, by: Float, bz: Float, bu: Float, bv: Float,
            cx: Float, cy: Float, cz: Float, cu: Float, cv: Float,
            r: Float, g: Float, b: Float
        ) {
            val ux = bx - ax; val uy = by - ay; val uz = bz - az
            val vx = cx - ax; val vy = cy - ay; val vz = cz - az
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            nx /= len; ny /= len; nz /= len
            v(ax, ay, az, nx, ny, nz, au, av, r, g, b)
            v(bx, by, bz, nx, ny, nz, bu, bv, r, g, b)
            v(cx, cy, cz, nx, ny, nz, cu, cv, r, g, b)
        }

        fun quadFlat(
            ax: Float, ay: Float, az: Float, au: Float, av: Float,
            bx: Float, by: Float, bz: Float, bu: Float, bv: Float,
            cx: Float, cy: Float, cz: Float, cu: Float, cv: Float,
            dx: Float, dy: Float, dz: Float, du: Float, dv: Float,
            r: Float, g: Float, b: Float
        ) {
            triFlat(ax, ay, az, au, av, bx, by, bz, bu, bv, cx, cy, cz, cu, cv, r, g, b)
            triFlat(ax, ay, az, au, av, cx, cy, cz, cu, cv, dx, dy, dz, du, dv, r, g, b)
        }

        fun addBox(
            minX: Float, minY: Float, minZ: Float,
            maxX: Float, maxY: Float, maxZ: Float,
            uvScale: Float,
            r: Float, g: Float, b: Float
        ) {
            // Top
            quadFlat(
                minX, maxY, minZ, 0f, 0f,
                minX, maxY, maxZ, 0f, uvScale,
                maxX, maxY, maxZ, uvScale, uvScale,
                maxX, maxY, minZ, uvScale, 0f, r, g, b
            )
            // Bottom
            quadFlat(
                minX, minY, maxZ, 0f, 0f,
                minX, minY, minZ, 0f, uvScale,
                maxX, minY, minZ, uvScale, uvScale,
                maxX, minY, maxZ, uvScale, 0f, r * 0.85f, g * 0.85f, b * 0.85f
            )
            // Front
            quadFlat(
                minX, minY, maxZ, 0f, uvScale,
                maxX, minY, maxZ, uvScale, uvScale,
                maxX, maxY, maxZ, uvScale, 0f,
                minX, maxY, maxZ, 0f, 0f, r * 0.95f, g * 0.95f, b * 0.95f
            )
            // Back
            quadFlat(
                maxX, minY, minZ, 0f, uvScale,
                minX, minY, minZ, uvScale, uvScale,
                minX, maxY, minZ, uvScale, 0f,
                maxX, maxY, minZ, 0f, 0f, r * 0.90f, g * 0.90f, b * 0.90f
            )
            // Right
            quadFlat(
                maxX, minY, maxZ, 0f, uvScale,
                maxX, minY, minZ, uvScale, uvScale,
                maxX, maxY, minZ, uvScale, 0f,
                maxX, maxY, maxZ, 0f, 0f, r * 0.96f, g * 0.96f, b * 0.96f
            )
            // Left
            quadFlat(
                minX, minY, minZ, 0f, uvScale,
                minX, minY, maxZ, uvScale, uvScale,
                minX, maxY, maxZ, uvScale, 0f,
                minX, maxY, minZ, 0f, 0f, r * 0.92f, g * 0.92f, b * 0.92f
            )
        }

        fun build(): Mesh = Mesh(list.toFloatArray())
    }

    /**
     * Smoothly beveled floating island grassy cap (top y=0, lip down to y=-0.28).
     * Uses rounded superellipse profile so islands look organic rather than rigid cubes.
     */
    fun createRoundedIslandTop(segments: Int = 24): Mesh {
        val b = Builder()
        fun superEllipse(angle: Float, radiusScale: Float): Pair<Float, Float> {
            val c = cos(angle)
            val s = sin(angle)
            // Power 0.38 creates a friendly rounded-square organic island footprint
            val rx = Math.signum(c) * Math.pow(Math.abs(c).toDouble(), 0.38).toFloat() * 0.52f * radiusScale
            val rz = Math.signum(s) * Math.pow(Math.abs(s).toDouble(), 0.38).toFloat() * 0.52f * radiusScale
            return rx to rz
        }

        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val (x0In, z0In) = superEllipse(a0, 0.92f)
            val (x1In, z1In) = superEllipse(a1, 0.92f)
            val (x0Out, z0Out) = superEllipse(a0, 1.0f)
            val (x1Out, z1Out) = superEllipse(a1, 1.0f)
            val (x0Bot, z0Bot) = superEllipse(a0, 0.95f)
            val (x1Bot, z1Bot) = superEllipse(a1, 0.95f)

            // Center flat grassy surface
            b.v(0f, 0f, 0f, 0f, 1f, 0f, 1.5f, 1.5f, 1f, 1f, 1f)
            b.v(x1In, 0f, z1In, 0f, 1f, 0f, (x1In + 0.55f) * 3f, (z1In + 0.55f) * 3f, 1f, 1f, 1f)
            b.v(x0In, 0f, z0In, 0f, 1f, 0f, (x0In + 0.55f) * 3f, (z0In + 0.55f) * 3f, 1f, 1f, 1f)

            // Beveled grassy top rim
            val nx0 = cos(a0); val nz0 = sin(a0)
            val nx1 = cos(a1); val nz1 = sin(a1)
            b.v(x0In, 0f, z0In, 0f, 1f, 0f, (x0In + 0.55f) * 3f, (z0In + 0.55f) * 3f, 1f, 1f, 1f)
            b.v(x1In, 0f, z1In, 0f, 1f, 0f, (x1In + 0.55f) * 3f, (z1In + 0.55f) * 3f, 1f, 1f, 1f)
            b.v(x1Out, -0.07f, z1Out, nx1 * 0.6f, 0.8f, nz1 * 0.6f, (x1Out + 0.55f) * 3f, (z1Out + 0.55f) * 3f, 0.95f, 0.98f, 0.95f)

            b.v(x0In, 0f, z0In, 0f, 1f, 0f, (x0In + 0.55f) * 3f, (z0In + 0.55f) * 3f, 1f, 1f, 1f)
            b.v(x1Out, -0.07f, z1Out, nx1 * 0.6f, 0.8f, nz1 * 0.6f, (x1Out + 0.55f) * 3f, (z1Out + 0.55f) * 3f, 0.95f, 0.98f, 0.95f)
            b.v(x0Out, -0.07f, z0Out, nx0 * 0.6f, 0.8f, nz0 * 0.6f, (x0Out + 0.55f) * 3f, (z0Out + 0.55f) * 3f, 0.95f, 0.98f, 0.95f)

            // Overhanging grassy lip skirt
            b.v(x0Out, -0.07f, z0Out, nx0, -0.1f, nz0, i / 4f, 0f, 0.90f, 0.95f, 0.88f)
            b.v(x1Out, -0.07f, z1Out, nx1, -0.1f, nz1, (i + 1) / 4f, 0f, 0.90f, 0.95f, 0.88f)
            b.v(x1Bot, -0.26f, z1Bot, nx1, -0.3f, nz1, (i + 1) / 4f, 0.5f, 0.72f, 0.82f, 0.72f)

            b.v(x0Out, -0.07f, z0Out, nx0, -0.1f, nz0, i / 4f, 0f, 0.90f, 0.95f, 0.88f)
            b.v(x1Bot, -0.26f, z1Bot, nx1, -0.3f, nz1, (i + 1) / 4f, 0.5f, 0.72f, 0.82f, 0.72f)
            b.v(x0Bot, -0.26f, z0Bot, nx0, -0.3f, nz0, i / 4f, 0.5f, 0.72f, 0.82f, 0.72f)
        }
        return b.build()
    }

    /**
     * Multi-tiered rocky spire underside matching the superellipse footprint.
     */
    fun createRockyIslandUnder(segments: Int = 24): Mesh {
        val b = Builder()
        fun ringPt(angle: Float, scale: Float, wobble: Float): Pair<Float, Float> {
            val c = cos(angle)
            val s = sin(angle)
            val mod = 1f + wobble * sin(angle * 5f + 0.7f)
            val rx = Math.signum(c) * Math.pow(Math.abs(c).toDouble(), 0.40).toFloat() * 0.49f * scale * mod
            val rz = Math.signum(s) * Math.pow(Math.abs(s).toDouble(), 0.40).toFloat() * 0.49f * scale * mod
            return rx to rz
        }

        val yLevels = floatArrayOf(-0.22f, -0.68f, -1.15f, -1.65f)
        val scales = floatArrayOf(0.96f, 0.82f, 0.46f, 0.08f)
        val wobbles = floatArrayOf(0.03f, 0.07f, 0.11f, 0.0f)

        for (lvl in 0 until yLevels.lastIndex) {
            val y0 = yLevels[lvl]; val y1 = yLevels[lvl + 1]
            val s0 = scales[lvl]; val s1 = scales[lvl + 1]
            val w0 = wobbles[lvl]; val w1 = wobbles[lvl + 1]
            for (i in 0 until segments) {
                val a0 = (2.0 * PI * i / segments).toFloat()
                val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
                val (x00, z00) = ringPt(a0, s0, w0)
                val (x10, z10) = ringPt(a1, s0, w0)
                val (x01, z01) = ringPt(a0, s1, w1)
                val (x11, z11) = ringPt(a1, s1, w1)
                val u0 = (i.toFloat() / segments) * 3f
                val u1 = ((i + 1).toFloat() / segments) * 3f
                val v0 = lvl * 0.45f
                val v1 = (lvl + 1) * 0.45f
                b.quadFlat(
                    x00, y0, z00, u0, v0,
                    x10, y0, z10, u1, v0,
                    x11, y1, z11, u1, v1,
                    x01, y1, z01, u0, v1,
                    1f, 1f, 1f
                )
            }
        }
        return b.build()
    }

    fun createSmoothSphere(radius: Float = 0.5f, stacks: Int = 16, slices: Int = 22): Mesh {
        val b = Builder()
        for (i in 0 until stacks) {
            val lat0 = PI * (-0.5 + i.toDouble() / stacks)
            val lat1 = PI * (-0.5 + (i + 1).toDouble() / stacks)
            val y0 = sin(lat0).toFloat(); val c0 = cos(lat0).toFloat()
            val y1 = sin(lat1).toFloat(); val c1 = cos(lat1).toFloat()
            val v0 = i.toFloat() / stacks
            val v1 = (i + 1).toFloat() / stacks
            for (j in 0 until slices) {
                val lon0 = 2.0 * PI * j / slices
                val lon1 = 2.0 * PI * (j + 1) / slices
                val u0 = j.toFloat() / slices
                val u1 = (j + 1).toFloat() / slices
                val x00 = cos(lon0).toFloat() * c0; val z00 = sin(lon0).toFloat() * c0
                val x10 = cos(lon1).toFloat() * c0; val z10 = sin(lon1).toFloat() * c0
                val x01 = cos(lon0).toFloat() * c1; val z01 = sin(lon0).toFloat() * c1
                val x11 = cos(lon1).toFloat() * c1; val z11 = sin(lon1).toFloat() * c1

                b.v(x00 * radius, y0 * radius, z00 * radius, x00, y0, z00, u0, v0, 1f, 1f, 1f)
                b.v(x01 * radius, y1 * radius, z01 * radius, x01, y1, z01, u0, v1, 1f, 1f, 1f)
                b.v(x11 * radius, y1 * radius, z11 * radius, x11, y1, z11, u1, v1, 1f, 1f, 1f)

                b.v(x00 * radius, y0 * radius, z00 * radius, x00, y0, z00, u0, v0, 1f, 1f, 1f)
                b.v(x11 * radius, y1 * radius, z11 * radius, x11, y1, z11, u1, v1, 1f, 1f, 1f)
                b.v(x10 * radius, y0 * radius, z10 * radius, x10, y0, z10, u1, v0, 1f, 1f, 1f)
            }
        }
        return b.build()
    }

    /** Smooth vertical capsule centered at origin, total height ~1.0, radius 0.25 */
    fun createCapsule(radius: Float = 0.26f, cylHalfH: Float = 0.24f, slices: Int = 18): Mesh {
        val b = Builder()
        val hemiStacks = 6
        // Top & bottom hemispheres + cylinder
        for (j in 0 until slices) {
            val a0 = (2.0 * PI * j / slices).toFloat()
            val a1 = (2.0 * PI * (j + 1) / slices).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val u0 = j.toFloat() / slices; val u1 = (j + 1).toFloat() / slices

            // Middle cylinder
            b.v(c0 * radius, -cylHalfH, s0 * radius, c0, 0f, s0, u0, 0.7f, 1f, 1f, 1f)
            b.v(c1 * radius, -cylHalfH, s1 * radius, c1, 0f, s1, u1, 0.7f, 1f, 1f, 1f)
            b.v(c1 * radius, cylHalfH, s1 * radius, c1, 0f, s1, u1, 0.3f, 1f, 1f, 1f)

            b.v(c0 * radius, -cylHalfH, s0 * radius, c0, 0f, s0, u0, 0.7f, 1f, 1f, 1f)
            b.v(c1 * radius, cylHalfH, s1 * radius, c1, 0f, s1, u1, 0.3f, 1f, 1f, 1f)
            b.v(c0 * radius, cylHalfH, s0 * radius, c0, 0f, s0, u0, 0.3f, 1f, 1f, 1f)

            // Top cap
            for (k in 0 until hemiStacks) {
                val p0 = (PI * 0.5 * k / hemiStacks).toFloat()
                val p1 = (PI * 0.5 * (k + 1) / hemiStacks).toFloat()
                val r0 = cos(p0) * radius; val y0 = cylHalfH + sin(p0) * radius
                val r1 = cos(p1) * radius; val y1 = cylHalfH + sin(p1) * radius
                val ny0 = sin(p0); val rc0 = cos(p0)
                val ny1 = sin(p1); val rc1 = cos(p1)

                b.v(c0 * r0, y0, s0 * r0, c0 * rc0, ny0, s0 * rc0, u0, 0.3f, 1f, 1f, 1f)
                b.v(c1 * r0, y0, s1 * r0, c1 * rc0, ny0, s1 * rc0, u1, 0.3f, 1f, 1f, 1f)
                b.v(c1 * r1, y1, s1 * r1, c1 * rc1, ny1, s1 * rc1, u1, 0.1f, 1f, 1f, 1f)

                b.v(c0 * r0, y0, s0 * r0, c0 * rc0, ny0, s0 * rc0, u0, 0.3f, 1f, 1f, 1f)
                b.v(c1 * r1, y1, s1 * r1, c1 * rc1, ny1, s1 * rc1, u1, 0.1f, 1f, 1f, 1f)
                b.v(c0 * r1, y1, s0 * r1, c0 * rc1, ny1, s0 * rc1, u0, 0.1f, 1f, 1f, 1f)
            }

            // Bottom cap
            for (k in 0 until hemiStacks) {
                val p0 = (PI * 0.5 * k / hemiStacks).toFloat()
                val p1 = (PI * 0.5 * (k + 1) / hemiStacks).toFloat()
                val r0 = cos(p0) * radius; val y0 = -cylHalfH - sin(p0) * radius
                val r1 = cos(p1) * radius; val y1 = -cylHalfH - sin(p1) * radius
                val ny0 = -sin(p0); val rc0 = cos(p0)
                val ny1 = -sin(p1); val rc1 = cos(p1)

                b.v(c1 * r0, y0, s1 * r0, c1 * rc0, ny0, s1 * rc0, u1, 0.7f, 1f, 1f, 1f)
                b.v(c0 * r0, y0, s0 * r0, c0 * rc0, ny0, s0 * rc0, u0, 0.7f, 1f, 1f, 1f)
                b.v(c0 * r1, y1, s0 * r1, c0 * rc1, ny1, s0 * rc1, u0, 0.9f, 1f, 1f, 1f)

                b.v(c1 * r0, y0, s1 * r0, c1 * rc0, ny0, s1 * rc0, u1, 0.7f, 1f, 1f, 1f)
                b.v(c0 * r1, y1, s0 * r1, c0 * rc1, ny1, s0 * rc1, u0, 0.9f, 1f, 1f, 1f)
                b.v(c1 * r1, y1, s1 * r1, c1 * rc1, ny1, s1 * rc1, u1, 0.9f, 1f, 1f, 1f)
            }
        }
        return b.build()
    }

    fun createCylinder(radius: Float = 0.5f, height: Float = 1f, slices: Int = 20): Mesh {
        val b = Builder()
        val halfH = height * 0.5f
        for (j in 0 until slices) {
            val a0 = (2.0 * PI * j / slices).toFloat()
            val a1 = (2.0 * PI * (j + 1) / slices).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x0 = c0 * radius; val z0 = s0 * radius
            val x1 = c1 * radius; val z1 = s1 * radius
            val u0 = j.toFloat() / slices; val u1 = (j + 1).toFloat() / slices

            // Smooth side normals
            b.v(x0, -halfH, z0, c0, 0f, s0, u0, 1f, 1f, 1f, 1f)
            b.v(x1, -halfH, z1, c1, 0f, s1, u1, 1f, 1f, 1f, 1f)
            b.v(x1, halfH, z1, c1, 0f, s1, u1, 0f, 1f, 1f, 1f)

            b.v(x0, -halfH, z0, c0, 0f, s0, u0, 1f, 1f, 1f, 1f)
            b.v(x1, halfH, z1, c1, 0f, s1, u1, 0f, 1f, 1f, 1f)
            b.v(x0, halfH, z0, c0, 0f, s0, u0, 0f, 1f, 1f, 1f)

            b.v(0f, halfH, 0f, 0f, 1f, 0f, 0.5f, 0.5f, 1f, 1f, 1f)
            b.v(x0, halfH, z0, 0f, 1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f, 1f, 1f, 1f)
            b.v(x1, halfH, z1, 0f, 1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f, 1f, 1f, 1f)

            b.v(0f, -halfH, 0f, 0f, -1f, 0f, 0.5f, 0.5f, 0.85f, 0.85f, 0.85f)
            b.v(x1, -halfH, z1, 0f, -1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f, 0.85f, 0.85f, 0.85f)
            b.v(x0, -halfH, z0, 0f, -1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f, 0.85f, 0.85f, 0.85f)
        }
        return b.build()
    }

    fun createCone(radius: Float = 0.5f, height: Float = 1f, slices: Int = 20): Mesh {
        val b = Builder()
        val halfH = height * 0.5f
        for (j in 0 until slices) {
            val a0 = (2.0 * PI * j / slices).toFloat()
            val a1 = (2.0 * PI * (j + 1) / slices).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x0 = c0 * radius; val z0 = s0 * radius
            val x1 = c1 * radius; val z1 = s1 * radius
            b.triFlat(x0, -halfH, z0, 0f, 1f, x1, -halfH, z1, 1f, 1f, 0f, halfH, 0f, 0.5f, 0f, 1f, 1f, 1f)
            b.triFlat(0f, -halfH, 0f, 0.5f, 0.5f, x1, -halfH, z1, 1f, 1f, x0, -halfH, z0, 0f, 1f, 0.85f, 0.85f, 0.85f)
        }
        return b.build()
    }

    fun createUnitBox(uvScale: Float = 1f): Mesh {
        val b = Builder()
        b.addBox(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, uvScale, 1f, 1f, 1f)
        return b.build()
    }

    fun createBeveledStarMesh(): Mesh {
        val b = Builder()
        val points = 5
        val outerR = 0.68f
        val innerR = 0.31f
        val depth = 0.25f
        for (i in 0 until points * 2) {
            val a0 = (PI / 2.0 + i * PI / points).toFloat()
            val a1 = (PI / 2.0 + (i + 1) * PI / points).toFloat()
            val r0 = if (i % 2 == 0) outerR else innerR
            val r1 = if ((i + 1) % 2 == 0) outerR else innerR
            val x0 = cos(a0) * r0; val y0 = sin(a0) * r0
            val x1 = cos(a1) * r1; val y1 = sin(a1) * r1
            b.triFlat(0f, 0f, depth, 0.5f, 0.5f, x0, y0, 0.04f, 0f, 0f, x1, y1, 0.04f, 1f, 0f, 1.0f, 0.88f, 0.22f)
            b.triFlat(0f, 0f, -depth, 0.5f, 0.5f, x1, y1, -0.04f, 1f, 0f, x0, y0, -0.04f, 0f, 0f, 0.96f, 0.78f, 0.16f)
            // Beveled side rim
            b.quadFlat(
                x0, y0, 0.04f, 0f, 0f,
                x0, y0, -0.04f, 0f, 1f,
                x1, y1, -0.04f, 1f, 1f,
                x1, y1, 0.04f, 1f, 0f,
                1.0f, 0.82f, 0.14f
            )
        }
        return b.build()
    }

    fun createWaterGrid(gridN: Int): Mesh {
        val b = Builder()
        val step = 1.0f / gridN
        for (ix in 0 until gridN) {
            for (iz in 0 until gridN) {
                val x0 = -0.5f + ix * step
                val x1 = x0 + step
                val z0 = -0.5f + iz * step
                val z1 = z0 + step
                val u0 = ix.toFloat() / gridN; val u1 = (ix + 1).toFloat() / gridN
                val v0 = iz.toFloat() / gridN; val v1 = (iz + 1).toFloat() / gridN
                b.quadFlat(
                    x0, 0f, z0, u0, v0,
                    x0, 0f, z1, u0, v1,
                    x1, 0f, z1, u1, v1,
                    x1, 0f, z0, u1, v0,
                    1f, 1f, 1f
                )
            }
        }
        return b.build()
    }

    fun createGrassTuft(): Mesh {
        val b = Builder()
        b.triFlat(-0.15f, 0f, 0f, 0f, 1f, 0.15f, 0f, 0f, 1f, 1f, 0.02f, 0.48f, 0.04f, 0.5f, 0f, 0.28f, 0.88f, 0.34f)
        b.triFlat(0f, 0f, -0.15f, 0f, 1f, 0f, 0f, 0.15f, 1f, 1f, -0.04f, 0.44f, 0.02f, 0.5f, 0f, 0.36f, 0.94f, 0.38f)
        b.triFlat(-0.11f, 0f, -0.11f, 0f, 1f, 0.11f, 0f, 0.11f, 1f, 1f, 0f, 0.38f, 0f, 0.5f, 0f, 0.22f, 0.80f, 0.28f)
        return b.build()
    }

    fun createDisc(slices: Int = 24): Mesh {
        val b = Builder()
        for (j in 0 until slices) {
            val a0 = (2.0 * PI * j / slices).toFloat()
            val a1 = (2.0 * PI * (j + 1) / slices).toFloat()
            b.v(0f, 0f, 0f, 0f, 1f, 0f, 0.5f, 0.5f, 1f, 1f, 1f)
            b.v(cos(a0), 0f, sin(a0), 0f, 1f, 0f, 0.5f + cos(a0) * 0.5f, 0.5f + sin(a0) * 0.5f, 1f, 1f, 1f)
            b.v(cos(a1), 0f, sin(a1), 0f, 1f, 0f, 0.5f + cos(a1) * 0.5f, 0.5f + sin(a1) * 0.5f, 1f, 1f, 1f)
        }
        return b.build()
    }

    fun createTorusRing(majorR: Float = 0.5f, minorR: Float = 0.09f, majorSegs: Int = 24, minorSegs: Int = 10): Mesh {
        val b = Builder()
        for (i in 0 until majorSegs) {
            val u0 = (2.0 * PI * i / majorSegs).toFloat()
            val u1 = (2.0 * PI * (i + 1) / majorSegs).toFloat()
            val cu0 = cos(u0); val su0 = sin(u0)
            val cu1 = cos(u1); val su1 = sin(u1)
            for (j in 0 until minorSegs) {
                val v0 = (2.0 * PI * j / minorSegs).toFloat()
                val v1 = (2.0 * PI * (j + 1) / minorSegs).toFloat()
                val cv0 = cos(v0); val sv0 = sin(v0)
                val cv1 = cos(v1); val sv1 = sin(v1)

                fun pt(cu: Float, su: Float, cv: Float, sv: Float): FloatArray {
                    val r = majorR + minorR * cv
                    return floatArrayOf(r * cu, minorR * sv, r * su, cv * cu, sv, cv * su)
                }
                val p00 = pt(cu0, su0, cv0, sv0)
                val p10 = pt(cu1, su1, cv0, sv0)
                val p11 = pt(cu1, su1, cv1, sv1)
                val p01 = pt(cu0, su0, cv1, sv1)

                b.v(p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], 0f, 0f, 1f, 1f, 1f)
                b.v(p10[0], p10[1], p10[2], p10[3], p10[4], p10[5], 1f, 0f, 1f, 1f, 1f)
                b.v(p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], 1f, 1f, 1f, 1f, 1f)

                b.v(p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], 0f, 0f, 1f, 1f, 1f)
                b.v(p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], 1f, 1f, 1f, 1f, 1f)
                b.v(p01[0], p01[1], p01[2], p01[3], p01[4], p01[5], 0f, 1f, 1f, 1f, 1f)
            }
        }
        return b.build()
    }

    /** Multi-segment curved rainbow slide deck (-0.5..0.5 in X/Y/Z) with smooth UV bands */
    fun createRainbowSlideMesh(segments: Int = 12): Mesh {
        val b = Builder()
        for (i in 0 until segments) {
            val t0 = i.toFloat() / segments
            val t1 = (i + 1).toFloat() / segments
            val z0 = -0.5f + t0
            val z1 = -0.5f + t1
            val y0 = 0.5f - t0
            val y1 = 0.5f - t1
            // Top glossy surface
            b.quadFlat(
                -0.46f, y0, z0, 0f, t0,
                -0.46f, y1, z1, 0f, t1,
                0.46f, y1, z1, 1f, t1,
                0.46f, y0, z0, 1f, t0,
                1f, 1f, 1f
            )
            // White underside
            b.quadFlat(
                -0.46f, y0 - 0.10f, z0, 0f, t0,
                0.46f, y0 - 0.10f, z0, 1f, t0,
                0.46f, y1 - 0.10f, z1, 1f, t1,
                -0.46f, y1 - 0.10f, z1, 0f, t1,
                0.96f, 0.96f, 1.0f
            )
        }
        // Left & right white safety guardrails
        b.addBox(-0.52f, -0.05f, -0.5f, -0.45f, 0.16f, 0.5f, 1f, 0.98f, 0.98f, 1.0f)
        b.addBox(0.45f, -0.05f, -0.5f, 0.52f, 0.16f, 0.5f, 1f, 0.98f, 0.98f, 1.0f)
        return b.build()
    }

    fun createSkyDome(stacks: Int = 14, slices: Int = 24): Mesh {
        val b = Builder()
        val r = 110f
        for (i in 0 until stacks) {
            val lat0 = PI * (-0.5 + i.toDouble() / stacks)
            val lat1 = PI * (-0.5 + (i + 1).toDouble() / stacks)
            val y0 = sin(lat0).toFloat(); val c0 = cos(lat0).toFloat()
            val y1 = sin(lat1).toFloat(); val c1 = cos(lat1).toFloat()
            for (j in 0 until slices) {
                val lon0 = 2.0 * PI * j / slices
                val lon1 = 2.0 * PI * (j + 1) / slices
                val x00 = cos(lon0).toFloat() * c0; val z00 = sin(lon0).toFloat() * c0
                val x10 = cos(lon1).toFloat() * c0; val z10 = sin(lon1).toFloat() * c0
                val x01 = cos(lon0).toFloat() * c1; val z01 = sin(lon0).toFloat() * c1
                val x11 = cos(lon1).toFloat() * c1; val z11 = sin(lon1).toFloat() * c1
                // Inside winding
                b.v(x00 * r, y0 * r, z00 * r, -x00, -y0, -z00, 0f, 0f, 1f, 1f, 1f)
                b.v(x11 * r, y1 * r, z11 * r, -x11, -y1, -z11, 1f, 1f, 1f, 1f, 1f)
                b.v(x01 * r, y1 * r, z01 * r, -x01, -y1, -z01, 0f, 1f, 1f, 1f, 1f)

                b.v(x00 * r, y0 * r, z00 * r, -x00, -y0, -z00, 0f, 0f, 1f, 1f, 1f)
                b.v(x10 * r, y0 * r, z10 * r, -x10, -y0, -z10, 1f, 0f, 1f, 1f, 1f)
                b.v(x11 * r, y1 * r, z11 * r, -x11, -y1, -z11, 1f, 1f, 1f, 1f, 1f)
            }
        }
        return b.build()
    }

    /** Vertical circular medallion facing +Z with upright UVs for on-device face portrait */
    fun createVerticalFaceDisc(segments: Int = 24): Mesh {
        val b = Builder()
        val r = 0.5f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val x0 = cos(a0) * r; val y0 = sin(a0) * r
            val x1 = cos(a1) * r; val y1 = sin(a1) * r
            b.v(0f, 0f, 0f, 0f, 0f, 1f, 0.5f, 0.5f, 1f, 1f, 1f)
            b.v(x0, y0, 0f, 0f, 0f, 1f, 0.5f + x0, 0.5f - y0, 1f, 1f, 1f)
            b.v(x1, y1, 0f, 0f, 0f, 1f, 0.5f + x1, 0.5f - y1, 1f, 1f, 1f)
        }
        return b.build()
    }

    /** Curved 3D smile crescent in XY plane facing +Z for adorable kid expressions */
    fun createSmileArcMesh(majorR: Float = 0.45f, minorR: Float = 0.11f, arcSegs: Int = 10, tubeSegs: Int = 8): Mesh {
        val b = Builder()
        val startA = (-PI * 0.85).toFloat()
        val endA = (-PI * 0.15).toFloat()
        for (i in 0 until arcSegs) {
            val u0 = startA + (endA - startA) * i / arcSegs
            val u1 = startA + (endA - startA) * (i + 1) / arcSegs
            val cu0 = cos(u0); val su0 = sin(u0)
            val cu1 = cos(u1); val su1 = sin(u1)
            for (j in 0 until tubeSegs) {
                val v0 = (2.0 * PI * j / tubeSegs).toFloat()
                val v1 = (2.0 * PI * (j + 1) / tubeSegs).toFloat()
                val cv0 = cos(v0); val sv0 = sin(v0)
                val cv1 = cos(v1); val sv1 = sin(v1)
                fun pt(cu: Float, su: Float, cv: Float, sv: Float): FloatArray {
                    val r = majorR + minorR * cv
                    return floatArrayOf(r * cu, r * su, minorR * sv, cv * cu, cv * su, sv)
                }
                val p00 = pt(cu0, su0, cv0, sv0)
                val p10 = pt(cu1, su1, cv0, sv0)
                val p11 = pt(cu1, su1, cv1, sv1)
                val p01 = pt(cu0, su0, cv1, sv1)
                b.v(p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], 0f, 0f, 1f, 1f, 1f)
                b.v(p10[0], p10[1], p10[2], p10[3], p10[4], p10[5], 1f, 0f, 1f, 1f, 1f)
                b.v(p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], 1f, 1f, 1f, 1f, 1f)
                b.v(p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], 0f, 0f, 1f, 1f, 1f)
                b.v(p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], 1f, 1f, 1f, 1f, 1f)
                b.v(p01[0], p01[1], p01[2], p01[3], p01[4], p01[5], 0f, 1f, 1f, 1f, 1f)
            }
        }
        return b.build()
    }

    /** Faceted crystal spire for glaciers, castles, and glowing gems */
    fun createCrystalMesh(sides: Int = 6): Mesh {
        val b = Builder()
        val rMid = 0.42f
        val rBase = 0.30f
        for (i in 0 until sides) {
            val a0 = (2.0 * PI * i / sides).toFloat()
            val a1 = (2.0 * PI * (i + 1) / sides).toFloat()
            val xb0 = cos(a0) * rBase; val zb0 = sin(a0) * rBase
            val xb1 = cos(a1) * rBase; val zb1 = sin(a1) * rBase
            val xm0 = cos(a0) * rMid; val zm0 = sin(a0) * rMid
            val xm1 = cos(a1) * rMid; val zm1 = sin(a1) * rMid
            b.quadFlat(
                xb0, 0f, zb0, 0f, 1f,
                xb1, 0f, zb1, 1f, 1f,
                xm1, 0.62f, zm1, 1f, 0.4f,
                xm0, 0.62f, zm0, 0f, 0.4f,
                0.90f, 0.96f, 1.0f
            )
            b.triFlat(
                xm0, 0.62f, zm0, 0f, 0.4f,
                xm1, 0.62f, zm1, 1f, 0.4f,
                0f, 1.15f, 0f, 0.5f, 0f,
                1.0f, 1.0f, 1.0f
            )
        }
        return b.build()
    }
}
