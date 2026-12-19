package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal

/**
 * Whether the price of ZEC in tenge may fix the amount of an invoice. Its age is measured when it
 * is used, not when it arrived: a price that was fresh when it came and has not been followed by
 * a newer one (the phone went offline) stops being good enough while the screen stays open.
 */
object CashierRate {
    /** As the market kit counts it: a price older than 4 minutes is expired. */
    const val MAX_AGE_SECONDS = 240L

    /** [value] when it is positive and was priced at most [MAX_AGE_SECONDS] before [now]; else null. */
    fun usable(value: BigDecimal?, priceTime: Long, now: Long): BigDecimal? =
        value?.takeIf { it.signum() > 0 && now - priceTime <= MAX_AGE_SECONDS }
}
