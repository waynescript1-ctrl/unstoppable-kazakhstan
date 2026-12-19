package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * What the voice says in Kazakh, Russian and English for each state an order can be in: the
 * invoice's tenge in that language's word for tenge when it is paid in full by mined payments
 * (on time, late, overpaid, in two parts, or together with another order), and nothing at all
 * when it is waiting, expired, underpaid, or paid by a payment not mined yet.
 */
class CashierVoiceStatesTest {
    private val order = ShopOrder(42, SHOP, "7KQ2M9XD", BigDecimal("1500"), RATE, BigDecimal("0.006"), ISSUED, ISSUED + 900, HEIGHT)
    private val other = ShopOrder(43, SHOP, "05VA0QHP", BigDecimal("2500"), RATE, BigDecimal("0.01"), ISSUED, ISSUED + 900, HEIGHT)

    private fun pay(id: String, zec: String, height: Long? = HEIGHT + 1) =
        OrderPayment(id, SHOP, order.code, BigDecimal(zec), height != null, if (height != null) ISSUED + 30 else 0, height)

    private fun state(vararg payments: OrderPayment, tip: Long = HEIGHT + 5) = CashierMatch.state(order, payments.toList(), ISSUED + 60, tip)

    private fun said(state: OrderState) = VoiceLanguage.entries.map { CashierVoice.forOrder(state, it) }

    @Test
    fun paidOnTimeLateOrOverpaidSaysTheInvoiceInEachLanguage() {
        val onTime = state(pay("a", "0.006"))
        val late = state(pay("a", "0.006", height = HEIGHT + 20), tip = HEIGHT + 25)
        val over = state(pay("a", "0.009"))
        assertTrue(late.late)
        assertEquals(OrderStatus.Overpaid, over.status)
        listOf(onTime, late, over).forEach { state ->
            assertTrue(state.settled)
            assertEquals(INVOICE, said(state))
        }
    }

    @Test
    fun waitingExpiredUnderpaidOrUnminedSaysNothingInAnyLanguage() {
        val waiting = state()
        val expired = state(tip = HEIGHT + 100)
        val under = state(pay("a", "0.004"))
        val underLate = state(pay("a", "0.004", height = HEIGHT + 20), tip = HEIGHT + 100)
        val unmined = state(pay("a", "0.006", height = null))
        val overUnmined = state(pay("a", "0.009", height = null))
        assertEquals(OrderStatus.Waiting, waiting.status)
        assertEquals(OrderStatus.Expired, expired.status)
        assertEquals(OrderStatus.Underpaid, under.status)
        assertEquals(OrderStatus.Underpaid, underLate.status)
        assertTrue(unmined.awaitingConfirmation)
        assertEquals(OrderStatus.Overpaid, overUnmined.status)
        listOf(waiting, expired, under, underLate, unmined, overUnmined).forEach { state ->
            assertEquals("${state.status}", listOf(null, null, null), said(state))
        }
    }

    @Test
    fun aRemainderPaidLateSaysTheWholeInvoiceNotTheLastPart() {
        val inParts = state(pay("a", "0.004"), pay("b", "0.002", height = HEIGHT + 30), tip = HEIGHT + 31)
        assertEquals(OrderStatus.Paid, inParts.status)
        assertTrue(inParts.paidInParts)
        assertTrue(inParts.late)
        assertEquals(INVOICE, said(inParts))
        // the remainder alone is 500 tenge: it is never what the voice says
        VoiceLanguage.entries.forEach { language ->
            assertTrue(said(inParts).none { it == language.sentence(500) })
        }
    }

    @Test
    fun anOrderPaidTogetherWithAnotherSaysOnlyItsOwnInvoice() {
        // one transaction pays both: 0.006 to order 42 and 0.01 to order 43, each output known
        val entries = listOf(
            MemoJournal.entry("ab", HEIGHT + 1, ISSUED + 30, BigDecimal("0.016"), listOf(order.memo, other.memo), memoValues = listOf(BigDecimal("0.006"), BigDecimal("0.01"))),
        )
        val book = CashierMatch.book(listOf(order, other), entries, SHOP, ISSUED + 60, since = ISSUED, tipHeight = HEIGHT + 5)
        val first = book.orders.single { it.order.number == 42 }
        val second = book.orders.single { it.order.number == 43 }
        assertEquals(INVOICE, said(first))
        assertEquals(VoiceLanguage.entries.map { it.sentence(2500) }, said(second))
        // the transaction's whole 4 000 tenge is said for neither
        VoiceLanguage.entries.forEach { language ->
            assertTrue((said(first) + said(second)).none { it == language.sentence(4000) })
        }
    }

    @Test
    fun eachLanguageSaysItsOwnWordForTengeAndNoOther() {
        val words = mapOf(VoiceLanguage.Kk to "теңге", VoiceLanguage.Ru to "тенге", VoiceLanguage.En to "tenge")
        VoiceLanguage.entries.forEach { language ->
            val text = CashierVoice.forOrder(state(pay("a", "0.006")), language)!!
            assertTrue(text, text.endsWith(" ${words.getValue(language)}."))
            listOf("ZEC", "zatoshi", "₸", "KZT").forEach { assertTrue("$language: $it", !text.contains(it, ignoreCase = true)) }
        }
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        val RATE = BigDecimal("250000")
        val INVOICE = listOf(
            "Төлем қабылданды. Бір мың бес жүз теңге.",
            "Оплата получена. Тысяча пятьсот тенге.",
            "Payment received. One thousand five hundred tenge.",
        )
    }
}
