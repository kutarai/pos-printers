package zw.co.unipay.printers

/**
 * A picture as a thermal head prints it: one bit a dot, black or nothing, packed eight dots to a
 * byte with the leftmost dot in the high bit — the layout ESC/POS raster commands take.
 *
 * Kept free of Android so the conversion from a logo can be tested as numbers; [LogoImages] is
 * the Android side that decodes a PNG or JPEG into the luminance this takes.
 */
class MonoImage private constructor(
    val widthDots: Int,
    val heightDots: Int,
    /** [heightDots] rows, each ceil([widthDots] / 8) bytes. */
    val rows: List<ByteArray>,
) {
    fun isBlack(x: Int, y: Int): Boolean =
        (rows[y][x / 8].toInt() and (0x80 ushr (x % 8))) != 0

    companion object {
        /**
         * Dithers an image to black and white. [luminance] is row-major, 0 (black) to 255 (white),
         * [width] × [height] values.
         *
         * Floyd–Steinberg rather than a plain threshold: a crest or a coat of arms is mostly mid
         * tones, and a threshold turns them into solid blobs or blank paper. Error diffusion keeps
         * the shapes readable at the head's 8 dots a millimetre.
         */
        fun dithered(width: Int, height: Int, luminance: IntArray): MonoImage {
            require(width > 0 && height > 0) { "An image needs at least one dot" }
            require(luminance.size == width * height) { "Expected ${width * height} values, got ${luminance.size}" }
            val error = FloatArray(width * height) { luminance[it].coerceIn(0, 255).toFloat() }
            val rows = List(height) { ByteArray((width + 7) / 8) }
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val i = y * width + x
                    val old = error[i]
                    val black = old < 128f
                    if (black) rows[y][x / 8] = (rows[y][x / 8].toInt() or (0x80 ushr (x % 8))).toByte()
                    val e = old - if (black) 0f else 255f
                    if (x + 1 < width) error[i + 1] += e * 7 / 16
                    if (y + 1 < height) {
                        if (x > 0) error[i + width - 1] += e * 3 / 16
                        error[i + width] += e * 5 / 16
                        if (x + 1 < width) error[i + width + 1] += e * 1 / 16
                    }
                }
            }
            return MonoImage(width, height, rows)
        }
    }
}
