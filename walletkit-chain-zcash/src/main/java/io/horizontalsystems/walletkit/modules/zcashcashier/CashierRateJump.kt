package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal

/**
 * Whether a new ZEC price in tenge is too far from the rate of the last order issued within the
 * last hour to fix the amount of an invoice: more than [FACTOR] times it, or less than its
 * [FACTOR]th part. Without such an order nothing is compared, as before. An order dated after
 * the phone's clock (the clock was set back) also counts, so the check fails closed.
 */
object CashierRateJump {
    /** How long an order's rate is a reference for a new price. */
    const val WINDOW_SECONDS = 3600L

    /** The largest change either way that is still used. */
    val FACTOR: BigDecimal = BigDecimal(2)

    fun jumped(rate: BigDecimal, orders: List<ShopOrder>, now: Long): Boolean =
        orders.filter { now - it.issuedAt <= WINDOW_SECONDS }
            .maxByOrNull { it.issuedAt }
            ?.rateKztPerZec
            ?.let { last -> rate > last * FACTOR || rate * FACTOR < last } == true
}
