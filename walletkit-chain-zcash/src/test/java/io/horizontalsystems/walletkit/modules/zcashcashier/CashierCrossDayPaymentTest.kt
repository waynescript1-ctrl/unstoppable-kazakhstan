package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

/**
 * One transaction that pays an order issued just before midnight and one issued just after it:
 * both are on the new day's book (the earlier one because its payment came that day), each counted
 * once in the Z-report and the reconciliation, and the voice and the quiet signal stay silent while
 * the split between them is a guess.
 */
class CashierCrossDayPaymentTest {
    private val midnight = CashierDay.start(DAY, ALMATY)

    // issued at 23:55 the day before, still open at midnight; and at 00:00:30 of the day
    private val yesterday = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("2500"), RATE, BigDecimal("0.01"), midnight - 300, midnight + 600)
    private val today = ShopOrder(2, SHOP, "05VA0QHP", BigDecimal("5000"), RATE, BigDecimal("0.02"), midnight + 30, midnight + 930)
    private val ledger = CashierLedger(SHOP, 3, listOf(yesterday, today))

    private fun both(vararg first: ShopOrder, known: Boolean = false): MemoJournalEntry {
        val orders = first.toList() + listOf(yesterday, today).filter { it !in first }
        val values = if (known) orders.map { it.amountZec } else emptyList()
        return MemoJournal.entry("tx", 100, midnight + 60, BigDecimal("0.03"), orders.map { it.memo }, memoValues = values)
    }

    private fun book(entries: List<MemoJournalEntry>) = CashierDay.book(ledger, entries, midnight + 120, ALMATY)

    private fun spoken(entries: List<MemoJournalEntry>): List<Int> {
        val announcer = CashierAnnouncer()
        val alerts = CashierAlerts()
        // the screen is open before the payment comes: both orders waiting
        val before = book(emptyList()).orders
        alerts.add(announcer.onOrders(before), midnight + 70, voiceOn = true, signalOn = true)
        val after = book(entries).orders
        alerts.add(announcer.onOrders(after), midnight + 80, voiceOn = true, signalOn = true)
        val said = alerts.toSay(after, midnight + 80, voiceOn = true).map { it.order.number }
        val signalled = alerts.toSignal(after, midnight + 80, signalOn = true).map { it.order.number }
        assertEquals(said, signalled)
        return said.sorted()
    }

    @Test
    fun withKnownSharesBothOrdersAreOnTheNewDayAndCountedOnce() {
        val entries = listOf(both(yesterday, known = true))
        val book = book(entries)
        assertEquals(setOf(1, 2), book.orders.map { it.order.number }.toSet())
        assertTrue(book.orders.all { it.settled && !it.paidTogether })
        assertTrue(book.unmatched.isEmpty())
        val reconciliation = CashierReconcile.of(book, entries, DAY, ALMATY)
        assertEquals(2, reconciliation.orders)
        assertEquals(0, BigDecimal("0.03").compareTo(reconciliation.ordersZec))
        assertEquals(0, reconciliation.other)
        val summary = CashierZReport.summary(book, reconciliation)
        assertEquals(2, summary.paidOrders)
        assertEquals(0, BigDecimal("0.03").compareTo(summary.paidZec))
        assertEquals(listOf(1, 2), spoken(entries))
    }

    @Test
    fun withUnknownSharesTheFirstOrderNamedTakesItAllAndTheTransactionCountsOnce() {
        listOf(yesterday, today).forEach { first ->
            val entries = listOf(both(first))
            val book = book(entries)
            assertTrue(book.orders.all { it.paidTogether })
            val taker = book.orders.single { it.order == first }
            assertEquals(0, BigDecimal("0.03").compareTo(taker.paid))
            assertTrue(taker.settled)
            assertTrue(book.orders.single { it.order != first }.status in setOf(OrderStatus.Waiting, OrderStatus.Expired))
            val reconciliation = CashierReconcile.of(book, entries, DAY, ALMATY)
            assertEquals(1, reconciliation.orders)
            assertEquals(0, BigDecimal("0.03").compareTo(reconciliation.ordersZec))
            assertEquals(0, reconciliation.other)
            assertEquals(0, BigDecimal("0.03").compareTo(CashierZReport.summary(book, reconciliation).paidZec))
        }
    }

    @Test
    fun withUnknownSharesNeitherOrderIsSaidNorSignalled() {
        // which order takes the payment depends only on the order of the memos: a guess, so nothing
        // tells the cashier to hand over the goods; the screen asks to check the split by hand
        assertTrue(spoken(listOf(both(yesterday))).isEmpty())
        assertTrue(spoken(listOf(both(today))).isEmpty())
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        val RATE = BigDecimal("250000")
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
        val DAY: LocalDate = LocalDate.of(2025, 12, 18)
    }
}
