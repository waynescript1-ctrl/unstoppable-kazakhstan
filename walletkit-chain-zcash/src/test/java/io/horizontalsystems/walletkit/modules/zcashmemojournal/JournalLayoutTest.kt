package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class JournalLayoutTest {

    private fun entry(id: String, vararg memos: String, incoming: Boolean = true, height: Long? = 100, time: Long = 1_700_000_000) =
        MemoJournal.entry(id, height, time, BigDecimal.ONE, memos.toList(), incoming)

    private val all = listOf(
        entry("d1", "AQ1|baspana-almaty|7KQ2M9XD|for the shelter"),
        entry("s1", "AQ1|baspana-almaty|OUT|P1|receipt 12", incoming = false),
        entry("p1", "thanks"),
    )

    private fun state(
        rows: List<MemoJournalEntry> = all,
        allCount: Int = all.size,
        campaign: String? = null,
        hash: String? = null,
        query: String = "",
    ) = ZcashMemoJournalUiState(
        rows = rows,
        totals = MemoJournal.totals(rows),
        campaigns = MemoJournal.campaignTotals(rows),
        allCount = allCount,
        tipHeight = 110,
        query = query,
        kind = MemoJournalKind.All,
        exportSha256 = hash,
        campaign = campaign,
    )

    @Test
    fun rowsWithACampaignShowTheCampaignBlock() {
        assertEquals(JournalLayout.Body.Rows(showsCampaigns = true), JournalLayout.of(state()).body)
        val plain = listOf(all[2])
        assertEquals(JournalLayout.Body.Rows(showsCampaigns = false), JournalLayout.of(state(rows = plain)).body)
    }

    @Test
    fun aDonorCodeWithAWrongCheckSymbolShowsTheHint() {
        assertTrue(JournalLayout.of(state(rows = emptyList(), query = "7KQ2-M9XD-Z")).checkSymbolHint)
        assertFalse(JournalLayout.of(state(rows = all.take(1), query = "7KQ2-M9XD-F")).checkSymbolHint)
        assertFalse(JournalLayout.of(state(rows = all.take(1), query = "shelter")).checkSymbolHint)
        assertFalse(JournalLayout.of(state()).checkSymbolHint)
    }

    @Test
    fun anEmptyWalletAndAnEmptyFilterSayDifferentThings() {
        assertEquals(JournalLayout.Body.NothingYet, JournalLayout.of(state(rows = emptyList(), allCount = 0)).body)
        assertEquals(JournalLayout.Body.NothingMatches, JournalLayout.of(state(rows = emptyList())).body)
    }

    @Test
    fun theCampaignChipStaysWhenNothingMatches() {
        val narrowed = MemoJournal.filter(all, "", MemoJournalKind.Votes, campaign = "baspana-almaty")
        val layout = JournalLayout.of(state(rows = narrowed, campaign = "baspana-almaty"))
        assertEquals("baspana-almaty", layout.campaignChip)
        assertEquals(JournalLayout.Body.NothingMatches, layout.body)
        assertNull(JournalLayout.of(state()).campaignChip)
    }

    @Test
    fun sentTotalsAppearOnceTheFundHasSpent() {
        assertTrue(JournalLayout.of(state()).showsSentTotals)
        assertFalse(JournalLayout.of(state(rows = listOf(all[0]))).showsSentTotals)
    }

    @Test
    fun exportHashAppearsAfterAnExport() {
        assertNull(JournalLayout.of(state()).exportHash)
        assertEquals("f1a8", JournalLayout.of(state(hash = "f1a8")).exportHash)
    }

    @Test
    fun entryLines() {
        assertEquals(EntryLine(incoming = true, confirmations = 11, showsDate = true, showsNoMemo = false), EntryLine.of(all[0], 110))
        val pending = entry("u", incoming = false, height = null, time = 0)
        assertEquals(EntryLine(incoming = false, confirmations = null, showsDate = false, showsNoMemo = true), EntryLine.of(pending, 110))
        // a known height and an unknown tip: mined, with no confirmations counted yet
        assertEquals(0, EntryLine.of(all[0], null).confirmations)
    }

    @Test
    fun memoLinesOfEveryKind() {
        val vote = "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|no|0.7NS9NANXQWWV3HWA"
        val digest = "fa5facd07f7b43058606b6460ff411d6412cd1f0e34f0164809960926e4dd419"
        assertEquals(
            MemoLine(MemoBadge.Donation, "baspana-almaty · 7KQ2M9XD", "for the shelter", null, false),
            MemoLine.of(all[0].memos.single()),
        )
        assertEquals(
            MemoLine(MemoBadge.Spend, "baspana-almaty · P1", "receipt 12", null, false),
            MemoLine.of(all[1].memos.single()),
        )
        assertEquals(
            MemoLine(MemoBadge.Spend, "a", "invoice", null, false),
            MemoLine.of(MemoDirection.read("AQ1|a|OUT|invoice", incoming = false)),
        )
        assertEquals(
            MemoLine(MemoBadge.Vote, "baspana-almaty · P1 · 05VA0QHP", null, false, false),
            MemoLine.of(MemoDirection.read(vote, incoming = true)),
        )
        assertEquals(
            MemoLine(MemoBadge.Anchor, "a · P1", digest, null, false),
            MemoLine.of(MemoDirection.read("AQ1|a|PROP|P1|$digest", incoming = false)),
        )
        assertEquals(MemoLine(null, null, "thanks", null, false), MemoLine.of(all[2].memos.single()))
        assertNull(MemoLine.of(JournalMemo("", FundMemo.Empty)))
    }

    @Test
    fun aMisdirectedFundMemoIsPlainTextMarkedNotCounted() {
        val line = MemoLine.of(MemoDirection.read("AQ1|baspana-almaty|OUT|P1|forged", incoming = true))
        assertEquals(MemoLine(null, null, "AQ1|baspana-almaty|OUT|P1|forged", null, true), line)
    }
}
