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
}
