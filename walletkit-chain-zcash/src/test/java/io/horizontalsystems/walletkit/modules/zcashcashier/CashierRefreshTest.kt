package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** docs/CASHIER.md#amounts-and-the-rate: Refresh can be tapped once every 30 seconds. */
class CashierRefreshTest {
    private val last = 1_766_000_000L

    @Test
    fun aRefreshWaitsThirtySecondsAfterTheLastOne() {
        assertTrue(CashierRefresh.allowed(last, 0))
        assertFalse(CashierRefresh.allowed(last, last))
        assertFalse(CashierRefresh.allowed(last + 29, last))
        assertTrue(CashierRefresh.allowed(last + 30, last))
    }

    @Test
    fun aClockSetBackDoesNotLockRefreshUntilItCatchesUp() {
        // the last tap seems to lie in the future: waiting for it could take hours
        assertTrue(CashierRefresh.allowed(last - 3_600, last))
    }
}
