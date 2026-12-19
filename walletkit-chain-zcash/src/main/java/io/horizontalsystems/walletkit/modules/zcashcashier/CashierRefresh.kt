package io.horizontalsystems.walletkit.modules.zcashcashier

/** When the cashier's *Refresh* may ask for a new price again. */
object CashierRefresh {
    /** At most one refresh every 30 seconds. */
    const val SECONDS = 30L

    /** Whether a tap at [now] may ask for a price, the last refresh having been asked at [last] (seconds). */
    // stub: the rule comes with the next commit
    fun allowed(now: Long, last: Long): Boolean = now >= last
}
