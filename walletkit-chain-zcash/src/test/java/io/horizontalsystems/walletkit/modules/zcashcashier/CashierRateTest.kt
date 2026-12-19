package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class CashierRateTest {
    private val rate = BigDecimal("250000")

    @Test
    fun aFreshPriceIsUsable() {
        assertEquals(rate, CashierRate.usable(rate, priceTime = NOW - 10, now = NOW, tengeRateUsable = true))
        assertEquals(rate, CashierRate.usable(rate, priceTime = NOW - CashierRate.MAX_AGE_SECONDS, now = NOW, tengeRateUsable = true))
    }

    @Test
    fun aPriceThatAgedWhileTheScreenWasOpenIsNotUsable() {
        // fresh when it arrived; no newer price came (the phone went offline): the age is
        // measured when the invoice is issued, not when the price arrived
        assertNull(CashierRate.usable(rate, priceTime = NOW - CashierRate.MAX_AGE_SECONDS - 1, now = NOW, tengeRateUsable = true))
        assertNull(CashierRate.usable(rate, priceTime = NOW - 3600, now = NOW, tengeRateUsable = true))
    }

    @Test
    fun aPriceDatedAheadOfAPhoneWhoseClockIsBehindIsNotTakenAsFresh() {
        // a little skew between the server's clock and the phone's is fine
        assertEquals(rate, CashierRate.usable(rate, priceTime = NOW + CashierRate.MAX_CLOCK_SKEW_SECONDS, now = NOW, tengeRateUsable = true))
        // the phone's clock an hour or a year behind: the price's age cannot be told
        assertNull(CashierRate.usable(rate, priceTime = NOW + CashierRate.MAX_CLOCK_SKEW_SECONDS + 1, now = NOW, tengeRateUsable = true))
        assertNull(CashierRate.usable(rate, priceTime = NOW + 3600, now = NOW, tengeRateUsable = true))
        assertNull(CashierRate.usable(rate, priceTime = NOW + 365 * 86_400L, now = NOW, tengeRateUsable = true))
    }

    @Test
    fun noPriceOrNoPositivePriceIsNotUsable() {
        assertNull(CashierRate.usable(null, priceTime = NOW, now = NOW, tengeRateUsable = true))
        assertNull(CashierRate.usable(BigDecimal.ZERO, priceTime = NOW, now = NOW, tengeRateUsable = true))
        assertNull(CashierRate.usable(BigDecimal("-1"), priceTime = NOW, now = NOW, tengeRateUsable = true))
    }

    @Test
    fun aFreshPriceWithAStaleTengeRateIsNotUsable() {
        // the National Bank rate was loaded more than 3 days ago: no ₸ invoice, however fresh the price
        assertNull(CashierRate.usable(rate, priceTime = NOW, now = NOW, tengeRateUsable = false))
        assertNull(CashierRate.usable(rate, priceTime = NOW - 10, now = NOW, tengeRateUsable = false))
    }

    private companion object {
        const val NOW = 1_766_000_000L
    }
}
