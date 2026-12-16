package com.example.face

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min

sealed class FaceProcessResult {
    data class Success(val croppedFace: Bitmap) : FaceProcessResult()
    data class Failure(val reasonTr: String) : FaceProcessResult()
}

/**
 * 100% on-device ML Kit face detection & circular portrait cropping.
 * Photos NEVER leave the device or get uploaded to cloud storage.
 */
object OnDeviceFaceProcessor {

    private const val FACE_FILE_NAME = "explorer_custom_face.png"

    fun faceFile(context: Context): File = File(context.filesDir, FACE_FILE_NAME)

    fun loadSavedFaceBitmap(context: Context): Bitmap? {
        val file = faceFile(context)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun deleteSavedFace(context: Context): Boolean {
        val file = faceFile(context)
        return if (file.exists()) file.delete() else true
    }

    suspend fun detectCropAndSaveFromUri(context: Context, uri: Uri): FaceProcessResult =
        withContext(Dispatchers.IO) {
            val rawBitmap = decodeScaledBitmap(context, uri, maxDim = 960)
                ?: return@withContext FaceProcessResult.Failure("Fotoğraf açılamadı. Başka bir fotoğraf seçin.")
            detectCropAndSaveFromBitmap(context, rawBitmap)
        }

    suspend fun detectCropAndSaveFromBitmap(context: Context, rawBitmap: Bitmap): FaceProcessResult =
        withContext(Dispatchers.Default) {
            val safeBitmap = downscaleIfNeeded(rawBitmap, 960)
            val options = FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setMinFaceSize(0.12f)
                .build()
            val detector = FaceDetection.getClient(options)
            try {
                val inputImage = InputImage.fromBitmap(safeBitmap, 0)
                val faces = suspendCancellableCoroutine { cont ->
                    detector.process(inputImage)
                        .addOnSuccessListener { result ->
                            if (cont.isActive) cont.resume(result)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                }
                if (faces.isEmpty()) {
                    return@withContext FaceProcessResult.Failure(
                        "Yüz bulunamadı. Işıklı bir ortamda önden çekilmiş bir fotoğraf deneyin."
                    )
                }
                val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }!!
                val cropped = cropCircularFace(safeBitmap, primaryFace.boundingBox, outputSize = 256)
                withContext(Dispatchers.IO) {
                    FileOutputStream(faceFile(context)).use { out ->
                        cropped.compress(Bitmap.CompressFormat.PNG, 95, out)
                    }
                }
                FaceProcessResult.Success(cropped)
            } finally {
                runCatching { detector.close() }
            }
        }

    private fun cropCircularFace(source: Bitmap, box: Rect, outputSize: Int): Bitmap {
        val cx = box.exactCenterX()
        val cy = box.exactCenterY()
        val side = max(box.width(), box.height()) * 1.18f
        val half = side / 2f

        val left = max(0, (cx - half).toInt())
        val top = max(0, (cy - half).toInt())
        val right = min(source.width, (cx + half).toInt())
        val bottom = min(source.height, (cy + half).toInt())
        val cropW = (right - left).coerceAtLeast(16)
        val cropH = (bottom - top).coerceAtLeast(16)

        val square = Bitmap.createBitmap(source, left, top, cropW, cropH)
        val scaled = Bitmap.createScaledBitmap(square, outputSize, outputSize, true)
        if (square !== scaled) square.recycle()

        val out = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = outputSize / 2f
        canvas.drawCircle(radius, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        scaled.recycle()
        return out
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null
            downscaleIfNeeded(decoded, maxDim)
        }.getOrNull()
    }

    private fun downscaleIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val longest = max(src.width, src.height)
        if (longest <= maxDim) return src
        val ratio = maxDim.toFloat() / longest
        val matrix = Matrix().apply { postScale(ratio, ratio) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }
}
