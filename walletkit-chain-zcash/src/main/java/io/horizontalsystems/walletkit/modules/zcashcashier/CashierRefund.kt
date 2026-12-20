package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal

/**
 * The extra an overpaid order received, for a refund made by hand. The cashier phone holds only a
 * viewing key and can never send, and a shielded payment carries no address to reply to: the
 * owner sends the extra from the shop's spending wallet to an address the buyer gives. Nothing is
 * ever sent on its own.
 */
object CashierRefund {
    /**
     * What came in above the invoice, in ZEC, for an order that is *Overpaid* with every payment
     * mined; null otherwise (not overpaid, not mined yet, or paid together with other orders, where
     * the split is a guess to check by hand first). An extra payment not mined yet may still drop
     * out, so there is no amount to send back until it is mined, even once the order is settled.
     */
    fun extra(state: OrderState): BigDecimal? =
        state.takeIf { it.status == OrderStatus.Overpaid && it.settled && !it.paidTogether }
            ?.takeIf { s -> s.payments.all { it.confirmed } }
            ?.let { (it.paid - it.order.amountZec).takeIf { extra -> extra.signum() > 0 } }
            ?.stripTrailingZeros()

    /**
     * The extra still to refund once [book]'s refunds of the order (any stage) are taken off:
     * null when there is none, so the screen never offers the same overpayment twice.
     */
    fun extra(state: OrderState, book: CashierRefundBook): BigDecimal? =
        extra(state)?.let { it - book.refunded(state.order) }?.takeIf { it.signum() > 0 }?.stripTrailingZeros()

    /** What an overpaid order shows once its extra is covered by refunds: asked for (or sent), or confirmed mined. */
    enum class Shown { Requested, Refunded }

    /**
     * [Shown.Refunded] once [book]'s refunds of an overpaid order cover its extra and every one of
     * them is confirmed mined; [Shown.Requested] while one is only asked for or sent; null while
     * some extra is left (or there is none).
     */
    fun shown(state: OrderState, book: CashierRefundBook): Shown? {
        val refunds = book.of(state.order)
        val covered = extra(state) != null && refunds.isNotEmpty() && extra(state, book) == null
        return when {
            !covered -> null
            refunds.all { it.stage == RefundStage.Confirmed } -> Shown.Refunded
            else -> Shown.Requested
        }
    }

    /** What recording a refund came to. */
    sealed class Recorded {
        data class Ok(val book: CashierRefundBook, val uri: String) : Recorded()

        /** The address given is not one a refund can go to. */
        object BadAddress : Recorded()

        /** No extra left to refund, or the book could not be saved: nothing was recorded. */
        object Failed : Recorded()
    }

    /**
     * Records a refund of [state]'s extra still left in [book] to [address], and gives its ZIP-321
     * request (requested now); [save] must keep the new book, or nothing counts as recorded.
     */
    fun record(state: OrderState, book: CashierRefundBook, address: String, ownAddress: String, save: (CashierRefundBook) -> Boolean): Recorded {
        val result = extra(state, book)?.let { book.request(state, address, it, System.currentTimeMillis() / MS_PER_S, ownAddress) }
        return when {
            result is CashierRefundBook.Result.Ok -> if (save(result.book)) Recorded.Ok(result.book, result.uri) else Recorded.Failed
            result is CashierRefundBook.Result.BadAddress -> Recorded.BadAddress
            else -> Recorded.Failed
        }
    }

    private const val MS_PER_S = 1000L
}
