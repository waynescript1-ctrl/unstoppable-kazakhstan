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

    /** True once [book]'s refunds of an overpaid order cover its extra: shown *Refunded*, not *Overpaid*. */
    fun refunded(state: OrderState, book: CashierRefundBook): Boolean =
        extra(state) != null && book.of(state.order).isNotEmpty() && extra(state, book) == null
}
