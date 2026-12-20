package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.FundMemo
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import java.math.BigDecimal

/**
 * One payment of an incoming transaction that names an invoice: the shop and code of its memo
 * and what it brought. [confirmed] once the transaction is mined, in block [minedHeight] (null
 * while unmined). [timestamp] is the block time, 0 when unknown and always 0 while unmined: the
 * wallet dates an unmined transaction with the phone's clock at every reading, a time that moves.
 */
data class OrderPayment(
    val txId: String,
    val shop: String,
    val code: String,
    val amount: BigDecimal,
    val confirmed: Boolean,
    val timestamp: Long,
    val minedHeight: Long? = null,
    /**
     * The transaction named several orders and the value of each one's output is not known: the
     * first order took its whole amount, the others got 0. Either is a guess the cashier must check.
     */
    val shared: Boolean = false,
)

enum class OrderStatus {
    /** Nothing received yet; the invoice still holds its rate. */
    Waiting,

    /** Nothing received and the invoice's blocks ran out. */
    Expired,

    /** Received within [CashierAmount.tolerance] of the invoice. */
    Paid,

    /** Received less than the invoice. */
    Underpaid,

    /** Received more than the invoice, a second payment included. */
    Overpaid,
}

/**
 * An order with what was received for it. [paid] adds up every payment; [confirmed] when the
 * payments that decide it are mined; [late] when a payment that decides it came after the invoice
 * expired, so its rate was stale (see [CashierMatch.isLate]); [paidTwice] when more than one
 * transaction paid it.
 */
data class OrderState(
    val order: ShopOrder,
    val status: OrderStatus,
    val paid: BigDecimal,
    val payments: List<OrderPayment>,
    val late: Boolean = false,
) {
    /**
     * The payments that decide the order are mined: once the mined ones alone reach the invoice
     * ([coveredByMined]), those; otherwise every payment. A note still unmined next to mined
     * payments that already paid the invoice is extra and cannot hold the order back.
     */
    val confirmed: Boolean get() = payments.isNotEmpty() && (coveredByMined || payments.all { it.confirmed })

    /** The mined payments alone reach the invoice, within the tolerance of its rate of issue. */
    val coveredByMined: Boolean get() = CashierMatch.covering(order, payments) != null
    /** More than one transaction paid it, and together they paid too much. */
    val paidTwice: Boolean get() = payments.size > 1 && status == OrderStatus.Overpaid

    /** More than one transaction paid it, not too much: a remainder paid after a short first payment. */
    val paidInParts: Boolean get() = payments.size > 1 && status != OrderStatus.Overpaid

    /** A payment of it also named other orders, and how it splits among them is not known. */
    val paidTogether: Boolean get() = payments.any { it.shared }

    /**
     * At least the invoice received (Paid or Overpaid) and every payment mined: only now may the
     * goods be handed over, "paid" be said and the order be counted as paid. Overpaid stays marked
     * so the cashier sees the extra.
     */
    val settled: Boolean get() = (status == OrderStatus.Paid || status == OrderStatus.Overpaid) && confirmed

    /** Paid in full by a payment not mined yet: it may still drop out, so it is not called paid. */
    val awaitingConfirmation: Boolean get() = status == OrderStatus.Paid && !confirmed

    /** What was received, in tenge at the rate of issue. */
    val paidKzt: BigDecimal get() = CashierAmount.kztFor(paid, order.rateKztPerZec)

    /** What is still missing (positive) or was paid on top (negative), in ZEC. */
    val difference: BigDecimal get() = order.amountZec - paid
}

/** Why an incoming payment matches no order. */
enum class UnmatchedReason {
    /** The memo names this shop, but no order has its code. */
    UnknownOrder,

    /** The memo names another shop (or names an order of this wallet under another shop). */
    WrongShop,

    /** No invoice memo at all: a plain memo or none. */
    NoOrderMemo,

    /**
     * An AQ1 memo while no shop name is set: no order can be matched yet, and the memo is not
     * called another shop's, since this cashier has none.
     */
    ShopNotSet,
}

data class UnmatchedPayment(
    val txId: String,
    val amount: BigDecimal,
    val reason: UnmatchedReason,
    val shop: String?,
    val code: String?,
    val confirmed: Boolean,
    val timestamp: Long,
)

/**
 * The orders with their payments, newest first, and the payments of the period no order claims.
 * [day], the epoch seconds of the day's book ([CashierDay.book]), is what its totals count: only
 * payments mined in it. Null for a book of no single day: every mined payment counts.
 */
