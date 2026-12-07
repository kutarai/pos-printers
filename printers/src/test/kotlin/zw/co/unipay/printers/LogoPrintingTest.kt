package zw.co.unipay.printers

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The organisation's logo at the top of a Bluetooth receipt. The transport had no way to carry a
 * picture, so the logo was dropped from every receipt printed on it.
 */
class LogoPrintingTest {

    private fun indexOf(haystack: ByteArray, needle: ByteArray, from: Int = 0): Int {
        outer@ for (i in from..haystack.size - needle.size) {
            for (j in needle.indices) if (haystack[i + j] != needle[j]) continue@outer
            return i
        }
        return -1
    }

    @Test
    fun `black stays black, white stays paper`() {
        val image = MonoImage.dithered(2, 1, intArrayOf(0, 255))
        assertTrue(image.isBlack(0, 0))
        assertFalse(image.isBlack(1, 0))
    }

    @Test
    fun `mid grey dithers to about half the dots`() {
        val w = 64; val h = 64
        val image = MonoImage.dithered(w, h, IntArray(w * h) { 128 })
        val black = (0 until h).sumOf { y -> (0 until w).count { x -> image.isBlack(x, y) } }
        assertTrue("black=$black of ${w * h}", black in (w * h * 2 / 5)..(w * h * 3 / 5))
    }

    @Test
    fun `the logo is printed after the reset and before the first line, centred on the head`() {
        // A 16-dot solid bar on a 58 mm roll: 384 dots, 48 bytes; centred at dots 184..199.
        val logo = MonoImage.dithered(16, 2, IntArray(32) { 0 })
        val bytes = EscPos.document(ReceiptDocument(lines = listOf("RECEIPT"), logo = logo), PrinterSettings.NARROW_ROLL)

        val raster = indexOf(bytes, byteArrayOf(0x1D, 'v'.code.toByte(), '0'.code.toByte(), 0, 48, 0, 2, 0))
        assertEquals("GS v 0 straight after ESC @", 2, raster)
        val firstRow = bytes.copyOfRange(raster + 8, raster + 8 + 48)
        val expected = ByteArray(48).also { it[23] = 0xFF.toByte(); it[24] = 0xFF.toByte() }
        assertArrayEquals(expected, firstRow)
        assertTrue(indexOf(bytes, "RECEIPT".toByteArray()) > raster + 8 + 96)
    }

    @Test
    fun `no logo, no picture`() {
        val bytes = EscPos.document(ReceiptDocument(lines = listOf("RECEIPT")))
        assertEquals(-1, indexOf(bytes, byteArrayOf(0x1D, 'v'.code.toByte(), '0'.code.toByte())))
    }
}
