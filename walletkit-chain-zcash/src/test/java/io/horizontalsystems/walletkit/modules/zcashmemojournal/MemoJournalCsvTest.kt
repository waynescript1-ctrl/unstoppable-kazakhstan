package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class MemoJournalCsvTest {

    private fun entry(id: String, amount: String, vararg memos: String, timestamp: Long = 1_700_000_000, incoming: Boolean = true) =
        MemoJournal.entry(id, 100, timestamp, BigDecimal(amount), memos.toList(), incoming)

    @Test
    fun headerComesFirstAndLinesEndInCrLf() {
        val csv = MemoJournalCsv.build(emptyList())
        assertEquals("txid,date,direction,amount_zec,type,campaign,donor_code,memo\r\n", csv)
    }

    @Test
    fun donationRecord() {
        val csv = MemoJournalCsv.build(listOf(entry("aa11", "0.50000000", "AQ1|baspana-almaty|7kq2-m9xd|for the shelter")))
        assertEquals(
            "txid,date,direction,amount_zec,type,campaign,donor_code,memo\r\n" +
                "aa11,2023-11-14T22:13:20Z,in,0.5,donation,baspana-almaty,7KQ2M9XD,AQ1|baspana-almaty|7kq2-m9xd|for the shelter\r\n",
            csv
        )
    }

    @Test
    fun theExportIsTheSameFileWhateverThePhonesLanguage() {
        // its hash is what two auditors compare: a decimal comma, other digits or a dotless i would change it
        val entries = listOf(
            entry("aa11", "1234.5", "AQ1|BASPANA-ALMATY|7kq2-m9xd|for the shelter"),
            entry("bb22", "0.00000001", "AQ1|auyl-mektep|OUT|invoice 118", incoming = false),
        )
        val expected = MemoJournalCsv.build(entries)
        val default = Locale.getDefault()
        try {
            for (language in listOf("ru", "kk", "de", "ar", "tr")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                assertEquals(language, expected, MemoJournalCsv.build(entries))
            }
        } finally {
            Locale.setDefault(default)
        }
        assertTrue(expected.contains(",1234.5,donation,baspana-almaty,7KQ2M9XD,"))
    }

    @Test
    fun typeOfEachMemoKind() {
        fun type(vararg memos: String) = MemoJournalCsv.record(entry("t", "1", *memos))[4]
        fun outType(memo: String) = MemoJournalCsv.record(entry("t", "1", memo, incoming = false))[4]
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
        assertEquals("baspana-almaty", record[5])
        assertEquals("05VA0QHP", record[6])
        assertEquals("0.0001", record[3])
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
        assertEquals("AQ1|auyl-mektep|05VA0QHP|Мысықтарға сәлем", record[7])
    }

    @Test
    fun formulaLikeMemoIsNeutralized() {
        assertEquals("'=HYPERLINK(\"x\")", MemoJournalCsv.record(entry("f", "1", "=HYPERLINK(\"x\")"))[7])
        assertEquals("'+1", MemoJournalCsv.record(entry("f", "1", "+1"))[7])
        assertEquals("'@cmd", MemoJournalCsv.record(entry("f", "1", "@cmd"))[7])
        assertEquals("'-2", MemoJournalCsv.record(entry("f", "1", "-2"))[7])
    }

    @Test
    fun unknownTimeAndWholeAmounts() {
        val record = MemoJournalCsv.record(entry("u", "2.000", timestamp = 0))
        assertEquals("", record[1])
        assertEquals("2", record[3])
        assertEquals("", record[5])
        assertEquals("", record[6])
        assertEquals("", record[7])
    }

    @Test
    fun outgoingRowsAndMisdirectedMemos() {
        val spend = MemoJournalCsv.record(entry("s", "0.4001", "AQ1|baspana-almaty|OUT|P1|receipt 12", incoming = false))
        assertEquals(listOf("out", "0.4001", "spend", "baspana-almaty", ""), spend.subList(2, 7))
        val forged = MemoJournalCsv.record(entry("f", "0.001", "AQ1|baspana-almaty|OUT|P1|forged"))
        assertEquals(listOf("in", "0.001", "other", "", ""), forged.subList(2, 7))
        assertEquals("AQ1|baspana-almaty|OUT|P1|forged", forged[7])
    }

    @Test
    fun severalCampaignsShareTheCampaignColumn() {
        val vote = "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA"
        val record = MemoJournalCsv.record(entry("t", "1", "AQ1|auyl-mektep|05VA0QHP|books", vote, "AQ1|auyl-mektep|7KQ2M9XD|"))
        assertEquals("auyl-mektep;baspana-almaty", record[5])
        // a semicolon needs no quoting in RFC 4180 with a comma separator
        assertEquals("auyl-mektep;baspana-almaty", MemoJournalCsv.field(record[5]))
        // a misdirected spend names no campaign
        assertEquals("asar", MemoJournalCsv.record(entry("t", "1", "AQ1|asar|7KQ2M9XD|", "AQ1|zeta|OUT|x"))[5])
        assertEquals("", MemoJournalCsv.record(entry("t", "1", "hello"))[5])
    }
}
