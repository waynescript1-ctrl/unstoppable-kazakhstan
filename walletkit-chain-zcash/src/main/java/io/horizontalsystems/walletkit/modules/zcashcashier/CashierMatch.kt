package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.FundMemo
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import java.math.BigDecimal

/**
 * One payment of an incoming transaction that names an invoice: the shop and code of its memo
 * and what it brought. [confirmed] once the transaction is mined. [timestamp] is 0 when unknown.
 */
data class OrderPayment(
    val txId: String,
    val shop: String,
    val code: String,
    val amount: BigDecimal,
    val confirmed: Boolean,
    val timestamp: Long,
)

enum class OrderStatus {
    /** Nothing received yet; the invoice still holds its rate. */
    Waiting,

    /** Nothing received and the invoice's time ran out. */
    Expired,

    /** Received within [CashierAmount.tolerance] of the invoice. */
    Paid,

    /** Received less than the invoice. */
    Underpaid,

    /** Received more than the invoice, a second payment included. */
    Overpaid,
}

/**
 * An order with what was received for it. [paid] adds up every payment; [confirmed] when every
 * payment is mined; [late] when a payment came after the invoice expired, so its rate was
 * stale; [paidTwice] when more than one transaction paid it.
 */
data class OrderState(
    val order: ShopOrder,
    val status: OrderStatus,
    val paid: BigDecimal,
    val payments: List<OrderPayment>,
) {
    val confirmed: Boolean get() = payments.isNotEmpty() && payments.all { it.confirmed }
    val late: Boolean get() = payments.any { it.timestamp > order.expiresAt }
    val paidTwice: Boolean get() = payments.size > 1

    /** Paid and every payment mined: only now may the goods be handed over and "paid" be said. */
    val settled: Boolean get() = status == OrderStatus.Paid && confirmed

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

/** The orders with their payments, newest first, and the payments of the period no order claims. */
data class CashierBook(val orders: List<OrderState>, val unmatched: List<UnmatchedPayment>)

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
                OrderPayment(entry.txId, shop, code, amount, entry.minedHeight != null, entry.timestamp)
            }
        }

    /**
     * [orders] matched with the payments of [entries] at time [now]. A payment pays the order
     * with its shop and code. Incoming transactions from [since] on (unmined ones always) that pay
     * no order are listed as unmatched, with the reason. A payment for one of [known], the
     * ledger's orders that are not in [orders], belongs to another day and is not listed.
     */
    fun book(
        orders: List<ShopOrder>,
        entries: List<MemoJournalEntry>,
        shop: String,
        now: Long,
        since: Long,
        known: List<ShopOrder> = orders,
    ): CashierBook {
        val payments = payments(entries)
        val byKey = orders.associateBy { it.shop to it.code }
        val paymentsByOrder = payments.filter { (it.shop to it.code) in byKey }.groupBy { it.shop to it.code }
        val states = orders
            .sortedByDescending { it.number }
            .map { order -> state(order, paymentsByOrder[order.shop to order.code].orEmpty(), now) }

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
            .map { UnmatchedPayment(it.txId, it.amount, UnmatchedReason.NoOrderMemo, null, null, it.minedHeight != null, it.timestamp) }
        val unmatched = (unmatchedOrders + noMemo).filter { !it.confirmed || it.timestamp >= since }
        return CashierBook(states, unmatched)
    }

    /** The status of [order] given its [payments] at time [now]. */
    fun state(order: ShopOrder, payments: List<OrderPayment>, now: Long): OrderState {
        val paid = payments.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount }
        val tolerance = CashierAmount.tolerance(order.rateKztPerZec)
        val difference = paid - order.amountZec
        val status = when {
            payments.isEmpty() -> if (now >= order.expiresAt) OrderStatus.Expired else OrderStatus.Waiting
            difference.abs() <= tolerance -> OrderStatus.Paid
            difference.signum() < 0 -> OrderStatus.Underpaid
            else -> OrderStatus.Overpaid
        }
        return OrderState(order, status, paid, payments)
    }

    private fun distinctIncoming(entries: List<MemoJournalEntry>): List<MemoJournalEntry> =
        entries.filter { it.incoming }.distinctBy { it.txId }
}
