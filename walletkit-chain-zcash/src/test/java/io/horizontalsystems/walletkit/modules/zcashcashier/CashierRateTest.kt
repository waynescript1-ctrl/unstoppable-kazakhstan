package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class CashierRateTest {
    private val rate = BigDecimal("250000")

    @Test
    fun aFreshPriceIsUsable() {
        assertEquals(rate, CashierRate.usable(rate, priceTime = NOW - 10, now = NOW))
        assertEquals(rate, CashierRate.usable(rate, priceTime = NOW - CashierRate.MAX_AGE_SECONDS, now = NOW))
    }

    @Test
    fun aPriceThatAgedWhileTheScreenWasOpenIsNotUsable() {
        // fresh when it arrived; no newer price came (the phone went offline): the age is
        // measured when the invoice is issued, not when the price arrived
        assertNull(CashierRate.usable(rate, priceTime = NOW - CashierRate.MAX_AGE_SECONDS - 1, now = NOW))
        assertNull(CashierRate.usable(rate, priceTime = NOW - 3600, now = NOW))
    }

    @Test
    fun noPriceOrNoPositivePriceIsNotUsable() {
        assertNull(CashierRate.usable(null, priceTime = NOW, now = NOW))
        assertNull(CashierRate.usable(BigDecimal.ZERO, priceTime = NOW, now = NOW))
        assertNull(CashierRate.usable(BigDecimal("-1"), priceTime = NOW, now = NOW))
    }

    private companion object {
        const val NOW = 1_766_000_000L
    }
}
