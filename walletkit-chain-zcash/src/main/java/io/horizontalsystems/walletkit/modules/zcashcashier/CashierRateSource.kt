package io.horizontalsystems.walletkit.modules.zcashcashier

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * The line on the cashier screen that says where the invoice rate comes from and how old it is:
 * the ZEC price from the wallet's price server, priced in US dollars, and the National Bank of
 * Kazakhstan's tenge rate it is converted with. Decided apart from Compose so it is tested on the
 * JVM; the words come from the screen's string resources. It reads only values the wallet already
 * holds: telling the age asks no server.
 */
object CashierRateSource {
    sealed interface PriceAge {
        /** No price has arrived yet. */
        data object None : PriceAge

        /** Less than a minute old (or dated a little ahead, within the clock skew a price may have). */
        data object JustNow : PriceAge

        data class Minutes(val minutes: Long) : PriceAge

        data class Hours(val hours: Long) : PriceAge

        /** Dated further ahead of the phone's clock than a server's clock differs: the age is unknown. */
        data object Ahead : PriceAge
    }

    class Words(
        /** "ZEC price: price server, <age>; ₸ rate: National Bank of Kazakhstan, <date>" */
        val line: (age: String, date: String) -> String,
        val justNow: String,
        val minutes: (Long) -> String,
        val hours: (Long) -> String,
        val ahead: String,
        val noPrice: String,
        val noRate: String,
    )

    /** The National Bank publishes its rates for Almaty's day; the date is shown in that zone. */
    val RATE_ZONE: ZoneId = ZoneId.of("Asia/Almaty")
    private val DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    private const val MINUTE = 60L
    private const val HOUR = 60 * MINUTE

    /** The age of a price dated [priceTime] (epoch seconds) at [now]. */
    fun priceAge(priceTime: Long?, now: Long): PriceAge {
        val age = priceTime?.let { now - it }
        return when {
            age == null -> PriceAge.None
            age < -CashierRate.MAX_CLOCK_SKEW_SECONDS -> PriceAge.Ahead
            age < MINUTE -> PriceAge.JustNow
            age < HOUR -> PriceAge.Minutes(age / MINUTE)
            else -> PriceAge.Hours(age / HOUR)
        }
    }

    /** The day the saved tenge rate was loaded ([loadedAtMs], epoch milliseconds), as dd.MM.yyyy in Almaty. */
    fun rateDate(loadedAtMs: Long?): String? =
        loadedAtMs?.takeIf { it > 0 }?.let { DATE.format(Instant.ofEpochMilli(it).atZone(RATE_ZONE)) }

    fun text(priceTime: Long?, now: Long, rateLoadedAtMs: Long?, words: Words): String {
        val age = when (val a = priceAge(priceTime, now)) {
            PriceAge.None -> words.noPrice
            PriceAge.JustNow -> words.justNow
            is PriceAge.Minutes -> words.minutes(a.minutes)
            is PriceAge.Hours -> words.hours(a.hours)
            PriceAge.Ahead -> words.ahead
        }
        return words.line(age, rateDate(rateLoadedAtMs) ?: words.noRate)
    }
}
