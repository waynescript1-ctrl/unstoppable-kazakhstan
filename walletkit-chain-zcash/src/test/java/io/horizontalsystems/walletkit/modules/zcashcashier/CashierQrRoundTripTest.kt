package io.horizontalsystems.walletkit.modules.zcashcashier

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ResultMetadataType
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.ByteMatrix
import com.google.zxing.qrcode.encoder.Encoder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.math.MathContext

/**
 * A QR code of an invoice or a remainder link holds the link byte for byte: each order and
 * remainder link of cashierLinkExamples.tsv is encoded at the error correction level the cashier
 * screen sets (InvoiceQr asks qrose for MediumHigh, which qrose 1.1.2 encodes as level Q), read
 * back by ZXing (the decoder of the wallet's own scanner), and checked again. The encoder here is
 * ZXing's, not qrose's: qrose's encoder is internal to it. No camera and no screen: the modules
 * are turned into pixels here.
 */
class CashierQrRoundTripTest {
    private val rows = requireNotNull(javaClass.classLoader?.getResourceAsStream(FILE)) { "$FILE not found" }
        .bufferedReader(Charsets.UTF_8)
        .readLines()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .map { it.split('\t') }

    private val own = rows.single { it[0] == "own" }[1]
    private val orders = rows.filter { it[0] == "order" }.map(::order)
    private val remainders = rows.filter { it[0] == "remainder" }.associate { it[1].toInt() to BigDecimal(it[2]) }

    // name, verdict, link: the links the cashier itself puts into a QR code
    private val shown = rows
        .filter { it[0] == "link" && (it[2].startsWith("Matches ") || it[2].startsWith("Remainder ")) }
        .map { Triple(it[1], it[2], it[LINK_COLUMN]) }

    private fun order(row: List<String>): ShopOrder {
        val kzt = BigDecimal(row[3])
        val zec = BigDecimal(row[4])
        return ShopOrder(row[1].toInt(), SHOP, row[2], kzt, kzt.divide(zec, MathContext.DECIMAL64), zec, 0, EXPIRES)
    }

    // level Q: what InvoiceQr's QrErrorCorrectionLevel.MediumHigh is in qrose 1.1.2
    // no character set hint: the links are ASCII, encoded in byte mode without an ECI header
    private fun encode(text: String): ByteMatrix = Encoder.encode(text, ErrorCorrectionLevel.Q).matrix

    // dark modules black on white, as InvoiceQr draws them, with a quiet zone of 4 modules
    private fun pixels(matrix: ByteMatrix): RGBLuminanceSource {
        val side = (matrix.width + 2 * QUIET) * SCALE
        val image = IntArray(side * side) { WHITE }
        for (x in 0 until matrix.width) {
            for (y in 0 until matrix.height) {
                if (matrix.get(x, y) == DARK) paint(image, side, x, y)
            }
        }
        return RGBLuminanceSource(side, side, image)
    }

    private fun paint(image: IntArray, side: Int, x: Int, y: Int) {
        for (dx in 0 until SCALE) {
            for (dy in 0 until SCALE) {
                image[((y + QUIET) * SCALE + dy) * side + (x + QUIET) * SCALE + dx] = BLACK
            }
        }
    }

    private fun decode(matrix: ByteMatrix) = QRCodeReader().decode(
        BinaryBitmap(HybridBinarizer(pixels(matrix))),
        mapOf(DecodeHintType.CHARACTER_SET to "UTF-8"),
    )

    @Test
    fun everyOrderAndRemainderLinkReadsBackFromItsQrByteForByte() {
        assertEquals(5, shown.size)
        shown.forEach { (name, _, link) ->
            val read = decode(encode(link))
            assertArrayEquals(name, link.toByteArray(Charsets.UTF_8), read.text.toByteArray(Charsets.UTF_8))
            assertEquals(name, "Q", read.resultMetadata[ResultMetadataType.ERROR_CORRECTION_LEVEL])
        }
    }

    @Test
    fun theLinkReadFromTheQrGetsTheSameVerdictAsTheLinkItself() {
        shown.forEach { (name, verdict, link) ->
            val read = decode(encode(link)).text
            val direct = CashierLinkCheck.check(link, own, orders, remainders)
            assertEquals(name, direct, CashierLinkCheck.check(read, own, orders, remainders))
            val number = verdict.substringAfter(' ').toInt()
            val expected = if (verdict.startsWith("Matches")) {
                CashierLinkCheck.Result.Matches(number)
            } else {
                CashierLinkCheck.Result.Remainder(number)
            }
            assertEquals(name, expected, direct)
        }
    }

    @Test
    fun theOrderQrHoldsTheLinkTheCashierBuilds() {
        orders.forEach { order ->
            val link = requireNotNull(CashierInvoice.uri(own, order)) { "no link for order ${order.number}" }
            assertEquals("order ${order.number}", link, decode(encode(link)).text)
        }
    }

    private companion object {
        const val FILE = "cashierLinkExamples.tsv"
        const val SHOP = "dukeni-almaty"
        const val EXPIRES = 900_000L
        const val LINK_COLUMN = 6
        const val QUIET = 4
        const val SCALE = 4
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLACK = 0xFF000000.toInt()
        const val DARK: Byte = 1
    }
}
