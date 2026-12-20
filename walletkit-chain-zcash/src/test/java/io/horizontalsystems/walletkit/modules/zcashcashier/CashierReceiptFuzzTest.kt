package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId
import kotlin.random.Random

/**
 * docs/CASHIER.md#buyer-receipt: the receipt the buyer is shared or scans is plain lines. The one
 * free text on it is the product name the cashier typed; whatever is typed, nothing on the
 * receipt can hide text or reorder it across lines.
 */
class CashierReceiptFuzzTest {
    private val rate = BigDecimal("250000")
    private val shop = CashierLedger().withShop("dukeni-almaty")
    private val txId = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90"
    private val words = CashierReceipt.Words(
        title = "Receipt",
        order = { "Order #$it" },
        paid = { "Paid: $it" },
        transaction = { "Transaction: $it" },
        mined = { "Mined: $it" },
    )

    // what hides or moves text: bidi embeddings, overrides and isolates, zero-width space, the byte
    // order mark, controls, line breaks and separators, and each half of a surrogate pair alone
    private val hostile = listOf(
        "\u202A", "\u202B", "\u202C", "\u202D", "\u202E", "\u2066", "\u2067", "\u2068", "\u2069",
        "\u200B", "\uFEFF", "\u0000", "\u0007", "\n", "\r", "\t", "\u0085", "\u2028", "\uD800", "\uDC00",
    )

    // what real names hold: Kazakh, Russian, Latin and Arabic letters, digits, the marks and
    // joiners right-to-left text and emoji need, combining marks (an accent, a strike-through, an
    // enclosing circle) and a two-unit emoji
    private val plain = listOf(
        "қ", "ұ", "Ш", "ب", "a", "1", " ", "·", "\u200E", "\u200F", "\u061C", "\u200C", "\u200D",
        "\u0301", "\u0336", "\u20DD", "\uD83C\uDF75",
    )

    private fun receipt(item: String): String? {
        val (_, order) = shop.issue(BigDecimal("1500"), rate, "7KQ2M9XD", NOW, HEIGHT, item) ?: return null
        val payment = OrderPayment(txId, order.shop, order.code, order.amountZec, true, NOW + 60, HEIGHT + 2)
        val state = CashierMatch.state(order, listOf(payment), NOW + 60, tipHeight = HEIGHT + 2)
        return CashierReceipt.text(state, words, { "${it.toPlainString()} ₸" }, { "${it.toPlainString()} ZEC" }, ZoneId.of("UTC"))
    }

    // a character that hides or moves text, by its kind; a line break is how the receipt is laid out
    private fun kind(cp: Int): String? {
        val type = Character.getType(cp)
        return when {
            cp == '\n'.code -> null
            type == Character.FORMAT.toInt() && cp !in ALLOWED_FORMATS -> "format character"
            else -> BAD_TYPES[type]
        }
    }

    private fun problem(text: String): String? {
        var marks = 0
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            marks = if (Character.getType(cp) in MARK_TYPES) marks + 1 else 0
            val bad = kind(cp) ?: "more than ${CashierProducts.MAX_MARKS} marks on one letter".takeIf { marks > CashierProducts.MAX_MARKS }
            if (bad != null) return "$bad U+%04X".format(cp)
            i += Character.charCount(cp)
        }
        return null
    }

    @Test
    fun whateverTheNameNothingOnTheReceiptHidesOrMovesText() {
        val random = Random(SEED)
        var accepted = 0
        repeat(RUNS) {
            val raw = (1..random.nextInt(1, 30)).joinToString("") {
                if (random.nextInt(HOSTILE_ONE_IN) == 0) hostile.random(random) else plain.random(random)
            }
            val name = CashierProducts.name(raw) ?: return@repeat
            accepted++
            val text = receipt(name)
            assertTrue(raw, text != null)
            val lines = text!!.lines()
            // six lines, the name only on the order's line: nothing broke a line or moved one
            assertEquals(raw, 6, lines.size)
            assertEquals(raw, "Order #1 · $name", lines[1])
            assertNull(raw, problem(text))
        }
        // many names still pass: the check is not met by refusing every name
        assertTrue("$accepted names accepted", accepted > RUNS / 10)
    }

    @Test
    fun aLoneSurrogateOrAPileOfMarksIsNoProductName() {
        assertNull(CashierProducts.name("tea\uD800"))
        assertNull(CashierProducts.name("\uDC00tea"))
        assertNull(CashierProducts.name("t" + "\u0301".repeat(CashierProducts.MAX_MARKS + 1) + "ea"))
        assertNull(CashierProducts.name("tea" + "\u20DD".repeat(CashierProducts.MAX_MARKS + 1)))
        // what real names need stays: a pair for an emoji, a keycap, an accent, Kazakh letters
        assertEquals("Шай \uD83C\uDF75", CashierProducts.name("Шай \uD83C\uDF75"))
        assertEquals("1\uFE0F\u20E3 шұбат", CashierProducts.name("1\uFE0F\u20E3 шұбат"))
        assertEquals("cafe\u0301", CashierProducts.name("cafe\u0301"))
        assertNull(problem("Order #1 · cafe\u0301"))
    }

    @Test
    fun asManyMarksAsAllowedAreKeptOnEveryLetter() {
        // the count starts again at each letter: Vietnamese stacks two on many letters of a word
        val three = "t" + "\u0301".repeat(CashierProducts.MAX_MARKS) + "ea"
        assertEquals(three, CashierProducts.name(three))
        assertEquals("Phe\u0323\u0302 ca\u0300 phe\u0302", CashierProducts.name("Phe\u0323\u0302 ca\u0300 phe\u0302"))
    }

    private companion object {
        const val NOW = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        const val SEED = 91
        const val RUNS = 3000
        const val HOSTILE_ONE_IN = 20
        val ALLOWED_FORMATS = setOf(0x200C, 0x200D, 0x200E, 0x200F, 0x061C)
        val MARK_TYPES = setOf(Character.NON_SPACING_MARK.toInt(), Character.ENCLOSING_MARK.toInt())
        val BAD_TYPES = mapOf(
            Character.CONTROL.toInt() to "control",
            Character.SURROGATE.toInt() to "lone surrogate",
            Character.LINE_SEPARATOR.toInt() to "separator",
            Character.PARAGRAPH_SEPARATOR.toInt() to "separator",
        )
    }
}
