package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

/**
 * The cashier app restarted in the middle of a shift: the ledger is written and read back
 * ([CashierLedgerJson]) between orders, as the store does on every change. Everything the screen
 * derives from it is the same before and after: the orders and their states, the open invoice's
 * link, the day's summary and reconciliation, and the numbering goes on where it stopped.
 */
class CashierRestartMidShiftTest {
    private fun reloaded(ledger: CashierLedger): CashierLedger = requireNotNull(CashierLedgerJson.decode(CashierLedgerJson.encode(ledger)))

    private fun issue(ledger: CashierLedger, kzt: String, code: String, at: Long): Pair<CashierLedger, ShopOrder> =
        requireNotNull(ledger.issue(BigDecimal(kzt), RATE, code, at, HEIGHT + (at - START) / 75, item = null, tipKzt = null))

    private fun paid(order: ShopOrder, id: String, zec: BigDecimal, height: Long?, time: Long) =
        MemoJournal.entry(id, height, if (height != null) time else 0, zec, listOf(order.memo))

    private data class Seen(
        val states: List<OrderState>,
        val summary: CashierSummary,
        val reconciliation: CashierReconciliation,
        val links: List<String?>,
    )

    private fun seen(ledger: CashierLedger, entries: List<MemoJournalEntry>, now: Long): Seen {
        val book = CashierDay.book(ledger, entries, now, ALMATY, HEIGHT + (now - START) / 75)
        val reconciliation = CashierReconcile.of(book, entries, DAY, ALMATY)
        val links = book.orders.filter { it.payments.isEmpty() }.map { CashierInvoice.shown(OURS, it.order).uri }
        return Seen(book.orders, CashierZReport.summary(book, reconciliation), reconciliation, links)
    }

    @Test
    fun aRestartBetweenOrdersChangesNothingTheCashierSees() {
        var ledger = CashierLedger(SHOP, 1)
        val (afterFirst, first) = issue(ledger, "5000", "7KQ2M9XD", START)
        val (afterSecond, second) = issue(afterFirst, "2500.50", "05VA0QHP", START + 120)
        ledger = afterSecond
        // order 1 paid and mined, order 2 paid by a payment not mined yet
        val entries = listOf(
            paid(first, "a", first.amountZec, HEIGHT + 1, START + 75),
            paid(second, "b", second.amountZec, null, 0),
        )
        val before = seen(ledger, entries, START + 300)
        val restarted = reloaded(ledger)
        assertEquals(ledger, restarted)
        assertEquals(before, seen(restarted, entries, START + 300))

        // the shift goes on: the next order is number 3, and an open invoice survives a second restart
        val (afterThird, third) = issue(restarted, "1200", "8ABCDEFG", START + 400)
        assertEquals(3, third.number)
        val open = seen(afterThird, entries, START + 450)
        assertNotNull(open.links.single())
        assertEquals(open, seen(reloaded(afterThird), entries, START + 450))
    }

    @Test
    fun anOrderPaidWhileTheAppWasClosedIsPaidAfterTheRestart() {
        val (ledger, order) = issue(CashierLedger(SHOP, 1), "5000", "7KQ2M9XD", START)
        val restarted = reloaded(ledger)
        // the payment came while the app was closed: the journal holds it when the app opens again
        val entries = listOf(paid(order, "a", order.amountZec, HEIGHT + 2, START + 150))
        val after = seen(restarted, entries, START + 600)
        assertEquals(seen(ledger, entries, START + 600), after)
        assertEquals(1, after.summary.paidOrders)
        assertEquals(0, order.amountZec.compareTo(after.summary.paidZec))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val OURS = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
        val RATE = BigDecimal("250000")
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
        val DAY: LocalDate = LocalDate.of(2025, 12, 18)
        // 10:00 on 18 December 2025 in Almaty
        val START = DAY.atTime(10, 0).atZone(ALMATY).toEpochSecond()
        const val HEIGHT = 3_000_000L
    }
}
