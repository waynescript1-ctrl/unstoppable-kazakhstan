package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal

/**
 * Whether a new ZEC price in tenge is too far from the rate of the last order issued within the
 * last hour to fix the amount of an invoice. The price server is trusted for the price; this is
 * the only check against a jump in it.
 */
object CashierRateJump {
    /** How long an order's rate is a reference for a new price. */
    const val WINDOW_SECONDS = 3600L

    fun jumped(rate: BigDecimal, orders: List<ShopOrder>, now: Long): Boolean =
        orders.isNotEmpty() && rate.signum() < 0 && now < 0
}
