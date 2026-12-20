package io.horizontalsystems.walletkit.core.managers

import io.horizontalsystems.marketkit.models.CoinPrice
import java.math.BigDecimal
import java.math.MathContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import timber.log.Timber

/** Persistent place for the last good rate and the time it was loaded. */
interface FallbackRateStore {
    var rate: BigDecimal?
    var updatedAt: Long
}

/**
 * Fiat currencies that the rate server does not know. Their prices are requested in USD
 * and multiplied by a cached USD -> currency rate from a public source.
 */
class FallbackFiatRates(
    private val store: FallbackRateStore,
    private val fetchRate: (currencyCode: String) -> BigDecimal,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun isFallback(currencyCode: String) = currencyCode in supportedCodes

    /** The code to send to the rate server. */
    fun apiCode(currencyCode: String) = if (isFallback(currencyCode)) USD else currencyCode

    /**
     * Cached rate, or null if it has never been loaded or was loaded more than [MAX_RATE_AGE_MS]
     * ago (or at a time ahead of the clock, so its age is unknown): a rate that old is no rate,
     * and prices in tenge are then missing instead of wrong.
     */
    fun rate(currencyCode: String): BigDecimal? =
        if (currencyCode == KZT && (now() - store.updatedAt) in 0..MAX_RATE_AGE_MS) store.rate?.takeIf { it.signum() > 0 } else null

    /**
     * When the saved rate was loaded (epoch milliseconds), stale or not, so a screen can say how old
     * the rate it shows is; null when no positive rate was ever saved. Reads only the saved values.
     */
    fun loadedAt(currencyCode: String): Long? =
        store.updatedAt.takeIf { currencyCode == KZT && it > 0 && store.rate?.signum() == 1 }

    /**
     * Loads a new rate when the cached one is older than 12 hours; keeps the old one on failure,
     * and when the answer is no plausible rate ([plausible]: far outside the tenge's range, or
     * more than twice or less than half the rate still in use).
     */
    fun refreshIfStale(currencyCode: String): Boolean {
        if (currencyCode != KZT || isFresh()) return false

        val value = loadRate(currencyCode)?.takeIf { plausible(it, rate(currencyCode)) }
        if (value != null) {
            store.rate = value
            store.updatedAt = now()
        }
        return value != null
    }

    // A saved time ahead of now (the clock was set back) is not fresh: the age is unknown
    private fun isFresh() = store.rate != null && (now() - store.updatedAt) in 0 until REFRESH_INTERVAL_MS

    private fun loadRate(currencyCode: String): BigDecimal? = try {
        fetchRate(currencyCode)
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: java.io.IOException) {
        Timber.w(e, "Tenge rate download failed")
        null
    } catch (e: IllegalArgumentException) {
        // includes NumberFormatException from a malformed rate
        Timber.w(e, "Tenge rate is malformed")
        null
    } catch (e: IllegalStateException) {
        // a non-200 answer
        Timber.w(e, "Tenge rate server refused the request")
        null
    }

    fun convert(price: CoinPrice, currencyCode: String): CoinPrice? =
        if (!isFallback(currencyCode)) {
            price
        } else {
            rate(currencyCode)?.let { price.copy(currencyCode = currencyCode, value = price.value.multiply(it, MathContext.DECIMAL64)) }
        }

    fun convert(value: BigDecimal, currencyCode: String): BigDecimal? {
        if (!isFallback(currencyCode)) return value
        return rate(currencyCode)?.let { value.multiply(it, MathContext.DECIMAL64) }
    }

    /**
     * A converted value for a past moment. The app holds no dated rates, so only the last
     * [HISTORY_WINDOW_SECONDS] are converted at the cached rate; for anything older the
     * conversion would be a wrong number, so null is returned and the value is shown as unknown.
     */
    fun convertHistorical(value: BigDecimal, currencyCode: String, timestampSeconds: Long): BigDecimal? = when {
        !isFallback(currencyCode) -> value
        now() / 1000 - timestampSeconds > HISTORY_WINDOW_SECONDS -> null
        else -> convert(value, currencyCode)
    }

    companion object {
        const val HISTORY_WINDOW_SECONDS = 24 * 60 * 60L
        const val MAX_RESPONSE_CHARS = 256 * 1024
        const val USD = "USD"
        const val KZT = "KZT"
        const val REFRESH_INTERVAL_MS = 12 * 60 * 60 * 1000L

        /** A rate loaded more than 3 days ago (reloads every 12 hours all failed) is not used. */
        const val MAX_RATE_AGE_MS = 3 * 24 * 60 * 60 * 1000L

        /**
         * The tenge rates a National Bank answer may give: tenge for one US dollar has been in the
         * hundreds for decades, so a value far outside (a thousand times off, a decimal point
         * lost) is a broken answer, not a rate.
         */
        val PLAUSIBLE_KZT_PER_USD: ClosedRange<BigDecimal> = BigDecimal("50")..BigDecimal("5000")

        /** How far a new rate may move from the one in use: the tenge's sharpest devaluations were well under double. */
        private val MAX_JUMP = BigDecimal("2")

        /**
         * Whether [value] may become the tenge rate: inside [PLAUSIBLE_KZT_PER_USD] and, next to
         * [inUse], the rate still in use (null when there is none), at most twice it and at least
         * half of it.
         */
        fun plausible(value: BigDecimal, inUse: BigDecimal?): Boolean =
            value in PLAUSIBLE_KZT_PER_USD &&
                (inUse == null || value <= inUse.multiply(MAX_JUMP) && value.multiply(MAX_JUMP) >= inUse)

        val supportedCodes = setOf(KZT)

        /**
         * A fixed User-Agent instead of the platform's default, which on Android names the
         * phone model and the system build. The bank learns the date asked for and nothing else
         * from the request itself.
         */
        const val NATIONAL_BANK_USER_AGENT = "Mozilla/5.0"

        /** The rate list of the day of [now] in Almaty: the date is the only parameter. */
        fun nationalBankUrl(now: Long): URL {
            val format = SimpleDateFormat("dd.MM.yyyy", Locale.US).apply { timeZone = TimeZone.getTimeZone("Asia/Almaty") }
            return URL("https://nationalbank.kz/rss/get_rates.cfm?fdate=${format.format(Date(now))}")
        }

        /** The request for [url], not yet sent: HTTPS only, no redirect, no cache, a fixed User-Agent. */
        fun nationalBankConnection(url: URL): HttpURLConnection {
            require(url.protocol == "https")
            return (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("User-Agent", NATIONAL_BANK_USER_AGENT)
            }
        }

        /** National Bank of Kazakhstan official rate, tenge per 1 USD. */
        fun fetchFromNationalBank(now: Long = System.currentTimeMillis()): BigDecimal {
            val connection = nationalBankConnection(nationalBankUrl(now))
            try {
                check(connection.responseCode == 200) { "HTTP ${connection.responseCode}" }
                return parseNationalBankRss(readLimited(connection.inputStream.bufferedReader()), "USD")
            } finally {
                connection.disconnect()
            }
        }

        /** Reads at most [MAX_RESPONSE_CHARS]; a larger body is not a rate list. */
        fun readLimited(reader: java.io.Reader): String {
            val buffer = CharArray(MAX_RESPONSE_CHARS + 1)
            var length = 0
            while (length < buffer.size) {
                val n = reader.read(buffer, length, buffer.size - length)
                if (n < 0) break
                length += n
            }
            check(length <= MAX_RESPONSE_CHARS) { "Response too large" }
            return String(buffer, 0, length)
        }

        /** Tenge for one unit of [code] from the National Bank RSS body. */
        fun parseNationalBankRss(xml: String, code: String): BigDecimal {
            val item = Regex("<item>(.*?)</item>", RegexOption.DOT_MATCHES_ALL).findAll(xml)
                .map { it.groupValues[1] }
                .firstOrNull { Regex("<title>\\s*$code\\s*</title>").containsMatchIn(it) }
                ?: throw IllegalArgumentException("No $code rate")
            fun tag(name: String) = Regex("<$name>\\s*([^<]+?)\\s*</$name>").find(item)?.groupValues?.get(1)
            val rate = BigDecimal(tag("description") ?: throw IllegalArgumentException("No rate value"))
            val quant = BigDecimal(tag("quant") ?: "1")
            // a quant of 0 or below is no rate list: refused as malformed, not divided by
            require(quant.signum() > 0) { "Quant is not positive" }
            return rate.divide(quant, MathContext.DECIMAL64)
        }
    }
}

/**
 * Whether the "rate unavailable" note under the balance shows: after the rate of the currency in
 * use failed to load, and never for a currency the rate server serves directly.
 */
class FallbackRateStatus(private val isFallback: (String) -> Boolean) {
    @Volatile
    private var currency: String? = null

    private val _unavailable = MutableStateFlow(false)
    val unavailable: StateFlow<Boolean> = _unavailable

    /** Prices are being requested in [code]. */
    fun onCurrencyUsed(code: String) {
        currency = code
        if (!isFallback(code)) _unavailable.value = false
    }

    /** The load of the rate for [code] ended, its last attempt [loaded] or not. */
    fun onLoadFinished(code: String, loaded: Boolean) {
        // retries run for minutes: a result for a currency no longer in use says nothing now
        if (code == currency) _unavailable.value = !loaded
    }
}
