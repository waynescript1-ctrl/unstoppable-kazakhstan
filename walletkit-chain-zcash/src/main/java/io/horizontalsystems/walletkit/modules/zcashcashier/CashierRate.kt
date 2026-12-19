package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal

/**
 * Whether the price of ZEC in tenge may fix the amount of an invoice. Its age is measured when it
 * is used, not when it arrived: a price that was fresh when it came and has not been followed by
 * a newer one (the phone went offline) stops being good enough while the screen stays open. The
 * price is computed in USD and turned into tenge with the National Bank's rate, so that rate must
 * be usable too: one loaded more than 3 days ago is not (`FallbackFiatRates.MAX_RATE_AGE_MS`).
 */
object CashierRate {
    /** As the market kit counts it: a price older than 4 minutes is expired. */
    const val MAX_AGE_SECONDS = 240L

    /**
     * How far ahead of the phone's clock a price may be dated: the server's clock and the phone's
     * differ a little. A price dated further ahead means the phone's clock is behind, and then its
     * age cannot be told: it is refused rather than taken as fresh.
     */
    const val MAX_CLOCK_SKEW_SECONDS = 60L

    /**
     * [value] when it is positive, was priced at most [MAX_AGE_SECONDS] before [now] (and at most
     * [MAX_CLOCK_SKEW_SECONDS] after it) and the tenge rate it was converted with is still usable
     * ([tengeRateUsable]); else null.
     */
    fun usable(value: BigDecimal?, priceTime: Long, now: Long, tengeRateUsable: Boolean): BigDecimal? =
        value?.takeIf { tengeRateUsable && it.signum() > 0 && now - priceTime in -MAX_CLOCK_SKEW_SECONDS..MAX_AGE_SECONDS }
}
