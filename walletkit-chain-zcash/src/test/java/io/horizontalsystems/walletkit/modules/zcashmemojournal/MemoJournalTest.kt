package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class MemoJournalTest {

    private fun entry(id: String, amount: String, vararg memos: String, height: Long? = 100) =
        MemoJournal.entry(id, height, 1_700_000_000, BigDecimal(amount), memos.toList())

    private val entries = listOf(
        entry("aa11", "0.5", "AQ1|asar|7KQ2M9XD|hello"),
        entry("bb22", "1.25", "AQ1|asar|05VA0QHP|", "second memo"),
        entry("cc33", "0.01"),
        entry("dd44", "2", "� broken", height = null),
    )

    @Test
    fun emptyMemosTakeNoRow() {
        assertTrue(entries[2].memos.isEmpty())
        assertEquals(2, entries[1].memos.size)
    }

    @Test
    fun blankQueryKeepsEverything() {
        assertEquals(entries, MemoJournal.filter(entries, "  "))
    }

    @Test
    fun searchFindsDonorCodeInAnyCaseAndInSecondMemo() {
        assertEquals(listOf("aa11"), MemoJournal.filter(entries, "7kq2m9xd").map { it.txId })
        assertEquals(listOf("bb22"), MemoJournal.filter(entries, "second").map { it.txId })
        assertEquals(listOf("cc33"), MemoJournal.filter(entries, "CC3").map { it.txId })
    }

    @Test
    fun totalsCoverVisibleRowsOnly() {
        val all = MemoJournal.totals(entries)
        assertEquals(4, all.count)
        assertEquals(0, BigDecimal("3.76").compareTo(all.sum))
        val shown = MemoJournal.totals(MemoJournal.filter(entries, "asar"))
        assertEquals(2, shown.count)
        assertEquals(0, BigDecimal("1.75").compareTo(shown.sum))
        assertEquals(0, MemoJournal.totals(emptyList()).count)
    }

    @Test
    fun confirmations() {
        assertEquals(11, entries[0].confirmations(110))
        assertEquals(0, entries[3].confirmations(110))
        assertEquals(0, entries[0].confirmations(null))
        assertEquals(0, entries[0].confirmations(50))
    }

    @Test
    fun limit_keepsTheNewestEntries() {
        val entries = (1..MemoJournal.MAX_ENTRIES + 5).map {
            MemoJournal.entry("tx$it", it.toLong(), it.toLong(), java.math.BigDecimal.ONE, listOf("m$it"))
        }
        val limited = MemoJournal.limit(entries)
        assertEquals(MemoJournal.MAX_ENTRIES, limited.size)
        assertEquals("tx1", limited.first().txId)
    }

    private val voteMemo = "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA"

    private val mixed = listOf(
        entry("don1", "1", "AQ1|baspana-almaty|7KQ2M9XD|for the shelter"),
        entry("vot1", "0.0001", voteMemo),
        entry("both", "0.5", "AQ1|auyl-mektep|05VA0QHP|books", voteMemo),
        entry("spnd", "0.2", "AQ1|auyl-mektep|OUT|invoice 118"),
        entry("plan", "0.3", "Thanks for lunch"),
        entry("none", "0.4"),
    )

    @Test
    fun kindAllKeepsEverything() {
        assertEquals(mixed, MemoJournal.filter(mixed, "", MemoJournalKind.All))
    }

    @Test
    fun kindDonationsKeepsEntriesWithAnyDonationMemo() {
        assertEquals(listOf("don1", "both"), MemoJournal.filter(mixed, "", MemoJournalKind.Donations).map { it.txId })
    }

    @Test
    fun kindVotesKeepsEntriesWithAnyVoteMemo() {
        assertEquals(listOf("vot1", "both"), MemoJournal.filter(mixed, "", MemoJournalKind.Votes).map { it.txId })
    }

    @Test
    fun kindAndQueryAreCombined() {
        assertEquals(listOf("both"), MemoJournal.filter(mixed, "books", MemoJournalKind.Votes).map { it.txId })
        assertEquals(emptyList<String>(), MemoJournal.filter(mixed, "lunch", MemoJournalKind.Donations).map { it.txId })
        assertEquals(listOf("plan"), MemoJournal.filter(mixed, "lunch", MemoJournalKind.All).map { it.txId })
    }

    @Test
    fun malformedVoteIsNotAVote() {
        val broken = listOf(entry("bad", "1", "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|maybe|0.7NS9NANXQWWV3HWA"))
        assertTrue(MemoJournal.filter(broken, "", MemoJournalKind.Votes).isEmpty())
        assertTrue(MemoJournal.filter(broken, "", MemoJournalKind.Donations).isEmpty())
    }
}
