package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.math.BigDecimal
import java.security.MessageDigest
import java.time.YearMonth
import java.time.ZoneOffset

/**
 * The hash shown under the monthly report line is the one `shasum -a 256` prints for the file a
 * bookkeeper received: the SHA-256 of the exact bytes written, BOM included.
 */
class MonthExportHashTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val almaty = ZoneOffset.ofHours(5)
    private val december = YearMonth.of(2026, 12)

    private fun monthCsv(): String {
        val entry = MemoJournal.entry(
            "a", 4_763_000, 1_796_220_000L, BigDecimal("0.0006524"), listOf("AQ1|dukeni-almaty|CS5ZNJHB|#9 200 KZT"), true,
        )
        return MemoJournalMonth.csv(MemoJournalMonth.report(listOf(entry), december, almaty), almaty)
    }

    // computed here, not with the app's own hash code, so the test does not check the code with itself
    private fun shasum(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun theHashShownIsTheSha256OfTheExactBytesWritten() {
        val (file, sha256) = MemoJournalCsvShare.writeFile(tmp.newFolder("cache"), monthCsv(), MemoJournalMonth.fileName(december))
        val shown = MonthExportHash(december, sha256).forMonth(december)
        assertEquals(shasum(file.readBytes()), shown)
        assertEquals("memo-journal-month-2026-12.csv", file.name)
    }

    @Test
    fun theHashOfAnotherMonthIsNotShownUnderThisOne() {
        val export = MonthExportHash(december, "ab".repeat(32))
        assertNull(export.forMonth(december.minusMonths(1)))
        assertEquals("ab".repeat(32), export.forMonth(december))
    }
}
