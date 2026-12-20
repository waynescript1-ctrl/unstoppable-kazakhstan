package io.horizontalsystems.walletkit.modules.zcashmemojournal

import io.horizontalsystems.walletkit.modules.zcashcashier.CashierAmount
import io.horizontalsystems.walletkit.modules.zcashcashier.OrderMemo
import io.horizontalsystems.walletkit.modules.zcashcashier.ShopOrder
import java.math.BigDecimal

/**
 * The tenge side of the monthly report of a shop's wallet: an incoming transaction whose memos
 * name exactly one invoice of the cashier's book (its shop and code) is worth its ZEC at that
 * invoice's rate of issue. Any other transaction has no rate: the app keeps no tenge rate for
 * past dates and fetches none. The file names no shop, code or memo, only the rate.
 */
object MemoJournalMonthKzt {
    val HEADER = listOf("amount_kzt", "kzt_per_zec")

    /** What the rate column says for a transaction without one. */
    const val NO_RATE = "no rate"

    /** The rate of each transaction of [rows] that has one, by txid. */
    fun rates(rows: List<MemoJournalEntry>, orders: List<ShopOrder>): Map<String, BigDecimal> {
        val byKey = orders.associateBy { it.shop to it.code }
        return rows.filter { it.incoming }.mapNotNull { row ->
            // a transaction naming two invoices (or none) has no single rate
            val keys = row.memos.mapNotNull { memo -> (memo.parsed as? FundMemo.Donation)?.let { it.slug to it.code } }.toSet()
            keys.singleOrNull()?.let { byKey[it] }?.let { row.txId to it.rateKztPerZec }
        }.toMap()
    }

    /** [zec] at [rate], half up to the tiyn, as the cashier values a payment ([CashierAmount.kztFor]). */
    fun kzt(zec: BigDecimal, rate: BigDecimal): BigDecimal = CashierAmount.kztFor(zec, rate)

    /** The tenge columns of one transaction: its tenge and its rate, or nothing and [NO_RATE]. */
    fun columns(entry: MemoJournalEntry, rates: Map<String, BigDecimal>): List<String> {
        val rate = rates[entry.txId] ?: return listOf("", NO_RATE)
        return listOf(OrderMemo.plainKzt(kzt(entry.amount, rate)), rate.stripTrailingZeros().toPlainString())
    }

    /** The ZEC and the tenge of the rows with a rate, each row's tenge counted as its column shows it. */
    fun rated(rows: List<MemoJournalEntry>, rates: Map<String, BigDecimal>): Pair<BigDecimal, BigDecimal> {
        val withRate = rows.filter { it.txId in rates }
        val zec = withRate.fold(BigDecimal.ZERO) { acc, row -> acc + row.amount }
        val tenge = withRate.fold(BigDecimal.ZERO) { acc, row -> acc + kzt(row.amount, rates.getValue(row.txId)) }
        return zec to tenge
    }

    const val RATED_TOTAL = "total_in_with_rate"
    const val RATED_NOTE = "rows with a rate only"
}
