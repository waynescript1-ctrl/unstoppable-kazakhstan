package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.Locale

class MemoJournalMonthTest {
    // Kazakhstan's time, as a fixed offset so the test does not depend on the JDK's zone data
    private val almaty = ZoneOffset.ofHours(5)
    private val december = YearMonth.of(2026, 12)

    private fun at(utc: String) = Instant.parse(utc).epochSecond

    private fun tx(id: String, utc: String, zec: String, incoming: Boolean = true, mined: Long? = 4_763_000) =
        MemoJournal.entry(id, mined, at(utc), BigDecimal(zec), listOf("AQ1|dukeni-almaty|CODE|#1 200 KZT"), incoming)

    private fun report(vararg entries: MemoJournalEntry) = MemoJournalMonth.report(entries.toList(), december, almaty)

    @Test
    fun anEmptyMonthHasZeroTotalsAndOnlyItsTotalLines() {
        val report = report(tx("a", "2026-11-15T10:00:00Z", "1"))
        assertEquals(emptyList<MemoJournalEntry>(), report.rows)
        assertEquals(0, report.change.signum())
        assertEquals(
            "month,date,txid,direction,amount_zec\r\n" +
                "2026-12,,,total_in,0\r\n" +
                "2026-12,,,total_out,0\r\n" +
                "2026-12,,,change,0\r\n",
            MemoJournalMonth.csv(report, almaty),
        )
    }

    @Test
    fun theMonthFileIsTheSameWhateverThePhonesLanguage() {
        // the file and its hash are compared by others: dates, amounts and the change keep one form
        val report = report(tx("a", "2026-12-02T10:00:00Z", "1234.5"), tx("b", "2026-12-05T10:00:00Z", "1234.75", incoming = false))
        val expected = MemoJournalMonth.csv(report, almaty)
        val default = Locale.getDefault()
        try {
            for (language in listOf("ru", "kk", "de", "ar", "fa")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                assertEquals(language, expected, MemoJournalMonth.csv(report, almaty))
            }
        } finally {
            Locale.setDefault(default)
        }
        assertEquals("2026-12,,,change,-0.25", expected.split("\r\n").dropLast(1).last())
    }

    @Test
    fun incomingOnlyIsItsSumAndTheWholeChange() {
        val report = report(tx("a", "2026-12-02T10:00:00Z", "0.0006524"), tx("b", "2026-12-03T10:00:00Z", "0.00048715"))
        assertEquals(0, BigDecimal("0.00113955").compareTo(report.incoming))
        assertEquals(0, report.outgoing.signum())
        assertEquals(0, report.incoming.compareTo(report.change))
    }

    @Test
    fun outgoingIsTakenFromIncomingAndTheChangeCanBeNegative() {
        val report = report(
            tx("a", "2026-12-02T10:00:00Z", "0.5"),
            tx("b", "2026-12-05T10:00:00Z", "0.7", incoming = false),
        )
        assertEquals(0, BigDecimal("0.5").compareTo(report.incoming))
        assertEquals(0, BigDecimal("0.7").compareTo(report.outgoing))
        assertEquals(0, BigDecimal("-0.2").compareTo(report.change))
        assertEquals(
            "month,date,txid,direction,amount_zec\r\n" +
                "2026-12,2026-12-02T15:00:00+05:00,a,in,0.5\r\n" +
                "2026-12,2026-12-05T15:00:00+05:00,b,out,0.7\r\n" +
                "2026-12,,,total_in,0.5\r\n" +
                "2026-12,,,total_out,0.7\r\n" +
                "2026-12,,,change,-0.2\r\n",
            MemoJournalMonth.csv(report, almaty),
        )
    }

    @Test
    fun theMonthStartsAtLocalMidnightNotAtUtcMidnight() {
        val report = report(
            // 23:59:59 on 30 November in Almaty: November
            tx("nov", "2026-11-30T18:59:59Z", "1"),
            // 00:00 on 1 December in Almaty, still 30 November in UTC: December
            tx("dec", "2026-11-30T19:00:00Z", "2"),
            // 23:59:59 on 31 December in Almaty: December
            tx("last", "2026-12-31T18:59:59Z", "3"),
            // 00:00 on 1 January in Almaty: January
            tx("jan", "2026-12-31T19:00:00Z", "4"),
        )
        assertEquals(listOf("dec", "last"), report.rows.map { it.txId })
        assertEquals(0, BigDecimal("5").compareTo(report.incoming))
    }

    @Test
    fun aTransactionListedTwiceCountsOnce() {
        val payment = tx("a", "2026-12-02T10:00:00Z", "0.5")
        val report = report(payment, payment)
        assertEquals(1, report.rows.size)
        assertEquals(0, BigDecimal("0.5").compareTo(report.incoming))
    }

    @Test
    fun anUnminedTransactionIsLeftOut() {
        val report = report(tx("a", "2026-12-02T10:00:00Z", "0.5", mined = null))
        assertEquals(0, report.rows.size)
        assertEquals(0, report.incoming.signum())
    }

    @Test
    fun theRowsComeOldestFirstAndTheFileCarriesNoMemo() {
        val report = report(tx("b", "2026-12-03T10:00:00Z", "1"), tx("a", "2026-12-02T10:00:00Z", "1"))
        assertEquals(listOf("a", "b"), report.rows.map { it.txId })
        val csv = MemoJournalMonth.csv(report, almaty)
        assertFalse(csv, csv.contains("AQ1"))
        assertFalse(csv, csv.contains("dukeni"))
    }

    @Test
    fun everyDateCarriesItsSecondsSoAllRowsShareOneFormat() {
        // a block mined on the minute is written with ":00", like every other row
        val report = report(tx("a", "2026-12-02T10:00:00Z", "1"), tx("b", "2026-12-02T10:00:01Z", "1"))
        val dates = MemoJournalMonth.csv(report, almaty).split("\r\n").drop(1).take(2).map { it.split(",")[1] }
        assertEquals(listOf("2026-12-02T15:00:00+05:00", "2026-12-02T15:00:01+05:00"), dates)
    }

    @Test
    fun theMonthOnScreenIsItsNameInTheAppLanguageNotDigits() {
        // TalkBack reads "2026-12" as numbers; the line shows and says the month's own name
        assertEquals("December 2026", MemoJournalMonth.label(december, Locale.ENGLISH))
        assertEquals("декабрь 2026", MemoJournalMonth.label(december, Locale.forLanguageTag("ru")))
        // the phone's own pattern, and the plain one when java.time cannot read it
        assertEquals("2026 December", MemoJournalMonth.label(december, Locale.ENGLISH, "yyyy MMMM"))
        assertEquals("December 2026", MemoJournalMonth.label(december, Locale.ENGLISH, "U"))
    }

    @Test
    fun theFileIsNamedForItsMonth() {
        assertEquals("memo-journal-month-2026-12.csv", MemoJournalMonth.fileName(december))
    }

    @Test
    fun theNextMonthStopsAtTheCurrentOne() {
        assertEquals(december, MemoJournalMonth.next(YearMonth.of(2026, 11), december))
        assertEquals(december, MemoJournalMonth.next(december, december))
    }
}
