package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * The journal CSV and a memo anyone can send (OWASP CSV injection): a memo cell that a spreadsheet
 * would read as a formula gets a `'` in front, and the `'` stays inside the cell however the cell
 * is quoted. The other columns are written by the wallet and never start a formula.
 */
class MemoJournalCsvInjectionTest {
    private val formulaStarts = setOf('=', '+', '-', '@', '\t', '\r')

    private fun entry(vararg memos: String) =
        MemoJournal.entry("ab12", 100, 1_700_000_000, BigDecimal("0.1"), memos.toList())

    private fun memoCell(vararg memos: String) = MemoJournalCsv.record(entry(*memos))[7]

    private fun line(vararg memos: String) = MemoJournalCsv.build(listOf(entry(*memos))).split("\r\n")[1]

    @Test
    fun aTabOrACarriageReturnInFrontIsNeutralizedToo() {
        assertEquals("'\t=1+1", memoCell("\t=1+1"))
        // the carriage return also makes the cell quoted: the ' is inside the quotes
        assertEquals("'\r=1", memoCell("\r=1"))
        assertTrue(line("\r=1"), line("\r=1").endsWith(",\"'\r=1\""))
    }

    @Test
    fun aFormulaWithACommaOrAQuoteIsNeutralizedThenQuoted() {
        assertTrue(line("=SUM(1,2)").endsWith(",\"'=SUM(1,2)\""))
        assertTrue(line("=HYPERLINK(\"x\")").endsWith(",\"'=HYPERLINK(\"\"x\"\")\""))
    }

    @Test
    fun onlyTheCellsFirstCharacterDecides() {
        assertEquals("1+1", memoCell("1+1"))
        assertEquals("Рахмет =)", memoCell("Рахмет =)"))
        // a second memo starting a formula is inside a cell that starts with the first one
        assertEquals("thanks\n=cmd", memoCell("thanks", "=cmd"))
        assertEquals("'=cmd\nthanks", memoCell("=cmd", "thanks"))
        assertEquals("", MemoJournalCsv.neutralize(""))
    }

    @Test
    fun theWalletsOwnColumnsNeverStartAFormulaWhateverTheMemo() {
        listOf(
            "=cmd", "-1", "@SUM(A1)", "AQ1|-bad|7KQ2M9XD|x", "AQ1|fund|=7KQ2M9X|x",
            "AQ1|fund|7KQ2M9XD|=cmd", "AQ1|fund|VOTE|P1|7KQ2M9XD|yes|0.7NS9NANXQWWV3HWA",
        ).forEach { memo ->
            MemoJournalCsv.record(entry(memo)).take(7).forEach { cell ->
                assertTrue("$memo: $cell", cell.isEmpty() || cell[0] !in formulaStarts)
            }
        }
    }
}
