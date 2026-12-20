package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

/** docs/CASHIER.md#amounts-and-the-rate: a tenge rate more than a day old shows its day. */
class CashierRateAgeTest {
    // 01:00 on 19 December in Almaty, 20:00 on the 18th in UTC
    private val loaded = Instant.parse("2026-12-18T20:00:00Z").toEpochMilli()
    private val hour = 60L * 60 * 1000

    @Test
    fun aRateLoadedWithinADayShowsNoDay() {
        assertNull(CashierRateAge.of(loaded, loaded))
        assertNull(CashierRateAge.of(loaded, loaded + 23 * hour))
        assertNull(CashierRateAge.of(loaded, loaded + CashierRateAge.STALE_AFTER_MS))
    }

    @Test
    fun aRateMoreThanADayOldShowsTheAlmatyDayItWasLoaded() {
        assertEquals("19.12", CashierRateAge.of(loaded, loaded + CashierRateAge.STALE_AFTER_MS + 1))
        assertEquals("19.12", CashierRateAge.of(loaded, loaded + 30 * 24 * hour))
    }

    @Test
    fun anUnknownOrFutureDatedRateShowsNoDay() {
        assertNull(CashierRateAge.of(null, loaded))
        assertNull(CashierRateAge.of(0, loaded + 30 * 24 * hour))
        assertNull(CashierRateAge.of(loaded + 30 * 24 * hour, loaded))
    }
}
