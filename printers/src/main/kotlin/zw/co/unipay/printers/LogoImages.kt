package zw.co.unipay.printers

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color

/** Turns an organisation's logo, as the app holds it, into something a thermal head can print. */
object LogoImages {

    /**
     * Decodes [bytes] (PNG, JPEG or anything else [BitmapFactory] reads), scales it to fit
     * [maxWidthDots] × [maxHeightDots] without changing its shape, and dithers it to black and
     * white. Transparent parts print as paper. Null when the bytes are not an image: a receipt
     * without its logo is still a receipt.
     */
    fun fromImageBytes(bytes: ByteArray, maxWidthDots: Int, maxHeightDots: Int = maxWidthDots): MonoImage? {
        val decoded = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull() ?: return null
        val scale = minOf(maxWidthDots.toFloat() / decoded.width, maxHeightDots.toFloat() / decoded.height, 1f)
        val w = (decoded.width * scale).toInt().coerceAtLeast(1)
        val h = (decoded.height * scale).toInt().coerceAtLeast(1)
        val bitmap = if (w == decoded.width && h == decoded.height) decoded else Bitmap.createScaledBitmap(decoded, w, h, true)
        val pixels = IntArray(w * h).also { bitmap.getPixels(it, 0, w, 0, 0, w, h) }
        val luminance = IntArray(w * h) { i -> luminanceOnPaper(pixels[i]) }
        return MonoImage.dithered(w, h, luminance)
    }

    /** The pixel's brightness laid over white paper, 0..255 (Rec. 601 weights). */
    private fun luminanceOnPaper(argb: Int): Int {
        val a = Color.alpha(argb) / 255f
        val lum = 0.299f * Color.red(argb) + 0.587f * Color.green(argb) + 0.114f * Color.blue(argb)
        return (lum * a + 255f * (1 - a)).toInt()
    }
}
