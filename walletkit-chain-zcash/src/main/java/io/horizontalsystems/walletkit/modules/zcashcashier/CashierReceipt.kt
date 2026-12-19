package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * The buyer's receipt for an order paid and mined: shop, order number and product, the invoice in
 * tenge and ZEC, what was paid, each transaction's id shortened with the height of the block that
 * mined it, and the block time. Shared as
 * text, or shown as a QR code of that same text. It never carries the shop's address, the memo or
 * the invoice code: the receipt says what was paid, not where to pay or how to match a payment.
 * Decided apart from Compose so it is tested on the JVM; the words come from string resources.
 */
object CashierReceipt {
    class Words(
        val title: String,
        /** "Order #42" */
        val order: (Int) -> String,
        /** "Paid: 0.02 ZEC" for an amount already formatted */
        val paid: (String) -> String,
        /** "Transaction: 1a2b3c4d…9f8e7d6c" */
        val transaction: (String) -> String,
        /** "Mined: 19.12.2026 14:05" */
        val mined: (String) -> String,
        /** "Tip: 150 ₸" for an amount already formatted; the line is left out when null */
        val tip: ((String) -> String)? = null,
        /** "Block: 4763011", after each transaction line; left out when null */
        val block: ((String) -> String)? = null,
    )

    private const val TX_END = 8
    private val TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

    /**
     * Only an order that may be handed over has a receipt: paid in full (or more) by mined
     * payments ([OrderState.settled]); it lists the mined payments only. One paid together with other orders has none: how that payment splits is a
     * guess the cashier checks by hand first.
     */
    fun available(state: OrderState): Boolean = state.settled && !state.paidTogether

    /** A transaction id as `first 8…last 8`: enough to find it in an explorer, short enough to read. */
    fun shortTxId(txId: String): String =
        if (txId.length <= 2 * TX_END + 1) txId else txId.take(TX_END) + "…" + txId.takeLast(TX_END)

    /** The receipt's text, or null when the order has none ([available]). */
    fun text(
        state: OrderState,
        words: Words,
        kzt: (BigDecimal) -> String,
        zec: (BigDecimal) -> String,
        zone: ZoneId,
    ): String? {
        if (!available(state)) return null
        val order = state.order
        // an extra note not mined yet may still drop out: the receipt states only what is mined
        val mined = state.payments.filter { it.confirmed }
        val minedAt = mined.maxOf { it.timestamp }.takeIf { it > 0 }
        val lines = listOf(
            "${words.title} · ${order.shop}",
            listOfNotNull(words.order(order.number), order.item).joinToString(" · "),
            "${kzt(order.amountKzt)} · ${zec(order.amountZec)}",
        ) + listOfNotNull(order.tipKzt?.let { tip -> words.tip?.invoke(kzt(tip)) }) + listOf(
            words.paid(zec(mined.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount })),
        ) + mined.distinctBy { it.txId }.flatMap { transactionLines(it, words) } +
            listOfNotNull(minedAt?.let { words.mined(TIME.format(Instant.ofEpochSecond(it).atZone(zone))) })
        return lines.joinToString("\n")
    }

    // a transaction's line, then the block that mined it: the height the wallet already holds
    private fun transactionLines(payment: OrderPayment, words: Words): List<String> = listOfNotNull(
        words.transaction(shortTxId(payment.txId)),
        payment.minedHeight?.let { height -> words.block?.invoke(height.toString()) },
    )
}
