package io.horizontalsystems.walletkit.core.managers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.util.Locale
import java.util.TimeZone

/**
 * docs/THREAT_MODEL.md: what nationalbank.kz learns from the tenge rate request. The request
 * carries the date and nothing else, and it is made only for tenge.
 */
class NationalBankRequestTest {

    @Test
    fun theDateIsTheOnlyParameter() {
        val url = FallbackFiatRates.nationalBankUrl(DEC_19_2026_NOON_UTC)
        assertEquals("https", url.protocol)
        assertEquals("nationalbank.kz", url.host)
        assertEquals(-1, url.port)
        assertEquals("/rss/get_rates.cfm", url.path)
        assertEquals("fdate=19.12.2026", url.query)
        assertNull(url.userInfo)
        assertNull(url.ref)
    }

    @Test
    fun theDateIsTodayInAlmaty() {
        // 18 Dec 19:30 UTC is already 19 Dec in Almaty (UTC+5)
        val evening = DEC_19_2026_NOON_UTC - 16 * HOUR - 30 * MINUTE
        assertEquals("fdate=19.12.2026", FallbackFiatRates.nationalBankUrl(evening).query)
        assertEquals("fdate=18.12.2026", FallbackFiatRates.nationalBankUrl(evening - HOUR).query)
    }

    @Test
    fun theDateIsTheSameWhateverThePhonesLanguageAndTimeZone() {
        // the bank reads dd.MM.yyyy in Western digits, for Almaty's day, from any phone
        val defaultLocale = Locale.getDefault()
        val defaultZone = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
            for (language in listOf("ar", "fa", "kk", "th-TH-u-ca-buddhist")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                assertEquals(language, "fdate=19.12.2026", FallbackFiatRates.nationalBankUrl(DEC_19_2026_NOON_UTC).query)
            }
        } finally {
            Locale.setDefault(defaultLocale)
            TimeZone.setDefault(defaultZone)
        }
    }

    @Test
    fun theRequestHasAFixedUserAgentNoCacheAndNoRedirect() {
        // openConnection does not connect: nothing is sent by this test
        val connection = FallbackFiatRates.nationalBankConnection(FallbackFiatRates.nationalBankUrl(DEC_19_2026_NOON_UTC))
        try {
            assertEquals("GET", connection.requestMethod)
            assertEquals(FallbackFiatRates.NATIONAL_BANK_USER_AGENT, connection.getRequestProperty("User-Agent"))
            assertEquals(listOf("User-Agent"), connection.requestProperties.keys.toList())
            assertFalse(connection.useCaches)
            assertFalse(connection.instanceFollowRedirects)
        } finally {
            (connection as HttpURLConnection).disconnect()
        }
    }

    @Test
    fun noOtherCurrencyEverCallsTheBank() {
        var calls = 0
        val rates = FallbackFiatRates(
            store = object : FallbackRateStore {
                override var rate: BigDecimal? = null
                override var updatedAt: Long = 0
            },
            fetchRate = { calls++; BigDecimal("500") },
        )
        listOf("USD", "EUR", "RUB", "kzt", "").forEach { assertFalse(it, rates.refreshIfStale(it)) }
        assertEquals(0, calls)
        assertEquals("USD", rates.apiCode("KZT"))
    }

    private companion object {
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE
        const val DEC_19_2026_NOON_UTC = 1_797_681_600_000L
    }
}
