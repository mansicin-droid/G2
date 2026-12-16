package com.example.game3d

import android.opengl.Matrix
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f
) {
    fun set(nx: Float, ny: Float, nz: Float) {
        x = nx; y = ny; z = nz
    }

    fun copyFrom(other: Vec3) {
        x = other.x; y = other.y; z = other.z
    }

    fun distanceSquaredTo(ox: Float, oy: Float, oz: Float): Float {
        val dx = x - ox
        val dy = y - oy
        val dz = z - oz
        return dx * dx + dy * dy + dz * dz
    }
}

object Math3D {
    const val DEG_TO_RAD = (PI / 180.0).toFloat()
    const val RAD_TO_DEG = (180.0 / PI).toFloat()

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun clamp(v: Float, minV: Float, maxV: Float): Float =
        if (v < minV) minV else if (v > maxV) maxV else v

    fun smoothstep(t: Float): Float {
        val c = clamp(t, 0f, 1f)
        return c * c * (3f - 2f * c)
    }

    fun lerpAngleDeg(from: Float, to: Float, t: Float): Float {
        var diff = (to - from) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return from + diff * t
    }

    fun length2D(x: Float, z: Float): Float = sqrt(x * x + z * z)

    fun yawFromDirectionDeg(dx: Float, dz: Float): Float =
        atan2(dx, dz) * RAD_TO_DEG

    fun setTransform(
        modelMatrix: FloatArray,
        tx: Float,
        ty: Float,
        tz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        sx: Float = 1f,
        sy: Float = 1f,
        sz: Float = 1f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        if (rotYDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        if (rotXDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotXDeg, 1f, 0f, 0f)
        if (rotZDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotZDeg, 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
    }

    fun sinF(rad: Float): Float = sin(rad.toDouble()).toFloat()
    fun cosF(rad: Float): Float = cos(rad.toDouble()).toFloat()
}
