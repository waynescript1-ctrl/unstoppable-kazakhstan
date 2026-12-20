package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashcashier.CashierRateSource.PriceAge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CashierRateSourceTest {
    private val words = CashierRateSource.Words(
        line = { age, date -> "ZEC price: price server, $age; ₸ rate: National Bank of Kazakhstan, $date" },
        justNow = "just now",
        minutes = { "$it min ago" },
        hours = { "$it h ago" },
        ahead = "dated ahead of this phone's clock",
        noPrice = "no price yet",
        noRate = "not loaded",
    )
    private val now = 1_766_131_200L // 19.12.2025 08:00 UTC

    @Test
    fun theAgeIsToldInWholeMinutesThenHours() {
        assertEquals(PriceAge.JustNow, CashierRateSource.priceAge(now, now))
        assertEquals(PriceAge.JustNow, CashierRateSource.priceAge(now - 59, now))
        assertEquals(PriceAge.Minutes(1), CashierRateSource.priceAge(now - 60, now))
        assertEquals(PriceAge.Minutes(4), CashierRateSource.priceAge(now - 299, now))
        assertEquals(PriceAge.Minutes(59), CashierRateSource.priceAge(now - 3599, now))
        assertEquals(PriceAge.Hours(1), CashierRateSource.priceAge(now - 3600, now))
        assertEquals(PriceAge.Hours(26), CashierRateSource.priceAge(now - 26 * 3600 - 5, now))
    }

    @Test
    fun aPriceDatedAheadIsJustNowWithinTheSkewAndAheadBeyondIt() {
        assertEquals(PriceAge.JustNow, CashierRateSource.priceAge(now + CashierRate.MAX_CLOCK_SKEW_SECONDS, now))
        assertEquals(PriceAge.Ahead, CashierRateSource.priceAge(now + CashierRate.MAX_CLOCK_SKEW_SECONDS + 1, now))
        assertEquals(PriceAge.None, CashierRateSource.priceAge(null, now))
    }

    @Test
    fun theRateDateIsTheDayInAlmaty() {
        // 08:00 UTC is the afternoon in Almaty, the same day
        assertEquals("19.12.2025", CashierRateSource.rateDate(now * 1000))
        assertNull(CashierRateSource.rateDate(null))
        assertNull(CashierRateSource.rateDate(0))
    }

    @Test
    fun theLineSaysJustNowForAFreshPriceAndHoursForAnOldOne() {
        assertEquals(
            "ZEC price: price server, just now; ₸ rate: National Bank of Kazakhstan, 19.12.2025",
            CashierRateSource.text(now - 10, now, now * 1000, words),
        )
        assertEquals(
            "ZEC price: price server, 2 h ago; ₸ rate: National Bank of Kazakhstan, 19.12.2025",
            CashierRateSource.text(now - 2 * 3600 - 59 * 60, now, now * 1000, words),
        )
    }

    @Test
    fun theLineNamesBothSourcesWithTheAgeAndTheDate() {
        assertEquals(
            "ZEC price: price server, 3 min ago; ₸ rate: National Bank of Kazakhstan, 19.12.2025",
            CashierRateSource.text(now - 200, now, now * 1000, words),
        )
        assertEquals(
            "ZEC price: price server, no price yet; ₸ rate: National Bank of Kazakhstan, not loaded",
            CashierRateSource.text(null, now, null, words),
        )
        assertEquals(
            "ZEC price: price server, dated ahead of this phone's clock; ₸ rate: National Bank of Kazakhstan, 19.12.2025",
            CashierRateSource.text(now + 600, now, now * 1000, words),
        )
    }
}
