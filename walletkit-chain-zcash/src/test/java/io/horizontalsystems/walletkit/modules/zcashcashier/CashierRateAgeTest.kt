package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.util.TimeZone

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
    fun thePhonesOwnTimeZoneDoesNotChangeTheDayShown() {
        // the National Bank's day is Almaty's: a phone set to Los Angeles (still the 18th there) says 19.12 too
        val default = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
            assertEquals("19.12", CashierRateAge.of(loaded, loaded + 2 * CashierRateAge.STALE_AFTER_MS))
        } finally {
            TimeZone.setDefault(default)
        }
    }

    @Test
    fun anUnknownOrFutureDatedRateShowsNoDay() {
        assertNull(CashierRateAge.of(null, loaded))
        assertNull(CashierRateAge.of(0, loaded + 30 * 24 * hour))
        assertNull(CashierRateAge.of(loaded + 30 * 24 * hour, loaded))
    }

    @Test
    fun theShiftQrAndTheShareTextNameTheDayOfAnOldRateOnALastLine() {
        val stale = loaded + CashierRateAge.STALE_AFTER_MS + 1
        val qr = "Z-report\nshop: dukeni-almaty\ncsv_sha256: " + "ab".repeat(32)
        assertEquals("$qr\nrate_from: 19.12", CashierRateAge.withLine(qr, loaded, stale))
        assertEquals("records: 3 (orders: 2, unmatched: 1)\nrate_from: 19.12", CashierRateAge.withLine("records: 3 (orders: 2, unmatched: 1)", loaded, stale))
        // a fresh, unknown or future-dated rate adds nothing
        assertEquals(qr, CashierRateAge.withLine(qr, loaded, loaded + hour))
        assertEquals(qr, CashierRateAge.withLine(qr, null, stale))
        assertEquals(qr, CashierRateAge.withLine(qr, stale, loaded))
    }
}
