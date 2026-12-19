package io.horizontalsystems.walletkit.modules.zcashcashier

/**
 * Which of the wallet's transactions the cashier reads. Not the memo journal's newest 1 000 rows:
 * on a busy shop's wallet, outgoing and older rows would push the payments of its orders out of
 * them, and a day's Z-report would change when exported again later.
 */
object CashierJournal {
    /** Kept before the oldest order and before today, for block times that differ from the phone's clock: 2 days. */
    const val MARGIN_SECONDS = 2 * 86_400L

    /** From when payments are read: before the ledger's oldest order and before [now], less [MARGIN_SECONDS]. */
    fun since(orders: List<ShopOrder>, now: Long): Long =
        minOf(orders.minOfOrNull { it.issuedAt } ?: now, now) - MARGIN_SECONDS

    /**
     * Whether a transaction is read: incoming, and unmined, of unknown time, or mined at or after
     * [since]. Outgoing transactions never pay an order.
     */
    fun wanted(incoming: Boolean, minedHeight: Long?, timestamp: Long, since: Long): Boolean =
        incoming && (minedHeight == null || timestamp <= 0L || timestamp >= since)
}
