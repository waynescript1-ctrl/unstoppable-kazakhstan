package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId

/**
 * Refunds as the cashier sees them. The cashier phone holds a viewing key and sends nothing: it
 * only shows the extra of an overpaid order, which the owner sends back by hand from the shop's
 * spending wallet. That amount is exactly what came in above the invoice, never more. A refund
 * the owner sends, partial or whole, once or twice, is an outgoing transaction: it changes no
 * order and not the extra shown, so the cashier cannot tell that a refund was made, and
 * repeating one is the owner's to avoid.
 */
class CashierRefundScenariosTest {
    private val rate = BigDecimal("250000")
    private val issued = CashierLedger(shop = SHOP).issue(BigDecimal("5000"), rate, "7KQ2M9XD", ISSUED, HEIGHT)!!
    private val ledger = issued.first
    private val order = issued.second

    private fun pay(id: String, zec: String) = MemoJournal.entry(id, HEIGHT + 1, ISSUED + 30, BigDecimal(zec), listOf(order.memo))

    private fun refund(id: String, zec: String) =
        MemoJournal.entry(id, HEIGHT + 2, ISSUED + 120, BigDecimal(zec), listOf(order.memo), incoming = false)

    private fun state(entries: List<MemoJournalEntry>) = CashierDay.book(ledger, entries, ISSUED + 180, ALMATY, HEIGHT + 3).orders.single()

    @Test
    fun theAmountToSendBackIsExactlyWhatCameInAboveTheInvoice() {
        for ((payments, extra) in listOf(listOf("0.025") to "0.005", listOf("0.02", "0.02") to "0.02", listOf("0.015", "0.0075") to "0.0025")) {
            val s = state(payments.mapIndexed { i, zec -> pay("p$i", zec) })
            assertEquals("$payments", OrderStatus.Overpaid, s.status)
            assertEquals("$payments", 0, BigDecimal(extra).compareTo(CashierRefund.extra(s)))
            // never more than came in: the extra and the invoice add up to the payments
            assertEquals("$payments", 0, s.paid.compareTo(CashierRefund.extra(s)!! + order.amountZec))
        }
        // nothing to send back for an order paid exactly or short
        assertNull(CashierRefund.extra(state(listOf(pay("p", "0.02")))))
        assertNull(CashierRefund.extra(state(listOf(pay("p", "0.01")))))
    }

    @Test
    fun aRefundSentPartlyWhollyOrTwiceChangesNoOrderAndNotTheExtraShown() {
        val paid = listOf(pay("p", "0.025"))
        val before = state(paid)
        for (refunds in listOf(listOf(refund("r1", "0.002")), listOf(refund("r1", "0.005")), listOf(refund("r1", "0.005"), refund("r2", "0.005")))) {
            val after = state(paid + refunds)
            assertEquals(before, after)
            assertEquals(0, BigDecimal("0.005").compareTo(CashierRefund.extra(after)))
        }
        // nor is a refund money without an order on the day's book
        val book = CashierDay.book(ledger, paid + refund("r1", "0.005"), ISSUED + 180, ALMATY, HEIGHT + 3)
        assertEquals(emptyList<UnmatchedPayment>(), book.unmatched)
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
    }
}
