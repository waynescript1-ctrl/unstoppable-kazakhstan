package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneOffset

/**
 * An order is paid once its mined payments, in block order, reach the invoice. A note of a few
 * zatoshi with the order's memo (anyone who read the QR can send one) is a payment, but it cannot
 * hold back or make late what the mined payments already paid: an unmined extra note does not keep
 * the order waiting, and a payment mined after the one that completed the invoice is extra, never
 * late. A dust note alone still makes the order Underpaid: something did arrive.
 */
class CashierDustNoteTest {
    private val order = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), ISSUED, ISSUED + 900, HEIGHT)
    private val expiry = HEIGHT + CashierLedger.EXPIRY_BLOCKS

    private fun tx(id: String, amount: String, mined: Long?): MemoJournalEntry =
        MemoJournal.entry(id, mined, ISSUED + 30, BigDecimal(amount), listOf(order.memo))

    private fun book(vararg entries: MemoJournalEntry, tip: Long = HEIGHT + 5) =
        CashierMatch.book(listOf(order), entries.toList(), SHOP, ISSUED + 60, since = ISSUED, tipHeight = tip)

    private fun state(vararg entries: MemoJournalEntry, tip: Long = HEIGHT + 5) = book(*entries, tip = tip).orders.single()

    @Test
    fun anUnminedDustNoteNextToAMinedFullPaymentDoesNotHoldItBack() {
        val s = state(tx("pay", "0.02", mined = HEIGHT + 1), tx("dust", DUST, mined = null))
        assertEquals(OrderStatus.Paid, s.status)
        assertTrue(s.confirmed)
        assertTrue(s.settled)
        assertFalse(s.awaitingConfirmation)
        assertTrue(CashierReceipt.available(s))
    }

    @Test
    fun aDustNoteMinedAfterExpiryDoesNotMakeAnOnTimePaymentLate() {
        val s = state(tx("pay", "0.02", mined = HEIGHT + 1), tx("dust", DUST, mined = expiry + 5), tip = expiry + 5)
        assertEquals(OrderStatus.Paid, s.status)
        assertTrue(s.settled)
        assertFalse(s.late)
    }

    @Test
    fun anUnminedSecondPaymentIsExtraAndItsRefundWaitsUntilItIsMined() {
        val pending = state(tx("pay", "0.02", mined = HEIGHT + 1), tx("again", "0.02", mined = null))
        assertEquals(OrderStatus.Overpaid, pending.status)
        assertTrue(pending.settled)
        // the extra may still drop out: no amount to send back yet
        assertNull(CashierRefund.extra(pending))
        val mined = state(tx("pay", "0.02", mined = HEIGHT + 1), tx("again", "0.02", mined = HEIGHT + 3))
        assertEquals(0, BigDecimal("0.02").compareTo(CashierRefund.extra(mined)))
    }

    @Test
    fun aDustNoteAloneIsUnderpaid() {
        val s = state(tx("dust", DUST, mined = HEIGHT + 1))
        assertEquals(OrderStatus.Underpaid, s.status)
        assertFalse(s.settled)
        assertEquals(0, BigDecimal("0.01999999").compareTo(CashierRemainder.missing(s)))
    }

    @Test
    fun thePaymentThatCompletesTheInvoiceDecidesWhetherItIsLate() {
        // dust in time, the full payment after the expiry height: paid late
        val late = state(tx("dust", DUST, mined = HEIGHT + 1), tx("pay", "0.02", mined = expiry + 3), tip = expiry + 3)
        assertTrue(late.late)
        // half in time, the remainder late: paid late
        val parts = state(tx("a", "0.01", mined = HEIGHT + 1), tx("b", "0.01", mined = expiry + 3), tip = expiry + 3)
        assertEquals(OrderStatus.Paid, parts.status)
        assertTrue(parts.late)
    }

    @Test
    fun aFullPaymentNotMinedYetStillWaitsForConfirmation() {
        val s = state(tx("dust", DUST, mined = HEIGHT + 1), tx("pay", "0.02", mined = null))
        assertEquals(OrderStatus.Paid, s.status)
        assertTrue(s.awaitingConfirmation)
        assertFalse(s.settled)
    }

    @Test
    fun theShiftReconciliationCountsAnOrderSettledNextToAnUnminedDustNote() {
        val entries = listOf(tx("pay", "0.02", mined = HEIGHT + 1), tx("dust", DUST, mined = null))
        val day = Instant.ofEpochSecond(ISSUED).atZone(ZoneOffset.UTC).toLocalDate()
        val result = CashierReconcile.of(book(*entries.toTypedArray()), entries, day, ZoneOffset.UTC)
        assertEquals(1, result.orders)
        assertEquals(0, BigDecimal("0.02").compareTo(result.ordersZec))
        assertEquals(0, result.missing)
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        const val DUST = "0.00000001"
    }
}
