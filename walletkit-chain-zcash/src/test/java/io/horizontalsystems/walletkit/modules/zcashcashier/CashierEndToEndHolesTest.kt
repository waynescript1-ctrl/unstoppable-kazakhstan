package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId

/**
 * Holes found by following one sale end to end, as the shop owner and as a customer trying to
 * cheat: product, invoice, QR, payments, matching, voice and receipt, remainder and refund, the
 * day's totals and reconciliation. Each test of a hole failed before its fix; the one-order case
 * pins what did not change.
 */
class CashierEndToEndHolesTest {
    private val rate = BigDecimal("250000")
    private val start = CashierLedger(shop = SHOP)
    private val withA = start.issue(BigDecimal("5000"), rate, "7KQ2M9XD", ISSUED, HEIGHT)!!
    private val withB = withA.first.issue(BigDecimal("2500"), rate, "05VA0QHP", ISSUED, HEIGHT)!!
    private val ledger = withB.first
    private val a = withA.second
    private val b = withB.second

    // one transaction pays both orders by outputs of known value, and brings 0.005 ZEC more in an
    // output no order memo names: a plain memo, or none at all
    private fun splitWithExtra(plain: Boolean) = MemoJournal.entry(
        "abc", HEIGHT + 1, ISSUED + 30, BigDecimal("0.035"),
        listOf(a.memo, b.memo) + if (plain) listOf("thanks") else emptyList(),
        memoValues = listOf(BigDecimal("0.02"), BigDecimal("0.01")) + if (plain) listOf(BigDecimal("0.005")) else emptyList(),
    )

    @Test
    fun whatASplitTransactionBringsBeyondItsOrdersIsListedNeverLost() {
        for (plain in listOf(true, false)) {
            val entries = listOf(splitWithExtra(plain))
            val book = CashierDay.book(ledger, entries, ISSUED + 60, ALMATY, HEIGHT + 2)
            assertEquals(listOf(OrderStatus.Paid, OrderStatus.Paid), book.orders.map { it.status })
            val extra = book.unmatched.single()
            assertEquals("abc", extra.txId)
            assertEquals(UnmatchedReason.NoOrderMemo, extra.reason)
            assertEquals(0, BigDecimal("0.005").compareTo(extra.amount))
            // every zatoshi of the transaction is in the day's figures once
            val summary = CashierZReport.daySummary(book, ledger, entries, CashierDay.of(ISSUED, ALMATY), ALMATY)
            assertEquals(0, BigDecimal("0.035").compareTo(summary.paidZec + summary.unmatchedZec))
            assertEquals(1, summary.reconciliation.other)
            assertEquals(0, BigDecimal("0.005").compareTo(summary.reconciliation.otherZec))
            assertEquals(0, BigDecimal("0.03").compareTo(summary.reconciliation.ordersZec))
        }
    }

    @Test
    fun anotherShopsPartOfASplitTransactionCountsAsMoneyWithoutAnOrder() {
        val elsewhere = OrderMemo.build("other-shop", "Q4RT6YZ0", 1, BigDecimal("2500"))
        val entries = listOf(
            MemoJournal.entry(
                "ax", HEIGHT + 1, ISSUED + 30, BigDecimal("0.03"), listOf(a.memo, elsewhere),
                memoValues = listOf(BigDecimal("0.02"), BigDecimal("0.01")),
            ),
        )
        val book = CashierDay.book(ledger, entries, ISSUED + 60, ALMATY, HEIGHT + 2)
        assertEquals(UnmatchedReason.WrongShop, book.unmatched.single().reason)
        val reconciliation = CashierReconcile.of(book, entries, CashierDay.of(ISSUED, ALMATY), ALMATY)
        assertEquals(0, BigDecimal("0.02").compareTo(reconciliation.ordersZec))
        assertEquals(1, reconciliation.other)
        assertEquals(0, BigDecimal("0.01").compareTo(reconciliation.otherZec))
    }

    @Test
    fun aTransactionThatPaysOneOrderWholeLeavesNothingOver() {
        val entries = listOf(MemoJournal.entry("a", HEIGHT + 1, ISSUED + 30, BigDecimal("0.025"), listOf(a.memo, "thanks")))
        val book = CashierDay.book(ledger, entries, ISSUED + 60, ALMATY, HEIGHT + 2)
        // a single order takes the whole transaction, as before: overpaid, nothing unmatched
        assertEquals(OrderStatus.Overpaid, book.orders.single { it.order.number == a.number }.status)
        assertTrue(book.unmatched.isEmpty())
    }

    @Test
    fun theCustomerScreenNeverSaysPaidForAnOrderPaidTogetherWithOthers() {
        // one transaction names both orders and the split is not known: the first named takes it
        // all, a guess the cashier checks by hand, so the customer is not shown "Paid" either
        val entries = listOf(MemoJournal.entry("ab", HEIGHT + 1, ISSUED + 30, BigDecimal("0.02"), listOf(a.memo, b.memo)))
        val state = CashierDay.book(ledger, entries, ISSUED + 60, ALMATY, HEIGHT + 2).orders.single { it.order.number == a.number }
        assertTrue(state.settled && state.paidTogether)
        val uri = CashierInvoice.shown(ADDRESS, a).uri!!
        assertNull(CashierCustomerDisplay.of(state, uri))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        const val ADDRESS = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
    }
}
