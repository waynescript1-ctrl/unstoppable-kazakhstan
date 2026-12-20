package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal

/**
 * The check at the counter before goods are handed over: the buyer names an order number, or
 * pastes the receipt this phone gave them, and the cashier sees whether this phone's own book
 * says the order may be handed over. Only an order paid in full by mined payments, and not paid
 * together with other orders, passes ([CashierReceipt.available]). A pasted receipt must also name
 * a mined payment of that order, so a receipt of one order is not taken for another. Reads only
 * what the phone already holds; decided apart from Compose so it is tested on the JVM.
 */
object CashierPickup {
    sealed interface Result {
        /** No order number in the text: neither `#42`, `42`, nor a receipt. */
        data object NotAnOrder : Result

        /** This phone issued no order with that number, or it is older than the book keeps. */
        data class NoOrder(val number: Int) : Result

        /** Paid in full by mined payments: hand it over. */
        data class HandOver(val number: Int) : Result

        /** The receipt's transaction is not a mined payment of this order: do not hand it over. */
        data class ReceiptMismatch(val number: Int) : Result

        /** Paid in full, but a payment is not mined yet: wait, it may still drop out. */
        data class NotMined(val number: Int) : Result

        /** Paid in part: [missingZec] is still due, [missingKzt] at the order's rate of issue. */
        data class Underpaid(val number: Int, val missingZec: BigDecimal, val missingKzt: BigDecimal) : Result

        /** Nothing received for it yet (waiting or expired). */
        data class NotPaid(val number: Int) : Result

        /** Paid by a payment that also named other orders: how it splits is checked by hand. */
        data class CheckByHand(val number: Int) : Result
    }

    private val HASH_NUMBER = Regex("""#\s*(\d{1,9})""")
    private val BARE_NUMBER = Regex("""\d{1,9}""")
    private val SHORT_TX = Regex("""([0-9a-f]{8})(?:…|\.\.\.)([0-9a-f]{8})""")

    /** The order number [text] names: `#42` anywhere, as in a receipt, or the text is just `42`. */
    fun number(text: String): Int? {
        val trimmed = text.trim()
        val found = HASH_NUMBER.find(trimmed)?.groupValues?.get(1)
            ?: trimmed.takeIf { BARE_NUMBER.matches(it) }
        return found?.toIntOrNull()?.takeIf { it > 0 }
    }

    /** The shortened transaction ids a pasted receipt lists ([CashierReceipt.shortTxId]), as first and last 8. */
    fun receiptTxs(text: String): List<Pair<String, String>> =
        SHORT_TX.findAll(text.lowercase()).map { it.groupValues[1] to it.groupValues[2] }.toList()

    /** What the book of [orders] says about handing over the order [text] names; null for empty text. */
    fun check(text: String, orders: List<OrderState>): Result? {
        val number = number(text)
        val state = number?.let { n -> orders.firstOrNull { it.order.number == n } }
        return when {
            text.isBlank() -> null
            number == null -> Result.NotAnOrder
            state == null -> Result.NoOrder(number)
            else -> verdict(state, receiptTxs(text))
        }
    }

    private fun verdict(state: OrderState, receiptTxs: List<Pair<String, String>>): Result {
        val number = state.order.number
        return when {
            state.paidTogether -> Result.CheckByHand(number)
            state.payments.isEmpty() -> Result.NotPaid(number)
            state.status == OrderStatus.Underpaid -> {
                val missing = state.difference.stripTrailingZeros()
                Result.Underpaid(number, missing, CashierAmount.kztFor(missing, state.order.rateKztPerZec))
            }
            !state.settled -> Result.NotMined(number)
            receiptTxs.isNotEmpty() && !receiptTxs.all { tx -> state.payments.any { it.confirmed && it.matches(tx) } } ->
                Result.ReceiptMismatch(number)
            else -> Result.HandOver(number)
        }
    }

    private fun OrderPayment.matches(tx: Pair<String, String>): Boolean {
        val id = txId.lowercase()
        return id.startsWith(tx.first) && id.endsWith(tx.second)
    }
}
