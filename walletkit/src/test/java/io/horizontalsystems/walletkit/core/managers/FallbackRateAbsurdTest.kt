package io.horizontalsystems.walletkit.core.managers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * What the National Bank's answer may be when something is broken: no number at all (NaN,
 * infinity), zero or a negative rate, or a number a thousand times off. None of them becomes the
 * tenge rate: the last good one is kept while it is usable, and without one there is no tenge
 * price, so the cashier issues no invoice and its rate line says the tenge rate is missing.
 */
class FallbackRateAbsurdTest {
    private class MemoryStore(override var rate: BigDecimal? = null, override var updatedAt: Long = 0) : FallbackRateStore

    private val time = 1_797_681_600_000L
    private val stale = time - FallbackFiatRates.REFRESH_INTERVAL_MS

    private fun rss(value: String) = "<item><title>USD</title><description>$value</description><quant>1</quant></item>"

    private fun refresh(store: MemoryStore, answer: String): Boolean =
        FallbackFiatRates(store, { FallbackFiatRates.parseNationalBankRss(rss(answer), "USD") }, { time }).refreshIfStale("KZT")

    @Test
    fun noNumberIsMalformedAndKeepsTheOldRate() {
        for (answer in listOf("NaN", "Infinity", "-Infinity", "∞", "464,16")) {
            assertThrows(answer, IllegalArgumentException::class.java) { FallbackFiatRates.parseNationalBankRss(rss(answer), "USD") }
            val store = MemoryStore(BigDecimal("464.16"), stale)
            assertFalse(answer, refresh(store, answer))
            assertEquals(answer, BigDecimal("464.16"), store.rate)
            assertEquals(answer, stale, store.updatedAt)
        }
    }

    @Test
    fun zeroOrANegativeRateIsRefused() {
        for (answer in listOf("0", "0.00", "-464.16")) {
            val store = MemoryStore()
            assertFalse(answer, refresh(store, answer))
            assertNull(answer, store.rate)
        }
    }

    @Test
    fun aRateAThousandTimesOffIsRefusedWithOrWithoutAnOldOne() {
        for (answer in listOf("464160", "4.6416E+5", "0.46416", "1E+999")) {
            val kept = MemoryStore(BigDecimal("464.16"), stale)
            assertFalse(answer, refresh(kept, answer))
            assertEquals(answer, BigDecimal("464.16"), kept.rate)
            assertEquals(answer, stale, kept.updatedAt)

            val none = MemoryStore()
            assertFalse(answer, refresh(none, answer))
            assertNull(answer, none.rate)
        }
    }

    @Test
    fun aRateMoreThanTwiceOrLessThanHalfTheOneInUseIsRefused() {
        for (answer in listOf("1000", "4641.6", "200")) {
            val store = MemoryStore(BigDecimal("464.16"), stale)
            assertFalse(answer, refresh(store, answer))
            assertEquals(answer, BigDecimal("464.16"), store.rate)
        }
    }

    @Test
    fun anOrdinaryMoveAndAJumpFromARateNoLongerInUseAreTaken() {
        // a devaluation day, a third more: taken
        val moved = MemoryStore(BigDecimal("464.16"), stale)
        assertTrue(refresh(moved, "620"))
        assertEquals(0, BigDecimal("620").compareTo(moved.rate))
        // the saved rate is older than 3 days and prices nothing: the new one is judged alone
        val old = MemoryStore(BigDecimal("188"), time - FallbackFiatRates.MAX_RATE_AGE_MS - 1)
        assertTrue(refresh(old, "464.16"))
        assertEquals(0, BigDecimal("464.16").compareTo(old.rate))
        assertEquals(time, old.updatedAt)
    }

    @Test
    fun theRangeAndTheJumpAreDecidedTogether() {
        assertTrue(FallbackFiatRates.plausible(BigDecimal("464.16"), null))
        assertTrue(FallbackFiatRates.plausible(BigDecimal("928.32"), BigDecimal("464.16")))
        assertTrue(FallbackFiatRates.plausible(BigDecimal("232.08"), BigDecimal("464.16")))
        assertFalse(FallbackFiatRates.plausible(BigDecimal("928.33"), BigDecimal("464.16")))
        assertFalse(FallbackFiatRates.plausible(BigDecimal("232.07"), BigDecimal("464.16")))
        assertFalse(FallbackFiatRates.plausible(BigDecimal("49.99"), null))
        assertFalse(FallbackFiatRates.plausible(BigDecimal("5000.01"), null))
    }
}
