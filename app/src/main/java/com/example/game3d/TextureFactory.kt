package com.example.game3d

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class TextureBundle {
    val grassTex: Int = createGrassTexture()
    val rockTex: Int = createRockTexture()
    val woodTex: Int = createWoodTexture()
    val waterTex: Int = createWaterTexture()
    val rainbowTex: Int = createRainbowTexture()
    val raceTrackTex: Int = createRaceTrackTexture()
    val leafTex: Int = createLeafTexture()
    val mushroomTex: Int = createMushroomCapTexture()
    val metalTex: Int = createMetalTexture()
    val whiteTex: Int = createWhiteTexture()

    private fun uploadBitmap(bitmap: Bitmap, repeat: Boolean = true): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        bitmap.recycle()
        return texId
    }

    private fun createWhiteTexture(): Int {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        return uploadBitmap(bmp, repeat = true)
    }

    private fun createGrassTexture(): Int {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(66, 198, 86))

        val rng = Random(42)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Soft organic moss patches
        for (i in 0 until 90) {
            val cx = rng.nextFloat() * size
            val cy = rng.nextFloat() * size
            val r = 28f + rng.nextFloat() * 52f
            val col = if (i % 2 == 0) Color.argb(48, 42, 168, 64) else Color.argb(46, 128, 228, 96)
            paint.shader = RadialGradient(cx, cy, r, col, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, r, paint)
        }
        paint.shader = null

        // Hand-painted grass tuft strokes
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 650) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            val h = 10f + rng.nextFloat() * 14f
            paint.strokeWidth = 2.6f + rng.nextFloat() * 2.2f
            paint.color = when (i % 3) {
                0 -> Color.argb(145, 98, 232, 92)
                1 -> Color.argb(120, 44, 152, 62)
                else -> Color.argb(130, 154, 240, 108)
            }
            canvas.drawLine(x, y, x + (rng.nextFloat() - 0.5f) * 7f, y - h, paint)
        }

        // Tiny bright meadow clover/daisy dots
        for (i in 0 until 45) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            paint.color = if (i % 3 == 0) Color.argb(210, 255, 244, 140) else Color.argb(190, 255, 255, 255)
            canvas.drawCircle(x, y, 3.2f, paint)
        }
        return uploadBitmap(bmp)
    }

    private fun createRockTexture(): Int {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, size.toFloat(),
                intArrayOf(Color.rgb(154, 114, 82), Color.rgb(126, 92, 68), Color.rgb(98, 72, 56)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        val rng = Random(108)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Stylized faceted stone patches
        for (i in 0 until 120) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            val w = 36f + rng.nextFloat() * 76f
            val h = 16f + rng.nextFloat() * 28f
            paint.color = when (i % 3) {
                0 -> Color.argb(52, 198, 154, 112)
                1 -> Color.argb(56, 74, 52, 40)
                else -> Color.argb(42, 168, 128, 92)
            }
            canvas.drawRoundRect(x, y, x + w, y + h, 10f, 10f, paint)
        }
        // Horizontal sedimentary strata lines
        paint.strokeWidth = 3f
        for (yStep in 36 until size step 48) {
            paint.color = Color.argb(45, 58, 40, 30)
            canvas.drawLine(0f, yStep.toFloat(), size.toFloat(), yStep + 8f, paint)
        }
        return uploadBitmap(bmp)
    }

    private fun createWoodTexture(): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(214, 146, 74))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val plankCount = 4
        val plankH = size / plankCount.toFloat()
        val rng = Random(77)

        for (p in 0 until plankCount) {
            val top = p * plankH
            paint.color = if (p % 2 == 0) Color.argb(35, 255, 210, 140) else Color.argb(35, 130, 74, 30)
            canvas.drawRect(0f, top, size.toFloat(), top + plankH, paint)

            // Wood grain lines
            paint.strokeWidth = 2.2f
            for (g in 0 until 8) {
                val gy = top + 6f + g * (plankH - 12f) / 8f
                paint.color = Color.argb(50, 122, 68, 28)
                canvas.drawLine(0f, gy, size.toFloat(), gy + (rng.nextFloat() - 0.5f) * 6f, paint)
            }

            // Plank seam
            paint.color = Color.rgb(112, 62, 24)
            paint.strokeWidth = 4f
            canvas.drawLine(0f, top, size.toFloat(), top, paint)

            // Golden nails
            paint.color = Color.rgb(245, 208, 92)
            canvas.drawCircle(18f, top + plankH * 0.5f, 4.5f, paint)
            canvas.drawCircle(size - 18f, top + plankH * 0.5f, 4.5f, paint)
        }
        return uploadBitmap(bmp)
    }

    private fun createWaterTexture(): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(42, 186, 246))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(303)
        // Bright stylized caustics rings
        for (i in 0 until 42) {
            val cx = rng.nextFloat() * size
            val cy = rng.nextFloat() * size
            val r = 18f + rng.nextFloat() * 30f
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3.5f
            paint.color = Color.argb(95, 185, 246, 255)
            canvas.drawCircle(cx, cy, r, paint)
        }
        paint.style = Paint.Style.FILL
        for (i in 0 until 30) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            paint.color = Color.argb(120, 235, 252, 255)
            canvas.drawCircle(x, y, 3f + rng.nextFloat() * 3f, paint)
        }
        return uploadBitmap(bmp)
    }

    private fun createRainbowTexture(): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), 0f,
                intArrayOf(
                    Color.rgb(255, 86, 86),
                    Color.rgb(255, 194, 48),
                    Color.rgb(66, 224, 118),
                    Color.rgb(54, 184, 255),
                    Color.rgb(172, 108, 255)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

        // Glossy longitudinal highlight stripes
        val shine = Paint().apply {
            color = Color.argb(55, 255, 255, 255)
        }
        for (i in 0 until 5) {
            val x = i * (size / 5f) + 8f
            canvas.drawRect(x, 0f, x + 10f, size.toFloat(), shine)
        }
        return uploadBitmap(bmp, repeat = false)
    }

    private fun createRaceTrackTexture(): Int {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val deckPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), 0f,
                intArrayOf(
                    Color.rgb(44, 134, 232),
                    Color.rgb(66, 174, 252),
                    Color.rgb(44, 134, 232)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), deckPaint)

        // Subtle longitudinal grid lines for speed sense
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 220, 246, 255)
            strokeWidth = 3f
        }
        for (xStep in 64 until size step 64) {
            canvas.drawLine(xStep.toFloat(), 0f, xStep.toFloat(), size.toFloat(), gridPaint)
        }
        for (yStep in 0 until size step 64) {
            canvas.drawLine(0f, yStep.toFloat(), size.toFloat(), yStep.toFloat(), gridPaint)
        }

        // Crisp side curb stripes (gold/white alternating)
        val curbW = 28f
        val segH = size / 8f
        val curbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 8) {
            curbPaint.color = if (i % 2 == 0) Color.rgb(255, 214, 58) else Color.WHITE
            canvas.drawRect(0f, i * segH, curbW, (i + 1) * segH, curbPaint)
            canvas.drawRect(size - curbW, i * segH, size.toFloat(), (i + 1) * segH, curbPaint)
        }

        // Center dashed lane guide
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 255, 255, 255)
        }
        for (i in 0 until 4) {
            val top = i * (size / 4f) + 18f
            canvas.drawRoundRect(
                size * 0.5f - 9f,
                top,
                size * 0.5f + 9f,
                top + 76f,
                9f,
                9f,
                dashPaint
            )
        }
        return uploadBitmap(bmp)
    }

    private fun createLeafTexture(): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(220, 245, 220))

        val rng = Random(512)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 95) {
            val cx = rng.nextFloat() * size
            val cy = rng.nextFloat() * size
            val r = 16f + rng.nextFloat() * 26f
            paint.color = when (i % 3) {
                0 -> Color.argb(120, 255, 255, 255)
                1 -> Color.argb(105, 165, 232, 168)
                else -> Color.argb(90, 128, 206, 134)
            }
            canvas.drawCircle(cx, cy, r, paint)
        }
        return uploadBitmap(bmp)
    }

    private fun createMushroomCapTexture(): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, size.toFloat(),
                intArrayOf(Color.rgb(255, 92, 82), Color.rgb(232, 48, 46)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bg)

        val spotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 246, 224)
        }
        val spots = listOf(
            Triple(44f, 52f, 22f),
            Triple(128f, 38f, 18f),
            Triple(206f, 64f, 24f),
            Triple(86f, 132f, 26f),
            Triple(178f, 140f, 20f),
            Triple(42f, 206f, 19f),
            Triple(138f, 214f, 24f),
            Triple(222f, 208f, 17f)
        )
        for ((sx, sy, sr) in spots) {
            canvas.drawCircle(sx, sy, sr, spotPaint)
        }
        return uploadBitmap(bmp)
    }

    private fun createMetalTexture(): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                intArrayOf(Color.rgb(232, 240, 250), Color.rgb(252, 254, 255), Color.rgb(212, 224, 240)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bg)

        val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(68, 120, 148, 182)
            strokeWidth = 3f
        }
        canvas.drawLine(0f, size * 0.5f, size.toFloat(), size * 0.5f, seamPaint)
        canvas.drawLine(size * 0.5f, 0f, size * 0.5f, size.toFloat(), seamPaint)

        val rivetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(110, 255, 255, 255)
        }
        for (rx in listOf(18f, size - 18f)) {
            for (ry in listOf(18f, size - 18f)) {
                canvas.drawCircle(rx, ry, 4f, rivetPaint)
            }
        }
        return uploadBitmap(bmp)
    }
}
