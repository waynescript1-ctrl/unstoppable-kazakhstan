package io.horizontalsystems.walletkit.core.managers

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FallbackRateStatusTest {
    private val status = FallbackRateStatus { it == "KZT" }

    @Test
    fun failedLoadOfTheCurrencyInUse_showsTheNote() {
        status.onCurrencyUsed("KZT")
        status.onLoadFinished("KZT", loaded = false)
        assertTrue(status.unavailable.value)
    }

    @Test
    fun successfulLoad_hidesTheNote() {
        status.onCurrencyUsed("KZT")
        status.onLoadFinished("KZT", loaded = false)
        status.onLoadFinished("KZT", loaded = true)
        assertFalse(status.unavailable.value)
    }

    @Test
    fun switchingToADirectCurrency_hidesTheNote() {
        status.onCurrencyUsed("KZT")
        status.onLoadFinished("KZT", loaded = false)
        status.onCurrencyUsed("USD")
        assertFalse(status.unavailable.value)
    }

    @Test
    fun tengeRetriesEndingAfterASwitchToDollars_doNotShowTheNote() {
        // the retries run for minutes; the user picks USD before the last one fails
        status.onCurrencyUsed("KZT")
        status.onCurrencyUsed("USD")
        status.onLoadFinished("KZT", loaded = false)
        assertFalse(status.unavailable.value)
    }

    @Test
    fun backToTengeAfterAFailure_showsTheNoteAgainOnTheNextFailure() {
        status.onCurrencyUsed("KZT")
        status.onCurrencyUsed("USD")
        status.onLoadFinished("KZT", loaded = false)
        status.onCurrencyUsed("KZT")
        status.onLoadFinished("KZT", loaded = false)
        assertTrue(status.unavailable.value)
    }
}
