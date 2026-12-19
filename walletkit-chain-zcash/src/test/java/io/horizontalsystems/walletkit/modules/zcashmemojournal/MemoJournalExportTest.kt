package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class MemoJournalExportTest {

    private val header = "txid,date,direction,amount_zec,type,campaign,donor_code,memo\r\n"

    @Test
    fun fileStartsWithTheUtf8Bom() {
        val bytes = MemoJournalExport.bytes("")
        assertArrayEquals(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()), bytes)
    }

    @Test
    fun hashOfTheBomAlone() {
        // sha256 of EF BB BF, as python's hashlib computes it
        assertEquals(
            "f1945cd6c19e56b3c1c78943ef5ec18116907a4ca1efc40a57d48ab1db7adfc5",
            MemoJournalExport.sha256(MemoJournalExport.bytes(""))
        )
    }

    @Test
    fun hashOfAnEmptyJournalExport() {
        val csv = MemoJournalCsv.build(emptyList())
        assertEquals(header, csv)
        assertEquals(
            "f6a0f70b95d735bafb38363ea872371c9afec9ac9b3bdfb698ffb1a7af047908",
            MemoJournalExport.sha256(MemoJournalExport.bytes(csv))
        )
    }

    @Test
    fun hashCoversKazakhTextAsUtf8() {
        val entry = MemoJournal.entry("k", 100, 1_700_000_000, BigDecimal.ONE, listOf("AQ1|auyl-mektep|05VA0QHP|Мысықтарға сәлем"))
        val csv = MemoJournalCsv.build(listOf(entry))
        assertEquals(
            "77c7667fe31273a55de0ef51003822fae82a7e3bdb7ab3bea6e53c812937e389",
            MemoJournalExport.sha256(MemoJournalExport.bytes(csv))
        )
    }

    @Test
    fun sameRowsGiveTheSameHashAndOneChangedByteAnother() {
        fun hash(memo: String) = MemoJournalExport.sha256(
            MemoJournalExport.bytes(MemoJournalCsv.build(listOf(MemoJournal.entry("t", 1, 1, BigDecimal("0.5"), listOf(memo)))))
        )
        assertEquals(hash("AQ1|asar|7KQ2M9XD|"), hash("AQ1|asar|7KQ2M9XD|"))
        assertNotEquals(hash("AQ1|asar|7KQ2M9XD|"), hash("AQ1|asar|7KQ2M9XE|"))
    }

    @Test
    fun shortHashKeepsBothEnds() {
        val hex = "f6a0f70b95d735bafb38363ea872371c9afec9ac9b3bdfb698ffb1a7af047908"
        assertEquals("f6a0f70b…af047908", MemoJournalExport.shortHash(hex))
        assertEquals("abc", MemoJournalExport.shortHash("abc"))
    }

    @Test
    fun checksumLineIsWhatSha256sumChecks() {
        assertEquals(
            "f6a0f70b95d735bafb38363ea872371c9afec9ac9b3bdfb698ffb1a7af047908  memo-journal-2026-12-19.csv",
            MemoJournalExport.checksumLine(
                "f6a0f70b95d735bafb38363ea872371c9afec9ac9b3bdfb698ffb1a7af047908",
                MemoJournalExport.fileName(LocalDate.of(2026, 12, 19)),
            )
        )
    }

    @Test
    fun shortHashLeavesSixteenDigitsWholeAndShortensSeventeen() {
        assertEquals("0123456789abcdef", MemoJournalExport.shortHash("0123456789abcdef"))
        assertEquals("01234567…9abcdef0", MemoJournalExport.shortHash("0123456789abcdef0"))
    }
}
