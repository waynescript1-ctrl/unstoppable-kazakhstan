package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId

/**
 * Two cashier phones of one shop: the same viewing key, so both see every payment, and a ledger
 * each, numbered from 1 on both. A payment is matched by its code, so it pays the order of the
 * phone that issued it; the other phone lists it as an unknown order, never as its own order of
 * the same number. Each phone's reconciliation agrees with its own Z-report.
 */
class CashierTwoPhonesTest {
    private val rate = BigDecimal("250000")

    private fun phone(kzt: List<String>): CashierLedger =
        kzt.foldIndexed(CashierLedger(shop = SHOP)) { i, l, amount ->
            l.issue(BigDecimal(amount), rate, Aq1DonationMemo.newDonorCode(), ISSUED + i * 60, HEIGHT)!!.first
        }

    private val a = phone(listOf("5000", "2500", "1000"))
    private val b = phone(listOf("5000", "7500", "1000"))

    // A's order #1 and B's order #2 are paid; both phones read the same journal
    private val entries = listOf(
        MemoJournal.entry("tx-a1", HEIGHT + 2, ISSUED + 300, a.orders[0].amountZec, listOf(a.orders[0].memo)),
        MemoJournal.entry("tx-b2", HEIGHT + 3, ISSUED + 360, b.orders[1].amountZec, listOf(b.orders[1].memo)),
    )

    private fun book(ledger: CashierLedger) = CashierDay.book(ledger, entries, ISSUED + 600, ALMATY, HEIGHT + 4)

    @Test
    fun bothPhonesNumberFromOneButTheirCodesDiffer() {
        assertEquals(a.orders.map { it.number }, b.orders.map { it.number })
        assertTrue((a.orders.map { it.code } intersect b.orders.map { it.code }.toSet()).isEmpty())
        // the codes are 40 random bits: a thousand drawn on each of two phones do not meet
        val drawn = List(2 * 1000) { Aq1DonationMemo.newDonorCode() }
        assertEquals(drawn.size, drawn.toSet().size)
    }

    @Test
    fun aPaymentPaysTheOrderOfThePhoneThatIssuedItAndIsUnknownOnTheOther() {
        val onA = book(a)
        assertEquals(OrderStatus.Paid, onA.orders.single { it.order.number == 1 }.status)
        assertEquals(OrderStatus.Waiting, onA.orders.single { it.order.number == 2 }.status)
        val strangerOnA = onA.unmatched.single()
        assertEquals("tx-b2" to UnmatchedReason.UnknownOrder, strangerOnA.txId to strangerOnA.reason)

        val onB = book(b)
        // B's order #1 has the same number as A's paid order, never its payment
        assertEquals(OrderStatus.Waiting, onB.orders.single { it.order.number == 1 }.status)
        assertEquals(OrderStatus.Paid, onB.orders.single { it.order.number == 2 }.status)
        val strangerOnB = onB.unmatched.single()
        assertEquals("tx-a1" to UnmatchedReason.UnknownOrder, strangerOnB.txId to strangerOnB.reason)
    }

    @Test
    fun eachPhonesReconciliationAgreesWithItsOwnZReport() {
        for ((ledger, own, other) in listOf(Triple(a, a.orders[0], b.orders[1]), Triple(b, b.orders[1], a.orders[0]))) {
            val book = book(ledger)
            val summary = CashierZReport.daySummary(book, ledger, entries, CashierDay.of(ISSUED, ALMATY), ALMATY)
            val r = summary.reconciliation
            assertEquals(1, summary.paidOrders)
            assertEquals(1, r.orders)
            assertEquals(0, own.amountZec.compareTo(summary.paidZec))
            assertEquals(0, summary.paidZec.compareTo(r.ordersZec))
            assertEquals(1, r.other)
            assertEquals(0, other.amountZec.compareTo(r.otherZec))
            assertEquals(0, summary.unmatchedZec.compareTo(r.otherZec))
            assertEquals(0, r.missing)
        }
        // the two phones together account for every payment once
        val total = entries.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount }
        val paidOnBoth = listOf(a, b).fold(BigDecimal.ZERO) { acc, l -> acc + CashierZReport.summary(book(l)).paidZec }
        assertEquals(0, total.compareTo(paidOnBoth))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
    }
}
