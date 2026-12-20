package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

/**
 * An order with payments on two days is on both days' books. Each day's totals count only the
 * payments mined that day (Almaty time), and the order counts as paid on the day the payment with
 * which its mined payments reached the invoice was mined. Added up, the daily Z-reports give what
 * came in, each payment once and each paid order once.
 */
class CashierAcrossMidnightTotalsTest {
    private val order = CashierLedger(shop = SHOP).issue(BigDecimal("5000"), BigDecimal("250000"), "7KQ2M9XD", ISSUED, HEIGHT)!!
    private val ledger = order.first
    private val memo = order.second.memo

    private fun paid(txId: String, zec: String, at: Long) =
        MemoJournal.entry(txId, HEIGHT + (at - ISSUED) / 75, at, BigDecimal(zec), listOf(memo))

    private fun day(date: LocalDate, entries: List<MemoJournalEntry>): CashierSummary {
        val now = CashierDay.end(date, ALMATY) - 1
        val seen = entries.filter { it.timestamp <= now }
        val book = CashierDay.book(ledger, seen, now, ALMATY, HEIGHT + (now - ISSUED) / 75)
        val summary = CashierZReport.daySummary(book, ledger, seen, date, ALMATY)
        // the shift QR's summary and the Z-report's mined column say the same as the screen
        assertEquals(summary.paidZec, CashierZReport.summary(book).paidZec)
        assertEquals(summary.paidOrders, CashierZReport.summary(book).paidOrders)
        val mined = CashierZReport.HEADER.indexOf("mined_zec")
        val rows = CashierZReport.build(book).split("\r\n").filter { it.startsWith("order,") }.map { it.split(",")[mined] }
        assertEquals(0, summary.paidZec.compareTo(rows.fold(BigDecimal.ZERO) { acc, zec -> acc + BigDecimal(zec) }))
        return summary
    }

    @Test
    fun anOrderPaidInPartsAcrossMidnightIsPaidOnTheSecondDayAndEachPartCountsOnce() {
        val entries = listOf(paid("first", "0.01", ISSUED + 300), paid("second", "0.01", NEXT_MORNING))
        val first = day(FIRST_DAY, entries)
        val second = day(SECOND_DAY, entries)
        assertEquals(0, BigDecimal("0.01").compareTo(first.paidZec))
        assertEquals(0, first.paidOrders)
        assertEquals(0, BigDecimal("0.01").compareTo(second.paidZec))
        assertEquals(0, BigDecimal("2500").compareTo(second.paidKzt))
        assertEquals(1, second.paidOrders)
        assertEquals(CashierPaymentMix(inParts = 1), second.mix)
        assertEquals(0, BigDecimal("0.02").compareTo(first.paidZec + second.paidZec))
    }

    @Test
    fun aSecondPaymentTheNextDayCountsItsMoneyThenButNotTheOrderAgain() {
        val entries = listOf(paid("first", "0.02", ISSUED + 300), paid("extra", "0.01", NEXT_MORNING))
        val first = day(FIRST_DAY, entries)
        val second = day(SECOND_DAY, entries)
        assertEquals(1, first.paidOrders)
        assertEquals(0, BigDecimal("0.02").compareTo(first.paidZec))
        assertEquals(0, second.paidOrders)
        assertEquals(CashierPaymentMix(), second.mix)
        assertEquals(0, BigDecimal("0.01").compareTo(second.paidZec))
        assertEquals(0, BigDecimal("0.03").compareTo(first.paidZec + second.paidZec))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val HEIGHT = 3_000_000L
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
        val FIRST_DAY: LocalDate = LocalDate.of(2026, 12, 18)
        val SECOND_DAY: LocalDate = FIRST_DAY.plusDays(1)
        val ISSUED = FIRST_DAY.atTime(22, 0).atZone(ALMATY).toEpochSecond()
        val NEXT_MORNING = SECOND_DAY.atTime(9, 0).atZone(ALMATY).toEpochSecond()
    }
}
