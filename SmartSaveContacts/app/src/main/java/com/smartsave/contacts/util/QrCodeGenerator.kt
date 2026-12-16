package com.smartsave.contacts.util

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Encodes text (a vCard, in our case) as a scannable QR bitmap — fully offline,
 * no server/API involved. Most phone camera apps recognize vCard text inside a
 * QR code and offer "Add to Contacts" directly. See
 * fitur-diferensiasi-riset-lanjutan.md section D.6.
 */
object QrCodeGenerator {
    fun generate(
        content: String,
        sizePx: Int = 800,
    ): Bitmap {
        val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)

        // One bulk setPixels call instead of 640k setPixel calls: much faster and
        // lighter on the CPU (battery) when the user taps "Show QR".
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val row = y * sizePx
            for (x in 0 until sizePx) {
                pixels[row + x] = if (bitMatrix[x, y]) BLACK else WHITE
            }
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
        bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        return bitmap
    }

    private const val BLACK = 0xFF000000.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
}