data class CashierBook(val orders: List<OrderState>, val unmatched: List<UnmatchedPayment>, val day: LongRange? = null)

object CashierMatch {

    /**
     * The invoice payments of [entries]: incoming transactions only, each transaction once even
     * when it is listed twice, one payment per invoice its memos name. When one transaction pays
     * several invoices and the value of every memo's output is known, each gets its own outputs;
     * otherwise the first invoice it names takes the whole amount.
     */
    fun payments(entries: List<MemoJournalEntry>): List<OrderPayment> =
        distinctIncoming(entries).flatMap { entry ->
            val named = entry.memos.mapNotNull { memo ->
                (memo.parsed as? FundMemo.Donation)?.let { (it.slug to it.code) to memo.value }
            }
            val keys = named.map { it.first }.distinct()
            val split = keys.size > 1 && named.all { it.second != null }
            keys.mapIndexed { index, (shop, code) ->
                val amount = when {
                    split -> named.filter { it.first == shop to code }.fold(BigDecimal.ZERO) { acc, p -> acc + (p.second ?: BigDecimal.ZERO) }
                    index == 0 -> entry.amount
                    else -> BigDecimal.ZERO
                }
                OrderPayment(entry.txId, shop, code, amount, entry.minedHeight != null, blockTime(entry), entry.minedHeight, shared = keys.size > 1 && !split)
            }
        }

    /**
     * [orders] matched with the payments of [entries] at time [now], with [tipHeight] the chain
     * tip the wallet knows (null when it knows none). A payment pays the order
     * with its shop and code. Incoming transactions from [since] on (unmined ones always) that pay
     * no order are listed as unmatched, with the reason, and so is what a transaction split by its
     * outputs brought beyond its order memos ([unnamed]). A payment for one of [known], the
     * ledger's orders that are not in [orders], belongs to another day and is not listed.
     */
    fun book(
        orders: List<ShopOrder>,
        entries: List<MemoJournalEntry>,
        shop: String,
        now: Long,
        since: Long,
        known: List<ShopOrder> = orders,
        tipHeight: Long? = null,
    ): CashierBook {
        val payments = payments(entries)
        val byKey = orders.associateBy { it.shop to it.code }
        val paymentsByOrder = payments.filter { (it.shop to it.code) in byKey }.groupBy { it.shop to it.code }
        val states = orders
            .sortedByDescending { it.number }
            .map { order -> state(order, paymentsByOrder[order.shop to order.code].orEmpty(), now, tipHeight) }

        val knownKeys = known.map { it.shop to it.code }.toSet()
        val ourCodes = (orders + known).map { it.code }.toSet()
        val unmatchedOrders = payments
            .filter { (it.shop to it.code) !in byKey && (it.shop to it.code) !in knownKeys }
            .map { p ->
                val reason = when {
                    shop.isEmpty() -> UnmatchedReason.ShopNotSet
                    p.shop == shop && p.code !in ourCodes -> UnmatchedReason.UnknownOrder
                    else -> UnmatchedReason.WrongShop
                }
                UnmatchedPayment(p.txId, p.amount, reason, p.shop, p.code, p.confirmed, p.timestamp)
            }
        val withOrderMemo = payments.map { it.txId }.toSet()
        val noMemo = distinctIncoming(entries)
            .filter { it.txId !in withOrderMemo }
            .map { UnmatchedPayment(it.txId, it.amount, UnmatchedReason.NoOrderMemo, null, null, it.minedHeight != null, blockTime(it)) }
        // what a transaction split by its outputs brought beyond its order memos is listed too
        val rest = unnamed(entries)
        val beyond = distinctIncoming(entries).filter { it.txId in rest }
            .map { UnmatchedPayment(it.txId, rest.getValue(it.txId), UnmatchedReason.NoOrderMemo, null, null, it.minedHeight != null, blockTime(it)) }
        val unmatched = (unmatchedOrders + noMemo + beyond).filter { !it.confirmed || it.timestamp >= since }
        return CashierBook(states, unmatched)
    }

