package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * A Zcash note can carry 0 ZEC and a memo. Anyone who saw an invoice's QR knows its memo and can
 * send such a note for the price of a fee. It pays nothing, so it must change nothing: the order
 * is not "Underpaid, 0 received" (which never expires and offers a remainder of the whole
 * invoice), a real payment is not held back until the note is mined, and the note does not make
 * the order late.
 */
class CashierZeroValueNoteTest {
    private val order = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), ISSUED, ISSUED + 900, HEIGHT)
    private val expiry = HEIGHT + CashierLedger.EXPIRY_BLOCKS

    private fun tx(id: String, amount: String, mined: Long? = HEIGHT + 1): MemoJournalEntry =
        MemoJournal.entry(id, mined, ISSUED + 30, BigDecimal(amount), listOf(order.memo))

    private fun state(vararg entries: MemoJournalEntry, tip: Long = HEIGHT + 2) =
        CashierMatch.book(listOf(order), entries.toList(), SHOP, ISSUED + 60, since = ISSUED, tipHeight = tip).orders.single()

    @Test
    fun aNoteOfZeroZecWithTheOrdersMemoPaysNothing() {
        val s = state(tx("dust", "0"))
        assertEquals(OrderStatus.Waiting, s.status)
        assertTrue(s.payments.isEmpty())
        assertNull(CashierRemainder.missing(s))
        // the order still expires by its blocks
        assertEquals(OrderStatus.Expired, state(tx("dust", "0"), tip = expiry).status)
    }

    @Test
    fun anUnminedZeroNoteNeitherHoldsBackNorSplitsTheRealPayment() {
        val s = state(tx("dust", "0", mined = null), tx("pay", "0.02"))
        assertEquals(OrderStatus.Paid, s.status)
        assertTrue(s.settled)
        assertFalse(s.paidInParts)
        assertEquals(listOf("pay"), s.payments.map { it.txId })
    }

    @Test
    fun aLateZeroNoteDoesNotMakeAnOnTimePaymentLate() {
        val s = state(tx("pay", "0.02", mined = HEIGHT + 1), tx("dust", "0", mined = expiry + 5), tip = expiry + 5)
        assertEquals(OrderStatus.Paid, s.status)
        assertFalse(s.late)
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
    }
}
