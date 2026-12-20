package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Test

class CashierSyncLagTest {
    @Test
    fun inStepOrAFewBlocksBehindMayIssue() {
        assertEquals(CashierSyncLag(0, false), CashierSyncLag.of(3_000_000, 3_000_000))
        assertEquals(CashierSyncLag(3, false), CashierSyncLag.of(2_999_997, 3_000_000))
    }

    @Test
    fun behindByAsManyBlocksAsAnInvoiceHoldsItsRateMayNot() {
        assertEquals(12L, CashierSyncLag.MAX_BLOCKS_BEHIND)
        assertEquals(CashierSyncLag(11, false), CashierSyncLag.of(2_999_989, 3_000_000))
        assertEquals(CashierSyncLag(12, true), CashierSyncLag.of(2_999_988, 3_000_000))
        assertEquals(CashierSyncLag(5_000, true), CashierSyncLag.of(2_995_000, 3_000_000))
    }

    @Test
    fun aWalletPastTheTipItLastHeardOfIsNotBehind() {
        assertEquals(CashierSyncLag(0, false), CashierSyncLag.of(3_000_002, 3_000_000))
    }

    @Test
    fun anUnknownHeightCountsAsTooFarBehind() {
        val unknown = CashierSyncLag(null, true)
        assertEquals(unknown, CashierSyncLag.of(null, 3_000_000))
        assertEquals(unknown, CashierSyncLag.of(3_000_000, null))
        assertEquals(unknown, CashierSyncLag.of(null, null))
        assertEquals(unknown, CashierSyncLag.of(0, 3_000_000))
        assertEquals(unknown, CashierSyncLag.of(3_000_000, -1))
    }
}
