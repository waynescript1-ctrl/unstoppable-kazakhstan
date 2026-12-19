package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * docs/CASHIER.md#z-report: the Z-report's share text is its checksum line, then how many records
 * the file holds, so the accountant sees at once whether a file arrived whole.
 */
class CashierZReportShareTextTest {
    private val rate = BigDecimal("250000")
    private val paid = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), rate, BigDecimal("0.02"), ISSUED, ISSUED + 900)
    // a product name with a line break: the file then has more lines than records
    private val waiting = ShopOrder(2, SHOP, "05VA0QHP", BigDecimal("100"), rate, BigDecimal("0.0004"), ISSUED + 10, ISSUED + 910, item = "Шұбат\n1 л")
    private val entries = listOf(
        MemoJournal.entry("tx1", 100, ISSUED + 30, BigDecimal("0.02"), listOf(paid.memo)),
        MemoJournal.entry("tx2", null, 0, BigDecimal("0.5"), listOf("hello")),
    )
    private val book = CashierMatch.book(listOf(paid, waiting), entries, SHOP, ISSUED + 60, ISSUED)
    private val sha256 = "ab".repeat(32)

    // RFC 4180 records after the header: a CRLF inside quotes does not end one
    private fun records(csv: String): Int {
        var quoted = false
        var count = 0
        csv.forEachIndexed { i, c ->
            if (c == '"') quoted = !quoted
            val endsRecord = c == '\n' && i > 0 && csv[i - 1] == '\r'
            if (!quoted && endsRecord) count++
        }
        return count - 1
    }

    @Test
    fun theShareTextIsTheChecksumLineThenTheRecordCount() {
        assertEquals(
            "$sha256  z-report-dukeni-almaty-2025-12-17.csv\nrecords: 3 (orders: 2, unmatched: 1)",
            MemoJournalExport.shareText(sha256, "z-report-dukeni-almaty-2025-12-17.csv", CashierZReport.recordsLine(book)),
        )
    }

    @Test
    fun theCountIsOfRecordsAsTheFileHoldsThemNotOfLines() {
        val csv = CashierZReport.build(book)
        // header and records as lines: the product name's line break makes one more
        assertTrue(csv.lines().count { it.isNotEmpty() } - 1 > records(csv))
        assertEquals("records: ${records(csv)} (orders: 2, unmatched: 1)", CashierZReport.recordsLine(book))
    }

    @Test
    fun withoutALineTheShareTextIsTheChecksumLineAlone() {
        // the memo journal's own exports keep their share text
        assertEquals(MemoJournalExport.checksumLine(sha256, "memo-journal-2025-12-17.csv"), MemoJournalExport.shareText(sha256, "memo-journal-2025-12-17.csv", null))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
    }
}
