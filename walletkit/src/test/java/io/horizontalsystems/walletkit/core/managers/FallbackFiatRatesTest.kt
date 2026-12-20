package io.horizontalsystems.walletkit.core.managers

import io.horizontalsystems.marketkit.models.CoinPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class FallbackFiatRatesTest {
    private class MemoryStore(override var rate: BigDecimal? = null, override var updatedAt: Long = 0) : FallbackRateStore

    private var time = 1_000_000_000L
    private var calls = 0
    private var failing = false

    private fun rates(store: FallbackRateStore, value: String = "464.16") =
        FallbackFiatRates(store, {
            calls++
            if (failing) throw java.io.IOException("offline")
            BigDecimal(value)
        }, { time })

    private val price = CoinPrice("zcash", "USD", BigDecimal("50"), null, null, 1L)

    @Test
    fun convertsUsdPriceToTenge() {
        val r = rates(MemoryStore(BigDecimal("464.16"), time))
        val converted = r.convert(price, "KZT")!!
        assertEquals("KZT", converted.currencyCode)
        assertEquals(0, BigDecimal("23208").compareTo(converted.value))
    }

    @Test
    fun usesUsdForServerAndLeavesOtherCurrenciesAlone() {
        val r = rates(MemoryStore())
        assertEquals("USD", r.apiCode("KZT"))
        assertEquals("RUB", r.apiCode("RUB"))
        assertEquals(price, r.convert(price, "USD"))
    }

    @Test
    fun noRateMeansNoPrice() {
        assertNull(rates(MemoryStore()).convert(price, "KZT"))
        assertNull(rates(MemoryStore()).convert(BigDecimal.ONE, "KZT"))
    }

    @Test
    fun cachesRateForTwelveHours() {
        val store = MemoryStore()
        val r = rates(store)
        assertTrue(r.refreshIfStale("KZT"))
        time += FallbackFiatRates.REFRESH_INTERVAL_MS - 1
        assertFalse(r.refreshIfStale("KZT"))
        assertEquals(1, calls)
        time += 1
        assertTrue(r.refreshIfStale("KZT"))
        assertEquals(2, calls)
    }

    @Test
    fun keepsLastGoodRateWhenRequestFails() {
        val store = MemoryStore(BigDecimal("460"), time - FallbackFiatRates.REFRESH_INTERVAL_MS)
        failing = true
        val r = rates(store)
        assertFalse(r.refreshIfStale("KZT"))
        assertEquals(BigDecimal("460"), r.rate("KZT"))
        assertEquals(1, calls)
    }

    @Test
    fun failureWithoutCachedRateLeavesNoRate() {
        failing = true
        val r = rates(MemoryStore())
        assertFalse(r.refreshIfStale("KZT"))
        assertNull(r.rate("KZT"))
    }

    @Test
    fun parsesNationalBankRss() {
        val xml = """<rates><item><fullname>X</fullname><title>EUR</title><description>540.1</description><quant>1</quant></item>
            <item><fullname>US</fullname><title>USD</title><description>464.16</description><quant>1</quant></item></rates>"""
        assertEquals(0, BigDecimal("464.16").compareTo(FallbackFiatRates.parseNationalBankRss(xml, "USD")))
        val perHundred = "<item><title>JPY</title><description>300</description><quant>100</quant></item>"
        assertEquals(0, BigDecimal("3").compareTo(FallbackFiatRates.parseNationalBankRss(perHundred, "JPY")))
    }

    @Test
    fun theBanksRateIsReadTheSameInAnyPhoneLanguage() {
        // the bank writes a decimal point: a phone whose language uses a comma must not misread it
        val xml = "<item><title>USD</title><description>464.16</description><quant>1</quant></item>"
        val default = Locale.getDefault()
        try {
            for (language in listOf("ru", "kk", "de", "ar", "fa")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                assertEquals(language, 0, BigDecimal("464.16").compareTo(FallbackFiatRates.parseNationalBankRss(xml, "USD")))
            }
        } finally {
            Locale.setDefault(default)
        }
        // and a comma from the bank is no rate at all, never read as 46 416
        assertThrows(NumberFormatException::class.java) {
            FallbackFiatRates.parseNationalBankRss("<item><title>USD</title><description>464,16</description></item>", "USD")
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rssWithoutUsdFails() {
        FallbackFiatRates.parseNationalBankRss("<rates></rates>", "USD")
    }

    @Test
    fun historicalValueWithinADay_isConverted() {
        val r = rates(MemoryStore(BigDecimal("400"), time))
        val ts = time / 1000 - 3600
        assertEquals(0, BigDecimal("4000").compareTo(r.convertHistorical(BigDecimal("10"), "KZT", ts)))
    }

    @Test
    fun olderHistoricalValue_isUnknownNotRecalculatedAtTodaysRate() {
        val r = rates(MemoryStore(BigDecimal("400"), time))
        val ts = time / 1000 - FallbackFiatRates.HISTORY_WINDOW_SECONDS - 1
        assertNull(r.convertHistorical(BigDecimal("10"), "KZT", ts))
        assertEquals(BigDecimal("10"), r.convertHistorical(BigDecimal("10"), "USD", ts))
    }

    @Test
    fun oversizedResponse_isRefused() {
        val big = java.io.StringReader("x".repeat(FallbackFiatRates.MAX_RESPONSE_CHARS + 1))
        assertThrows(IllegalStateException::class.java) { FallbackFiatRates.readLimited(big) }
        assertEquals("ok", FallbackFiatRates.readLimited(java.io.StringReader("ok")))
    }

    @Test
    fun malformedRate_keepsTheOldOne() {
        val store = MemoryStore(BigDecimal("400"), 0)
        val r = FallbackFiatRates(store, { throw NumberFormatException("bad") }, { time })
        assertFalse(r.refreshIfStale("KZT"))
        assertEquals(BigDecimal("400"), store.rate)
    }

    @Test
    fun rateFromTheFutureIsStale() {
        // the clock was set back after the last load: the saved time lies ahead of now, and the
        // rate must not count as fresh until the clock catches up
        val store = MemoryStore(BigDecimal("464.16"), time + 30L * 24 * 60 * 60 * 1000)
        val r = rates(store, "470")
        assertTrue(r.refreshIfStale("KZT"))
        assertEquals(0, BigDecimal("470").compareTo(store.rate))
        assertEquals(time, store.updatedAt)
    }

    @Test
    fun zeroQuant_isMalformedAndKeepsTheOldRate() {
        // a quant of 0 would divide by zero: an ArithmeticException no caller expects
        val xml = "<item><title>USD</title><description>464.16</description><quant>0</quant></item>"
        assertThrows(IllegalArgumentException::class.java) { FallbackFiatRates.parseNationalBankRss(xml, "USD") }
        val store = MemoryStore(BigDecimal("400"), 0)
        val r = FallbackFiatRates(store, { FallbackFiatRates.parseNationalBankRss(xml, "USD") }, { time })
        assertFalse(r.refreshIfStale("KZT"))
        assertEquals(BigDecimal("400"), store.rate)
    }

    @Test
    fun cachedRateIsFreshForTwelveHoursOfTheClock() {
        val store = MemoryStore(BigDecimal("464.16"), time)
        val r = rates(store, "470")
        time += 12L * 60 * 60 * 1000 - 1
        assertFalse(r.refreshIfStale("KZT"))
        assertEquals(0, calls)
        time += 1
        assertTrue(r.refreshIfStale("KZT"))
    }

    @Test
    fun historicalValueExactlyADayOld_isStillConverted() {
        val r = rates(MemoryStore(BigDecimal("400"), time))
        val ts = time / 1000 - 24 * 60 * 60
        assertEquals(0, BigDecimal("4000").compareTo(r.convertHistorical(BigDecimal("10"), "KZT", ts)))
        assertNull(r.convertHistorical(BigDecimal("10"), "KZT", ts - 1))
    }

    @Test
    fun savedRateOfZeroOrBelowIsNoRate() {
        // a stored rate that is not positive (an old or damaged store) must not price anything
        listOf("0", "-464.16").forEach {
            val r = rates(MemoryStore(BigDecimal(it), time))
            assertNull(r.rate("KZT"))
            assertNull(r.convert(price, "KZT"))
            assertNull(r.convert(BigDecimal.ONE, "KZT"))
        }
    }

    @Test
    fun aRateOlderThanThreeDaysIsNoRate() {
        // the phone stayed offline: every reload failed, and the last rate aged past 3 days
        val store = MemoryStore(BigDecimal("464.16"), time)
        val r = rates(store)
        time += FallbackFiatRates.MAX_RATE_AGE_MS
        assertEquals(BigDecimal("464.16"), r.rate("KZT"))
        time += 1
        failing = true
        assertFalse(r.refreshIfStale("KZT"))
        assertNull(r.rate("KZT"))
        assertNull(r.convert(price, "KZT"))
        assertNull(r.convert(BigDecimal.ONE, "KZT"))
        assertNull(r.convertHistorical(BigDecimal.ONE, "KZT", time / 1000))
        // the saved rate is kept: a reload that succeeds replaces it and tenge prices come back
        assertEquals(BigDecimal("464.16"), store.rate)
        failing = false
        assertTrue(r.refreshIfStale("KZT"))
        assertEquals(0, BigDecimal("464.16").compareTo(r.rate("KZT")))
    }

    @Test
    fun aRateSavedAheadOfTheClockIsNoRate() {
        // the clock was set back: the rate's age is unknown, so it prices nothing until reloaded
        val r = rates(MemoryStore(BigDecimal("464.16"), time + 1))
        assertNull(r.rate("KZT"))
        assertNull(r.convert(price, "KZT"))
    }

    @Test
    fun loadedAtTellsWhenTheSavedRateWasLoadedEvenOnceItIsStale() {
        assertNull(rates(MemoryStore()).loadedAt("KZT"))
        assertNull(rates(MemoryStore(BigDecimal.ZERO, time)).loadedAt("KZT"))
        val store = MemoryStore(BigDecimal("464.16"), time)
        val r = rates(store)
        assertEquals(time, r.loadedAt("KZT"))
        assertNull(r.loadedAt("USD"))
        time += FallbackFiatRates.MAX_RATE_AGE_MS + 1
        // no longer a rate, but its date is still told: the screen says how old it is
        assertNull(r.rate("KZT"))
        assertEquals(store.updatedAt, r.loadedAt("KZT"))
        assertEquals(0, calls)
    }

    @Test
    fun threeDaysIsTheMaximumAge() {
        assertEquals(3L * 24 * 60 * 60 * 1000, FallbackFiatRates.MAX_RATE_AGE_MS)
    }
}
