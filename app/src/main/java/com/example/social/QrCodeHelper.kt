package com.example.social

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix

object QrCodeHelper {

    private const val PREFIX = "GKF:"
    private val qrIdRegex = Regex("^QR_[a-zA-Z0-9]{8,24}$")

    fun encodePayload(codeId: String): String = "$PREFIX$codeId"

    fun parseScannedPayload(rawValue: String): String? {
        val trimmed = rawValue.trim()
        if (!trimmed.startsWith(PREFIX)) return null
        val codeId = trimmed.removePrefix(PREFIX)
        return if (qrIdRegex.matches(codeId)) codeId else null
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return try {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val bitMatrix: BitMatrix = MultiFormatWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints
            )
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix[x, y]) Color.parseColor("#14224A") else Color.WHITE
                }
            }
            Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
        } catch (_: Exception) {
            null
        }
    }
}
