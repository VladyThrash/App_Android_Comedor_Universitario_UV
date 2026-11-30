package com.example.comedor_universitario_uv.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrHelper {
    fun generarBitmap(contenido: String, tamanoPx: Int = 512): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = MultiFormatWriter().encode(contenido, BarcodeFormat.QR_CODE, tamanoPx, tamanoPx, hints)
        Bitmap.createBitmap(tamanoPx, tamanoPx, Bitmap.Config.RGB_565).apply {
            for (x in 0 until tamanoPx) {
                for (y in 0 until tamanoPx) {
                    setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
        }
    }.getOrNull()
}