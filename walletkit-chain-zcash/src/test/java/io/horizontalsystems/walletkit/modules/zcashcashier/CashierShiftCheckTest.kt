package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashcashier.CashierShiftCheck.Block
import io.horizontalsystems.walletkit.modules.zcashcashier.CashierShiftCheck.Item
import io.horizontalsystems.walletkit.modules.zcashcashier.CashierShiftCheck.Mark
import io.horizontalsystems.walletkit.modules.zcashcashier.CashierShiftCheck.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CashierShiftCheckTest {
    private val blockTime = 1_766_131_200L
    private val block = Block(3_000_000, blockTime)

    private fun clock(now: Long, tip: Long? = block.height + 8, newest: Block? = block, ahead: Boolean = false) =
        CashierShiftCheck.clock(now, newest, tip, ahead)

    @Test
    fun aClockNearTheEstimatedTipTimeIsPlausible() {
        // 8 blocks after the newest one: about 10 minutes later
        assertEquals(Mark.Ok, clock(blockTime + 600))
        assertEquals(Mark.Ok, clock(blockTime + 600 + CashierShiftCheck.CLOCK_SLACK_SECONDS))
        // a block may be dated a little ahead of the real time
        assertEquals(Mark.Ok, clock(blockTime - CashierShiftCheck.CLOCK_SLACK_SECONDS))
    }

    @Test
    fun aClockBehindTheNewestBlockIsWrong() {
        assertEquals(Mark.Bad, clock(blockTime - CashierShiftCheck.CLOCK_SLACK_SECONDS - 1))
        // a phone whose date was set back a year
        assertEquals(Mark.Bad, clock(blockTime - 365 * 24 * 3600L, tip = null))
    }

    @Test
    fun aClockFarPastTheEstimatedTipIsWrong() {
        // 10 minutes since the newest block, plus the slack and a tenth of those 10 minutes
        assertEquals(Mark.Ok, clock(blockTime + 600 + CashierShiftCheck.CLOCK_SLACK_SECONDS + 60))
        assertEquals(Mark.Bad, clock(blockTime + 600 + CashierShiftCheck.CLOCK_SLACK_SECONDS + 61))
        // the newest transaction is a month old: the estimate may miss by more, but not by a year
        val month = 30 * 24 * 3600L
        val tip = block.height + month / CashierShiftCheck.BLOCK_SECONDS
        assertEquals(Mark.Ok, clock(blockTime + month + 3 * 3600, tip = tip))
        assertEquals(Mark.Bad, clock(blockTime + month + 365 * 24 * 3600L, tip = tip))
    }

    @Test
    fun aTipBelowTheNewestBlockCountsAsNoTimeSinceIt() {
        // the tip the wallet last heard of is older than its newest transaction (a reorg, a stale
        // server): a negative gap must not pull the bar in and call a right clock wrong
        assertEquals(Mark.Ok, clock(blockTime + 600, tip = block.height - 50))
        assertEquals(Mark.Bad, clock(blockTime + CashierShiftCheck.CLOCK_SLACK_SECONDS + 1, tip = block.height - 50))
        assertFalse(CashierShiftCheck.clockOff(blockTime + 300, block, block.height - 50, synced = true))
    }

    @Test
    fun withoutABlockTimeOrATipTheClockIsNotKnownUnlessSeenWrong() {
        assertEquals(Mark.Unknown, clock(blockTime, newest = null))
        assertEquals(Mark.Unknown, clock(blockTime, newest = Block(5, 0)))
        assertEquals(Mark.Unknown, clock(blockTime + 600, tip = null))
        // the ledger already showed the date far past the newest order
        assertEquals(Mark.Bad, clock(blockTime, newest = null, ahead = true))
        assertEquals(Mark.Bad, clock(blockTime + 600, ahead = true))
    }

    @Test
    fun thePriceIsFreshForFourMinutesAndNotDatedAhead() {
        val now = blockTime
        assertTrue(CashierShiftCheck.priceFresh(now - CashierRate.MAX_AGE_SECONDS, now))
        assertFalse(CashierShiftCheck.priceFresh(now - CashierRate.MAX_AGE_SECONDS - 1, now))
        assertTrue(CashierShiftCheck.priceFresh(now + CashierRate.MAX_CLOCK_SKEW_SECONDS, now))
        assertFalse(CashierShiftCheck.priceFresh(now + CashierRate.MAX_CLOCK_SKEW_SECONDS + 1, now))
        assertFalse(CashierShiftCheck.priceFresh(null, now))
    }

    @Test
    fun theVoiceIsReadyOnlyWithALanguage() {
        assertEquals(Mark.Ok, CashierShiftCheck.voice(SpeakerState.Ready(VoiceLanguage.Kk)))
        assertEquals(Mark.Bad, CashierShiftCheck.voice(SpeakerState.Ready(null)))
        assertEquals(Mark.Unknown, CashierShiftCheck.voice(SpeakerState.Starting))
        assertEquals(Mark.Unknown, CashierShiftCheck.voice(null))
    }

    @Test
    fun theRowsComeInOrderWithTheirMarks() {
        val now = blockTime + 600
        val good = CashierShiftCheck.Input(now, block, block.height + 8, false, true, now - 30, SpeakerState.Ready(VoiceLanguage.Ru), true)
        assertEquals(
            listOf(Row(Item.Clock, Mark.Ok), Row(Item.TengeRate, Mark.Ok), Row(Item.Price, Mark.Ok), Row(Item.Voice, Mark.Ok), Row(Item.Synced, Mark.Ok)),
            CashierShiftCheck.rows(good),
        )
        val bad = CashierShiftCheck.Input(now, block, null, true, false, now - 3600, SpeakerState.Ready(null), false)
        assertEquals(List(5) { Mark.Bad }, CashierShiftCheck.rows(bad).map { it.mark })
    }

    @Test
    fun theRowsAreGreyWhatIsNotKnownYetOrSwitchedOff() {
        // a fresh wallet with no transaction yet, the voice switch off: grey, not red
        val now = blockTime
        val input = CashierShiftCheck.Input(now, null, block.height, false, true, now - 30, null, true)
        assertEquals(
            listOf(Row(Item.Clock, Mark.Unknown), Row(Item.TengeRate, Mark.Ok), Row(Item.Price, Mark.Ok), Row(Item.Voice, Mark.Unknown), Row(Item.Synced, Mark.Ok)),
            CashierShiftCheck.rows(input),
        )
    }

    @Test
    fun aClockOffByMoreThanTenMinutesAgainstARecentBlockIsWarnedAbout() {
        // the newest block is 4 blocks (5 minutes) below the tip: the tip is about 5 minutes after it
        val tip = block.height + 4
        val expected = blockTime + 4 * CashierShiftCheck.BLOCK_SECONDS
        val slack = CashierShiftCheck.CLOCK_OFF_SECONDS + 4 * CashierShiftCheck.BLOCK_SECONDS / CashierShiftCheck.CLOCK_SLACK_SHARE
        fun off(now: Long, synced: Boolean = true, tipHeight: Long? = tip) = CashierShiftCheck.clockOff(now, block, tipHeight, synced)
        assertFalse(off(expected))
        assertFalse(off(expected + slack))
        // the phone's clock set 11 minutes ahead, or 11 minutes behind the block
        assertTrue(off(expected + slack + 1))
        assertTrue(off(expected + 11 * 60 + 30))
        assertTrue(off(blockTime - 11 * 60))
        assertFalse(off(blockTime - 9 * 60))
        // the 2-hour check alone calls such a clock plausible; the clock row is red with the warning
        assertEquals(Mark.Ok, clock(expected + 11 * 60 + 30, tip = tip))
        val input = CashierShiftCheck.Input(expected + 11 * 60 + 30, block, tip, false, true, expected, null, true)
        assertEquals(Mark.Bad, CashierShiftCheck.rows(input).first { it.item == Item.Clock }.mark)
    }

    @Test
    fun theTenMinuteCheckJudgesOnlyARecentBlockOfASyncedWallet() {
        val shifted = blockTime + 3600
        // not synced, the tip unknown, or the newest block more than 12 blocks below the tip: no warning
        assertFalse(CashierShiftCheck.clockOff(shifted, block, block.height + 4, synced = false))
        assertFalse(CashierShiftCheck.clockOff(shifted, block, null, synced = true))
        assertFalse(CashierShiftCheck.clockOff(shifted + 1000, block, block.height + CashierShiftCheck.RECENT_BLOCKS + 1, synced = true))
        assertTrue(CashierShiftCheck.clockOff(shifted, block, block.height + CashierShiftCheck.RECENT_BLOCKS, synced = true))
        // no block time at all: nothing to compare with
        assertFalse(CashierShiftCheck.clockOff(shifted, null, block.height, synced = true))
        assertFalse(CashierShiftCheck.clockOff(shifted, Block(block.height, 0), block.height, synced = true))
        // a clock before any block it holds is off, however old that block
        assertTrue(CashierShiftCheck.clockOff(blockTime - 3600, block, block.height + 10_000, synced = false))
    }

    @Test
    fun aWalletTooFarBehindTheNetworkIsNotSyncedWhateverItSays() {
        assertTrue(CashierShiftCheck.synced(true, CashierSyncLag.of(3_000_000, 3_000_000)))
        assertTrue(CashierShiftCheck.synced(true, CashierSyncLag.of(2_999_989, 3_000_000)))
        assertFalse(CashierShiftCheck.synced(true, CashierSyncLag.of(2_999_988, 3_000_000)))
        assertFalse(CashierShiftCheck.synced(true, CashierSyncLag.of(null, 3_000_000)))
        assertFalse(CashierShiftCheck.synced(false, CashierSyncLag.of(3_000_000, 3_000_000)))
    }
}
