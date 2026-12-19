package io.horizontalsystems.walletkit.modules.zcashcashier

/** When the cashier's *Refresh* may ask for a new price again. */
object CashierRefresh {
    /** At most one refresh every 30 seconds. */
    const val SECONDS = 30L

    /**
     * Whether a tap at [now] may ask for a price, the last refresh having been asked at [last]
     * (seconds). A last refresh that seems to lie ahead (the clock was set back) does not hold the
     * button until the clock catches up.
     */
    fun allowed(now: Long, last: Long): Boolean = now - last !in 0 until SECONDS
}
