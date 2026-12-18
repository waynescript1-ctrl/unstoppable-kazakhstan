package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class MemoJournalCsvTest {

    private fun entry(id: String, amount: String, vararg memos: String, timestamp: Long = 1_700_000_000, incoming: Boolean = true) =
        MemoJournal.entry(id, 100, timestamp, BigDecimal(amount), memos.toList(), incoming)

    @Test
    fun headerComesFirstAndLinesEndInCrLf() {
        val csv = MemoJournalCsv.build(emptyList())
        assertEquals("txid,date,amount_zec,type,campaign,donor_code,memo\r\n", csv)
    }

    @Test
    fun donationRecord() {
        val csv = MemoJournalCsv.build(listOf(entry("aa11", "0.50000000", "AQ1|baspana-almaty|7kq2-m9xd|for the shelter")))
        assertEquals(
            "txid,date,amount_zec,type,campaign,donor_code,memo\r\n" +
                "aa11,2023-11-14T22:13:20Z,0.5,donation,baspana-almaty,7KQ2M9XD,AQ1|baspana-almaty|7kq2-m9xd|for the shelter\r\n",
            csv
        )
    }

    @Test
    fun typeOfEachMemoKind() {
        fun type(vararg memos: String) = MemoJournalCsv.record(entry("t", "1", *memos))[3]
        fun outType(memo: String) = MemoJournalCsv.record(entry("t", "1", memo, incoming = false))[3]
        assertEquals("vote", type("AQ1|baspana-almaty|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA"))
        assertEquals("spend", outType("AQ1|auyl-mektep|OUT|invoice 118"))
        assertEquals("anchor", outType("AQ1|a|PROP|P1|fa5facd07f7b43058606b6460ff411d6412cd1f0e34f0164809960926e4dd419"))
        assertEquals("text", type("Thanks for lunch"))
        assertEquals("none", type())
        // a fund memo wins over a plain one before it
        assertEquals("donation", type("hello", "AQ1|asar|7KQ2M9XD|"))
    }

    @Test
    fun voteCarriesItsDonorCode() {
        val record = MemoJournalCsv.record(entry("v", "0.0001", "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA"))
        assertEquals("baspana-almaty", record[4])
        assertEquals("05VA0QHP", record[5])
        assertEquals("0.0001", record[2])
    }

    @Test
    fun fieldsWithCommaQuoteOrLineBreakAreQuoted() {
        assertEquals("plain", MemoJournalCsv.field("plain"))
        assertEquals("\"a,b\"", MemoJournalCsv.field("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", MemoJournalCsv.field("say \"hi\""))
        assertEquals("\"line1\nline2\"", MemoJournalCsv.field("line1\nline2"))
        assertEquals("\"cr\r\"", MemoJournalCsv.field("cr\r"))
        assertEquals("", MemoJournalCsv.field(""))
    }

    @Test
    fun severalMemosShareOneQuotedField() {
        val csv = MemoJournalCsv.build(listOf(entry("bb22", "1.25", "AQ1|asar|05VA0QHP|", "second, memo")))
        assertTrue(csv.endsWith(",\"AQ1|asar|05VA0QHP|\nsecond, memo\"\r\n"))
    }

    @Test
    fun kazakhTextIsKeptAsIs() {
        val record = MemoJournalCsv.record(entry("k", "1", "AQ1|auyl-mektep|05VA0QHP|Мысықтарға сәлем"))
        assertEquals("AQ1|auyl-mektep|05VA0QHP|Мысықтарға сәлем", record[6])
    }

    @Test
    fun formulaLikeMemoIsNeutralized() {
        assertEquals("'=HYPERLINK(\"x\")", MemoJournalCsv.record(entry("f", "1", "=HYPERLINK(\"x\")"))[6])
        assertEquals("'+1", MemoJournalCsv.record(entry("f", "1", "+1"))[6])
        assertEquals("'@cmd", MemoJournalCsv.record(entry("f", "1", "@cmd"))[6])
        assertEquals("'-2", MemoJournalCsv.record(entry("f", "1", "-2"))[6])
    }

    @Test
    fun unknownTimeAndWholeAmounts() {
        val record = MemoJournalCsv.record(entry("u", "2.000", timestamp = 0))
        assertEquals("", record[1])
        assertEquals("2", record[2])
        assertEquals("", record[4])
        assertEquals("", record[5])
        assertEquals("", record[6])
    }
}
