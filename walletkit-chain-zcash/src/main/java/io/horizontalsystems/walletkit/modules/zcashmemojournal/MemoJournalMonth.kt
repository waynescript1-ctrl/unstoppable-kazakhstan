package io.horizontalsystems.walletkit.modules.zcashmemojournal

import io.horizontalsystems.walletkit.modules.zcashcashier.OrderMemo
import io.horizontalsystems.walletkit.modules.zcashcashier.ShopOrder
import java.math.BigDecimal
import java.time.Instant
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * One month of the journal: its mined transactions, oldest first, each once, and what came in,
 * what went out (fee included, as the journal's amounts are) and the balance change, in ZEC.
 */
data class MemoJournalMonthReport(
    val month: YearMonth,
    val rows: List<MemoJournalEntry>,
    val incoming: BigDecimal,
    val outgoing: BigDecimal,
) {
    val change: BigDecimal get() = incoming - outgoing
}

/**
 * The monthly report of the memo journal. A month is counted in the phone's time zone, from the
 * first day's midnight up to the next month's. Only mined transactions count: an unmined one has
 * no block time yet and may never be mined. Only a shop wallet's report has a tenge column, from
 * the rates fixed in its cashier orders ([MemoJournalMonthKzt]): the app keeps no tenge rate for
 * past dates, and fetching one would be a new request.
 */
object MemoJournalMonth {
    val HEADER = listOf("month", "date", "txid", "direction", "amount_zec")

    private val COPY_ORDER = compareBy<MemoJournalEntry>({ it.minedHeight }, { it.timestamp }, { it.amount }, { it.incoming })

    /** The month as epoch seconds, [first, end). */
    fun window(month: YearMonth, zone: ZoneId): LongRange {
        val first = month.atDay(1).atStartOfDay(zone).toEpochSecond()
        val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toEpochSecond()
        return first until end
    }

    fun report(entries: List<MemoJournalEntry>, month: YearMonth, zone: ZoneId): MemoJournalMonthReport {
        val window = window(month, zone)
        val rows = entries
            .filter { it.minedHeight != null }
            // A transaction listed more than once counts once, by the copy in the highest block (then
            // the latest time), so the file does not depend on the order of the listing and a
            // transaction is in one month only
            .groupBy { it.txId }.values.map { copies -> copies.maxWith(COPY_ORDER) }
            .filter { it.timestamp in window }
            .sortedWith(compareBy<MemoJournalEntry> { it.timestamp }.thenBy { it.txId })
        val (incoming, outgoing) = rows.partition { it.incoming }
        return MemoJournalMonthReport(month, rows, incoming.sumOf { it.amount }, outgoing.sumOf { it.amount })
    }

    /**
     * The report as CSV, as MemoJournalCsv writes it: one record per transaction, then the totals.
     * [orders], the cashier book of a shop wallet, adds the tenge columns; null (no book) leaves them out.
     */
    fun csv(report: MemoJournalMonthReport, zone: ZoneId, orders: List<ShopOrder>? = null): String = buildString {
        val month = report.month.toString()
        val rates = orders?.let { MemoJournalMonthKzt.rates(report.rows, it) }
        // with a book every record has the two tenge columns; the totals leave them empty
        val blank = if (rates == null) emptyList() else listOf("", "")
        appendRecord(HEADER + if (rates == null) emptyList() else MemoJournalMonthKzt.HEADER)
        report.rows.forEach { entry ->
            val date = OffsetDateTime.ofInstant(Instant.ofEpochSecond(entry.timestamp), zone).format(DATE)
            val kzt = rates?.let { MemoJournalMonthKzt.columns(entry, it) }.orEmpty()
            appendRecord(listOf(month, date, entry.txId, if (entry.incoming) "in" else "out", zec(entry.amount)) + kzt)
        }
        appendRecord(listOf(month, "", "", "total_in", zec(report.incoming)) + blank)
        appendRecord(listOf(month, "", "", "total_out", zec(report.outgoing)) + blank)
        appendRecord(listOf(month, "", "", "change", zec(report.change)) + blank)
        if (rates != null) {
            val (ratedZec, tenge) = MemoJournalMonthKzt.rated(report.rows, rates)
            appendRecord(
                listOf(month, "", "", MemoJournalMonthKzt.RATED_TOTAL, zec(ratedZec), OrderMemo.plainKzt(tenge), MemoJournalMonthKzt.RATED_NOTE),
            )
        }
    }

    // always with seconds: toString() drops ":00", which would give one column two formats
    private val DATE: DateTimeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME

    /**
     * The month as shown and read aloud: its name and year in [locale], by [pattern] (the phone's
     * best year-month pattern for that language; "LLLL yyyy" when none is given, or when the
     * phone's pattern has a letter java.time does not know).
     */
    fun label(month: YearMonth, locale: Locale, pattern: String = LABEL_PATTERN): String {
        val formatter = try {
            DateTimeFormatter.ofPattern(pattern, locale)
        } catch (_: IllegalArgumentException) {
            DateTimeFormatter.ofPattern(LABEL_PATTERN, locale)
        }
        return month.format(formatter)
    }

    private const val LABEL_PATTERN = "LLLL yyyy"

    fun fileName(month: YearMonth) = "memo-journal-month-$month.csv"

    /** The month after [month], but never past [current]: a report of a month to come is empty. */
    fun next(month: YearMonth, current: YearMonth): YearMonth = minOf(month.plusMonths(1), current)

    private fun zec(value: BigDecimal): String =
        if (value.signum() == 0) "0" else value.stripTrailingZeros().toPlainString()

    private fun StringBuilder.appendRecord(fields: List<String>) {
        fields.joinTo(this, separator = ",") { MemoJournalCsv.field(it) }
        append("\r\n")
    }
}