    /**
     * What each incoming transaction with an invoice memo brought beyond what [payments] gave its
     * invoices, by txid, where it is above 0. Only a transaction split by the values of its
     * outputs leaves any: an output no invoice memo names (a plain memo, or none) is in no order.
     * Every other transaction gives its whole amount to the first invoice it names.
     */
    fun unnamed(entries: List<MemoJournalEntry>): Map<String, BigDecimal> {
        val named = payments(entries).groupBy { it.txId }
            .mapValues { (_, paid) -> paid.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount } }
        return distinctIncoming(entries)
            .mapNotNull { entry -> named[entry.txId]?.let { entry.txId to entry.amount - it } }
            .filter { (_, rest) -> rest.signum() > 0 }
            .toMap()
    }

    /**
     * The status of [order] given its [payments], with [tipHeight] the chain tip the wallet knows.
     * An order with an issue height expires by blocks alone: once the tip reaches its
     * [ShopOrder.expiryHeight]. While the tip is unknown (after a restart offline, before the
     * wallet has the height) the phone's clock [now] decides, as for an order saved before heights
     * were kept: an hours-old order must not come back as Waiting with its stale rate.
     * A note of 0 ZEC with the order's memo, which anyone who read the QR can send, is no payment
     * of it: it neither changes the status nor holds back, splits or delays a real payment.
     */
    fun state(order: ShopOrder, payments: List<OrderPayment>, now: Long, tipHeight: Long? = null): OrderState {
        // the 0 share of a payment naming several orders stays, so the order is flagged as paid together
        val received = payments.filterNot { it.amount.signum() == 0 && !it.shared }
        val paid = received.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount }
        val tolerance = CashierAmount.tolerance(order.rateKztPerZec)
        val difference = paid - order.amountZec
        // the 0 a shared payment leaves to an order is no payment: not "Underpaid, 0 received"
        val counted = received.filterNot { it.shared && it.amount.signum() == 0 }
        val status = when {
            counted.isEmpty() -> if (isExpired(order, now, tipHeight)) OrderStatus.Expired else OrderStatus.Waiting
            difference.abs() <= tolerance -> OrderStatus.Paid
            difference.signum() < 0 -> OrderStatus.Underpaid
            else -> OrderStatus.Overpaid
        }
        // once the mined payments reach the invoice, only they decide lateness: what came after is extra
        val deciding = covering(order, received) ?: received
        return OrderState(order, status, paid, received, late = deciding.any { isLate(order, it, tipHeight) })
    }

    /**
     * The mined [payments] of [order] in block order, up to the one with which they reach the
     * invoice (within the tolerance of its rate of issue); null while the mined payments do not
     * reach it. Payments mined in the same block go by block time, then txid.
     */
    fun covering(order: ShopOrder, payments: List<OrderPayment>): List<OrderPayment>? {
        val target = order.amountZec - CashierAmount.tolerance(order.rateKztPerZec)
        val mined = payments.filter { it.confirmed }
            .sortedWith(compareBy<OrderPayment>({ it.minedHeight ?: 0L }, { it.timestamp }, { it.txId }))
        val sums = mined.runningFold(BigDecimal.ZERO) { acc, payment -> acc + payment.amount }.drop(1)
        val count = sums.indexOfFirst { it >= target } + 1
        return if (count > 0) mined.take(count) else null
    }

    /**
     * Whether no payment can still be mined in time for [order]: by blocks once the tip is known,
     * by the clock ([ShopOrder.expiresAt]) while it is not or for an order without a height.
     */
    fun isExpired(order: ShopOrder, now: Long, tipHeight: Long?): Boolean {
        val expiry = order.expiryHeight
        return if (expiry == null || tipHeight == null) now >= order.expiresAt else tipHeight >= expiry
    }

    /**
     * Whether [payment] came after [order] expired: mined in a block after its expiry height, or
     * still unmined while the tip is already there (it can only be mined later). A payment is
     * never judged by its timestamp, except for an order saved before heights were kept.
     */
    fun isLate(order: ShopOrder, payment: OrderPayment, tipHeight: Long?): Boolean {
        val expiry = order.expiryHeight ?: return payment.timestamp > order.expiresAt
        val mined = payment.minedHeight
        return if (mined != null) mined > expiry else tipHeight != null && tipHeight >= expiry
    }

    // the SDK gives an unmined transaction no time; the wallet then puts the phone's clock at each
    // reading, so it would move from one reading to the next: the cashier takes no time instead
    private fun blockTime(entry: MemoJournalEntry): Long = if (entry.minedHeight == null) 0 else entry.timestamp

    // a transaction listed twice (a rescan, a reorg between two readings) counts once, and the
    // copy kept does not depend on the listing's order: an unmined copy wins, so a payment that
    // may have dropped out is never called mined; else the copy in the highest block
    private fun distinctIncoming(entries: List<MemoJournalEntry>): List<MemoJournalEntry> =
        entries.filter { it.incoming }.groupBy { it.txId }.values.map { copies ->
            copies.firstOrNull { it.minedHeight == null } ?: copies.maxBy { it.minedHeight ?: 0L }
        }
}
