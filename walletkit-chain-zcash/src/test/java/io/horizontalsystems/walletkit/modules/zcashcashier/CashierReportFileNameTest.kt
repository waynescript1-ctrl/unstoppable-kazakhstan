package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * The shared report files are named by the Almaty date (the phone's zone), the day the report
 * covers, not by the UTC date: at 00:30 in Almaty it is still the day before in UTC. The screen
 * takes the date as `CashierDay.of(now, zone)` and the month as `YearMonth.now(zone)` with the
 * phone's zone (read from the view models, not tested).
 */
class CashierReportFileNameTest {
    private fun at(date: LocalDate, hour: Int, minute: Int) = date.atTime(hour, minute).atZone(ALMATY).toEpochSecond()

    @Test
    fun theZReportIsNamedByTheAlmatyDayItsBookCovers() {
        val evening = at(DAY, 23, 30)
        val afterMidnight = at(DAY.plusDays(1), 0, 30)
        assertEquals("z-report-$SHOP-2026-12-19.csv", CashierZReport.fileName(SHOP, CashierDay.of(evening, ALMATY)))
        assertEquals("z-report-$SHOP-2026-12-20.csv", CashierZReport.fileName(SHOP, CashierDay.of(afterMidnight, ALMATY)))
        // in UTC 00:30 Almaty is still the 19th: the name follows Almaty
        assertEquals(DAY, CashierDay.of(afterMidnight, ZoneOffset.UTC))

        // the order issued at 00:30 is on the book of the day the name says
        val (ledger, order) = CashierLedger(shop = SHOP).issue(BigDecimal("5000"), BigDecimal("250000"), "7KQ2M9XD", afterMidnight, HEIGHT)!!
        val book = CashierDay.book(ledger, emptyList(), afterMidnight + 60, ALMATY, HEIGHT + 1)
        assertEquals(listOf(order.number), book.orders.map { it.order.number })
        assertTrue(afterMidnight in book.day!!)
        assertEquals(CashierDay.start(DAY.plusDays(1), ALMATY), book.day!!.first)
    }

    @Test
    fun theMonthReportIsNamedByTheAlmatyMonthItsRowsCover() {
        val newYear = at(LocalDate.of(2027, 1, 1), 0, 30)
        val month = YearMonth.from(CashierDay.of(newYear, ALMATY))
        assertEquals("memo-journal-month-2027-01.csv", MemoJournalMonth.fileName(month))
        assertTrue(newYear in MemoJournalMonth.window(month, ALMATY))
        // in UTC it is still December
        assertEquals(YearMonth.of(2026, 12), YearMonth.from(CashierDay.of(newYear, ZoneOffset.UTC)))
        val lastEvening = at(LocalDate.of(2026, 12, 31), 23, 30)
        assertEquals("memo-journal-month-2026-12.csv", MemoJournalMonth.fileName(YearMonth.from(CashierDay.of(lastEvening, ALMATY))))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val HEIGHT = 3_000_000L
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
        val DAY: LocalDate = LocalDate.of(2026, 12, 19)
    }
}
