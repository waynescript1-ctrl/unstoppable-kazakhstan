package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.random.Random

/**
 * The memo journal's month report (FORK_README.md): a month in the phone's zone, each mined transaction once, the
 * same file however the wallet lists its transactions.
 */
class MemoJournalMonthFuzzTest {
    // a zone without daylight saving, as a fixed offset so the test does not depend on zone data
    private val almaty = ZoneOffset.ofHours(5)
    private val berlin = ZoneId.of("Europe/Berlin")
    private val december = YearMonth.of(2026, 12)

    private fun at(local: String) = OffsetDateTime.parse(local).toEpochSecond()

    private fun tx(id: String, time: Long, zec: String, incoming: Boolean = true, mined: Long? = 4_763_000) =
        MemoJournal.entry(id, mined, time, BigDecimal(zec), emptyList(), incoming)

    private fun records(csv: String) = csv.removeSuffix("\r\n").split("\r\n")

    @Test
    fun aMonthWithoutTransactionsIsItsHeaderAndThreeZeroTotals() {
        val february = YearMonth.of(2028, 2)
        val csv = MemoJournalMonth.csv(MemoJournalMonth.report(emptyList(), february, almaty), almaty)
        assertEquals(
            listOf("month,date,txid,direction,amount_zec", "2028-02,,,total_in,0", "2028-02,,,total_out,0", "2028-02,,,change,0"),
            records(csv),
        )
    }

    @Test
    fun thirtyOneDaysOfManyRowsGiveOneRecordEachInTheMonthAndTheirTotals() {
        val random = Random(SEED)
        val window = MemoJournalMonth.window(december, almaty)
        val entries = (1..ROWS).map { n ->
            // spread over the month and a day either side, a few on its first and last second
            val time = when (n % 50) {
                0 -> window.first
                1 -> window.last
                2 -> window.last + 1
                3 -> window.first - 1
                else -> random.nextLong(window.first - DAY, window.last + DAY)
            }
            val zec = BigDecimal(random.nextLong(1, 100_000_000)).movePointLeft(8).toPlainString()
            tx("t$n", time, zec, incoming = random.nextBoolean(), mined = if (n % 20 == 0) null else HEIGHT + n)
        }
        val report = MemoJournalMonth.report(entries, december, almaty)
        val expected = entries.filter { it.minedHeight != null && it.timestamp in window }
        assertEquals(expected.map { it.txId }.toSet(), report.rows.map { it.txId }.toSet())
        assertEquals(expected.filter { it.incoming }.sumOf { it.amount }.compareTo(report.incoming), 0)
        assertEquals(expected.filterNot { it.incoming }.sumOf { it.amount }.compareTo(report.outgoing), 0)
        val lines = records(MemoJournalMonth.csv(report, almaty))
        assertEquals(report.rows.size + 4, lines.size)
        val dates = lines.drop(1).dropLast(3).map { it.split(",")[1] }
        assertTrue(dates.all { it.startsWith("2026-12-") && it.endsWith("+05:00") })
        assertEquals(dates.sortedBy { OffsetDateTime.parse(it).toEpochSecond() }, dates)
    }

    @Test
    fun theFileDoesNotDependOnTheOrderTheWalletListsItsTransactionsIn() {
        val random = Random(SEED)
        val window = MemoJournalMonth.window(december, almaty)
        // each transaction listed up to three times, the copies in different blocks and times, as
        // between two readings across a reorg, some of them not mined
        val entries = (1..300).flatMap { n ->
            (1..random.nextInt(1, 4)).map {
                val time = random.nextLong(window.first, window.last + 1)
                tx("t$n", time, "0.0${n % 9 + 1}", mined = if (random.nextInt(5) == 0) null else HEIGHT + random.nextLong(0, 50))
            }
        }
        val csv = MemoJournalMonth.csv(MemoJournalMonth.report(entries, december, almaty), almaty)
        repeat(SHUFFLES) {
            val shuffled = entries.shuffled(random)
            assertEquals(csv, MemoJournalMonth.csv(MemoJournalMonth.report(shuffled, december, almaty), almaty))
        }
    }

    @Test
    fun theLeapDayIsInFebruaryAndMarchStartsAtItsMidnight() {
        val february = YearMonth.of(2028, 2)
        assertEquals(29L * DAY, MemoJournalMonth.window(february, almaty).let { it.last + 1 - it.first })
        assertEquals(28L * DAY, MemoJournalMonth.window(YearMonth.of(2027, 2), almaty).let { it.last + 1 - it.first })
        val entries = listOf(
            tx("jan", at("2028-01-31T23:59:59+05:00"), "1"),
            tx("first", at("2028-02-01T00:00:00+05:00"), "2"),
            tx("leap", at("2028-02-29T23:59:59+05:00"), "3"),
            tx("march", at("2028-03-01T00:00:00+05:00"), "4"),
        )
        val report = MemoJournalMonth.report(entries, february, almaty)
        assertEquals(listOf("first", "leap"), report.rows.map { it.txId })
        assertTrue("2028-02,2028-02-29T23:59:59+05:00,leap,in,3" in records(MemoJournalMonth.csv(report, almaty)))
        assertEquals(listOf("march"), MemoJournalMonth.report(entries, YearMonth.of(2028, 3), almaty).rows.map { it.txId })
    }

    @Test
    fun aMonthWithAClockChangeIsAnHourShorterOrLongerAndEachDateCarriesItsOffset() {
        val march = YearMonth.of(2026, 3)
        assertEquals(31L * DAY - HOUR, MemoJournalMonth.window(march, berlin).let { it.last + 1 - it.first })
        assertEquals(31L * DAY + HOUR, MemoJournalMonth.window(YearMonth.of(2026, 10), berlin).let { it.last + 1 - it.first })
        // the clocks go forward at 01:00 UTC on 29 March 2026
        val before = tx("before", Instant.parse("2026-03-29T00:30:00Z").epochSecond, "1")
        val after = tx("after", Instant.parse("2026-03-29T01:30:00Z").epochSecond, "1")
        val lines = records(MemoJournalMonth.csv(MemoJournalMonth.report(listOf(after, before), march, berlin), berlin))
        assertTrue("2026-03,2026-03-29T01:30:00+01:00,before,in,1" in lines)
        assertTrue("2026-03,2026-03-29T03:30:00+02:00,after,in,1" in lines)
        assertFalse(lines.any { it.contains("T02:") })
    }

    private companion object {
        const val SEED = 93
        const val ROWS = 31 * 40
        const val SHUFFLES = 20
        const val HEIGHT = 4_700_000L
        const val DAY = 86_400L
        const val HOUR = 3_600L
    }
}
