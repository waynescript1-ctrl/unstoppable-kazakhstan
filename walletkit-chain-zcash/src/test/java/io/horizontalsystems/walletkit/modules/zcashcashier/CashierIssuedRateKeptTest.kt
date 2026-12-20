package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId

/**
 * An invoice keeps the rate it was issued at. A later price that is refused (a thousandfold jump
 * within the hour) or a later rate that is used (a move after the hour) changes no order already
 * issued: it is still paid by its own ZEC amount within its blocks, its remainder is counted at
 * its own rate, and the Z-report and the day's tenge total use that rate.
 */
class CashierIssuedRateKeptTest {
    private val rate = BigDecimal("250000")
    private val first = CashierLedger(shop = SHOP).issue(BigDecimal("5000"), rate, "7KQ2M9XD", ISSUED, HEIGHT)!!
    private val order = first.second

    private fun pay(id: String, zec: String, at: Long) = MemoJournal.entry(id, HEIGHT + 2, at, BigDecimal(zec), listOf(order.memo))

    @Test
    fun aRefusedJumpAfterIssueLeavesTheInvoicePayableAtItsOwnRate() {
        val now = ISSUED + 120
        // the price server now says a thousand times more: refused, no new invoice
        val jumped = rate * BigDecimal(1000)
        assertTrue(CashierRateJump.jumped(jumped, first.first.orders, now))
        assertNull(CashierRate.usable(jumped, now, now, true)?.takeUnless { CashierRateJump.jumped(it, first.first.orders, now) })

        val book = CashierDay.book(first.first, listOf(pay("t", "0.02", now)), now + 60, ALMATY, HEIGHT + 3)
        val state = book.orders.single()
        assertEquals(OrderStatus.Paid, state.status)
        assertEquals(0, BigDecimal("5000").compareTo(state.paidKzt))

        val row = CashierZReport.build(book).split("\r\n")[1].split(",")
        val cell = { name: String -> row[CashierZReport.HEADER.indexOf(name)] }
        assertEquals("250000", cell("rate_kzt_per_zec"))
        assertEquals("0.02", cell("expected_zec"))
        assertEquals("5000.00", cell("paid_kzt_at_issue_rate"))
        assertEquals(0, BigDecimal("5000").compareTo(CashierZReport.summary(book).paidKzt))
    }

    @Test
    fun aNewRateUsedLaterChangesNoEarlierOrder() {
        // after the hour the price doubled and a second order is issued at it
        val later = ISSUED + CashierRateJump.WINDOW_SECONDS + 1
        val doubled = rate * BigDecimal(2) + BigDecimal.ONE
        assertFalse(CashierRateJump.jumped(doubled, first.first.orders, later))
        val (ledger, second) = first.first.issue(BigDecimal("5000"), doubled, "05VA0QHP", later, HEIGHT + 50)!!
        assertEquals(0, rate.compareTo(ledger.orders.first().rateKztPerZec))

        // the first order, paid half before and half after the new rate: its own rate throughout
        val entries = listOf(pay("a", "0.01", ISSUED + 60), pay("b", "0.005", ISSUED + 120))
        val book = CashierDay.book(ledger, entries, later + 60, ALMATY, HEIGHT + 51)
        val state = book.orders.single { it.order.number == order.number }
        assertEquals(OrderStatus.Underpaid, state.status)
        assertEquals(0, BigDecimal("0.005").compareTo(CashierRemainder.missing(state)))
        assertEquals(0, BigDecimal("1250").compareTo(CashierRemainder.missingKzt(state)))
        assertEquals(0, BigDecimal("3750").compareTo(CashierZReport.summary(book).paidKzt))
        // the second order asks for less ZEC for the same tenge, at its own rate
        assertTrue(second.amountZec < order.amountZec)
        assertEquals(0, doubled.compareTo(book.orders.single { it.order.number == second.number }.order.rateKztPerZec))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
    }
}
