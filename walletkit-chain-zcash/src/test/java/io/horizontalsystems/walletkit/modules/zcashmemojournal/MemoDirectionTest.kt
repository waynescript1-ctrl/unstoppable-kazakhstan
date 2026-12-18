package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class MemoDirectionTest {
    private val donation = "AQ1|baspana-almaty|7KQ2M9XD|for the shelter"
    private val vote = "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA"
    private val spend = "AQ1|baspana-almaty|OUT|P1|receipt 12, dog food 10 kg"
    private val anchor = "AQ1|baspana-almaty|PROP|P1|fa5facd07f7b43058606b6460ff411d6412cd1f0e34f0164809960926e4dd419"

    @Test
    fun donationsAndVotesCountOnIncomingRowsOnly() {
        listOf(donation, vote).map(FundMemo::parse).forEach {
            assertTrue(MemoDirection.countsOn(it, incoming = true))
            assertFalse(MemoDirection.countsOn(it, incoming = false))
        }
    }

    @Test
    fun spendsAndAnchorsCountOnOutgoingRowsOnly() {
        listOf(spend, anchor).map(FundMemo::parse).forEach {
            assertTrue(MemoDirection.countsOn(it, incoming = false))
            assertFalse(MemoDirection.countsOn(it, incoming = true))
        }
    }

    @Test
    fun plainTextShowsOnBothDirections() {
        assertTrue(MemoDirection.countsOn(FundMemo.Plain("hi"), incoming = true))
        assertTrue(MemoDirection.countsOn(FundMemo.Plain("hi"), incoming = false))
        assertFalse(MemoDirection.read("hi", incoming = false).misdirected)
    }

    @Test
    fun countedMemoKeepsItsReading() {
        assertEquals(JournalMemo(donation, FundMemo.parse(donation)), MemoDirection.read(donation, incoming = true))
        assertEquals(JournalMemo(spend, FundMemo.parse(spend)), MemoDirection.read(spend, incoming = false))
    }

    @Test
    fun forgedIncomingSpendIsPlainAndMarked() {
        val memo = MemoDirection.read(spend, incoming = true)
        assertEquals(FundMemo.Plain(spend), memo.parsed)
        assertTrue(memo.misdirected)
        assertEquals(spend, memo.text)
    }

    @Test
    fun forgedIncomingAnchorIsPlainAndMarked() {
        val memo = MemoDirection.read(anchor, incoming = true)
        assertTrue(memo.parsed is FundMemo.Plain)
        assertTrue(memo.misdirected)
    }

    @Test
    fun outgoingDonationAndVoteArePlainAndMarked() {
        listOf(donation, vote).forEach {
            val memo = MemoDirection.read(it, incoming = false)
            assertTrue(memo.parsed is FundMemo.Plain)
            assertTrue(memo.misdirected)
        }
    }

    @Test
    fun misdirectedTextIsCleanedForDisplay() {
        val memo = MemoDirection.read("AQ1|a|OUT|line\u0007  one", incoming = true)
        assertEquals(FundMemo.Plain("AQ1|a|OUT|line one"), memo.parsed)
    }

    @Test
    fun journalEntriesApplyTheRule() {
        val incoming = MemoJournal.entry("in", 1, 1, BigDecimal.ONE, listOf(donation, spend))
        assertTrue(incoming.incoming)
        assertTrue(incoming.memos[0].parsed is FundMemo.Donation)
        assertTrue(incoming.memos[1].misdirected)

        val outgoing = MemoJournal.entry("out", 1, 1, BigDecimal.ONE, listOf(anchor, ""), incoming = false)
        assertFalse(outgoing.incoming)
        assertEquals(1, outgoing.memos.size)
        assertTrue(outgoing.memos[0].parsed is FundMemo.Anchor)
    }

    @Test
    fun amountOfARow() {
        val net = BigDecimal("1.0001")
        val fee = BigDecimal("0.0001")
        assertEquals(net, MemoDirection.amount(incoming = true, toSelf = false, netValue = net, fee = null))
        assertEquals(net, MemoDirection.amount(incoming = false, toSelf = false, netValue = net, fee = fee))
        assertEquals(fee, MemoDirection.amount(incoming = false, toSelf = true, netValue = net, fee = fee))
        assertEquals(BigDecimal.ZERO, MemoDirection.amount(incoming = false, toSelf = true, netValue = net, fee = null))
    }
}
