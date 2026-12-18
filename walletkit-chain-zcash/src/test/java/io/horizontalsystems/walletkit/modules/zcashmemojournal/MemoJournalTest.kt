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
}
