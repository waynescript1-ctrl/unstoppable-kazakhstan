package io.horizontalsystems.walletkit.modules.zcashmemojournal

import io.horizontalsystems.walletkit.modules.zcashcashier.ShopOrder
import java.math.BigDecimal

/**
 * The tenge side of the monthly report of a shop's wallet: an incoming transaction whose memos
 * name exactly one invoice of the cashier's book (its shop and code) is worth its ZEC at that
 * invoice's rate of issue. Any other transaction has no rate: the app keeps no tenge rate for
 * past dates and fetches none.
 */
object MemoJournalMonthKzt {
    /** What the rate column says for a transaction without one. */
    const val NO_RATE = "no rate"

    /** The rate of each transaction of [rows] that has one, by txid. */
    // stub: the rule comes with the next commit
    fun rates(rows: List<MemoJournalEntry>, orders: List<ShopOrder>): Map<String, BigDecimal> =
        if (rows.isEmpty() && orders.isEmpty()) emptyMap() else emptyMap()
}
