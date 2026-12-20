package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalMonth
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalMonthKzt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * 36 days of a shop, one order a day paid five minutes after it was issued. On the last day the
 * ledger is pruned to [CashierLedger.KEEP_SECONDS]: only the first day's order goes. The Z-report
 * of every day still kept is the same as before pruning; a late payment for the pruned order is
 * an unknown order; the month reports give the pruned order's payments no rate; nothing throws.
 */
class CashierShopMonthPruneTest {
    private val issued = (0..LAST).map { d -> CashierDay.start(FIRST.plusDays(d.toLong()), ALMATY) + NOON }

    private val full = issued.foldIndexed(CashierLedger(shop = SHOP)) { d, l, at ->
        l.issue(BigDecimal("5000"), RATE, code(d), at, height(at))!!.first
    }

    // the first day's order paid again on the last day, after it was pruned
    private val lateAt = issued[LAST] + 1800
    private val entries: List<MemoJournalEntry> = full.orders.mapIndexed { d, order ->
        MemoJournal.entry("d$d", height(issued[d] + 300), issued[d] + 300, order.amountZec, listOf(order.memo))
    } + MemoJournal.entry("late", height(lateAt), lateAt, BigDecimal("0.02"), listOf(full.orders.first().memo))

    private val pruned = full.pruneAt(issued[LAST] + 3600)

    private fun zReport(ledger: CashierLedger, d: Int): Pair<String, CashierSummary> {
        val date = FIRST.plusDays(d.toLong())
        val now = CashierDay.end(date, ALMATY) - 1
        val seen = entries.filter { it.timestamp <= now }
        val book = CashierDay.book(ledger, seen, now, ALMATY, height(now))
        return CashierZReport.build(book) to CashierZReport.daySummary(book, ledger, seen, date, ALMATY)
    }

    @Test
    fun pruningDropsOnlyTheOrderOlderThanKeptAndTheCounterGoesOn() {
        assertFalse(full.clockLooksAhead(issued[LAST] + 3600))
        assertEquals((2..LAST + 1).toList(), pruned.orders.map { it.number })
        assertEquals(full.nextNumber, pruned.nextNumber)
        val read = CashierLedgerJson.decode(CashierLedgerJson.encode(pruned))!!
        assertEquals(pruned, read)
        assertEquals(LAST + 2, read.issue(BigDecimal("100"), RATE, "Q4RT6YZ0", issued[LAST] + 3700, height(issued[LAST] + 3700))!!.second.number)
    }

    @Test
    fun theZReportOfEveryDayStillKeptIsUnchangedByPruning() {
        for (d in 1 until LAST) {
            assertEquals("day $d", zReport(full, d), zReport(pruned, d))
            assertEquals(1, zReport(pruned, d).second.paidOrders)
        }
    }

    @Test
    fun aLatePaymentForAPrunedOrderIsAnUnknownOrder() {
        val (before, _) = zReport(full, LAST)
        val (after, summary) = zReport(pruned, LAST)
        // with the order still kept, its second payment puts it on today's book: paid twice
        val row = before.split("\r\n").single { it.contains("late") }
        assertTrue(row, row.startsWith("order,1,") && row.contains(",overpaid,") && row.contains("d0;late"))
        val late = after.split("\r\n").single { it.contains("late") }
        assertTrue(late, late.startsWith("unmatched,") && late.contains("unknown_order"))
        assertEquals(1, summary.paidOrders)
        assertEquals(1, summary.unmatched)
        assertEquals(0, BigDecimal("0.02").compareTo(summary.unmatchedZec))
        // the journal is still read from before the oldest order kept, so the late payment is seen
        assertTrue(lateAt >= CashierJournal.since(pruned.orders, issued[LAST] + 3600))
    }

    @Test
    fun theMonthReportsGiveThePrunedOrdersPaymentsNoRate() {
        val months = (0..LAST).map { YearMonth.from(FIRST.plusDays(it.toLong())) }.distinct()
        val noRate = months.sumOf { month ->
            val report = MemoJournalMonth.report(entries, month, ALMATY)
            val csv = MemoJournalMonth.csv(report, ALMATY, pruned.orders).split("\r\n").filter { it.isNotEmpty() }
            assertEquals(1 + report.rows.size + 4, csv.size)
            csv.count { it.endsWith(",${MemoJournalMonthKzt.NO_RATE}") }
        }
        // the first day's payment and the late one name only the pruned order
        assertEquals(2, noRate)
        val rates = MemoJournalMonthKzt.rates(entries, pruned.orders)
        assertEquals(LAST, rates.size)
        assertTrue(rates.keys.none { it == "d0" || it == "late" })
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val LAST = 35
        const val NOON = 12 * 3600L
        val RATE = BigDecimal("250000")
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
        val FIRST: LocalDate = LocalDate.of(2026, 11, 1)
        const val FIRST_HEIGHT = 3_100_000L

        fun height(time: Long): Long = FIRST_HEIGHT + (time - CashierDay.start(FIRST, ALMATY)) / 75

        fun code(n: Int): String =
            (0 until Aq1DonationMemo.CODE_LENGTH).map { Aq1DonationMemo.ALPHABET[(n shr (5 * (7 - it))) and 31] }.joinToString("")
    }
}
