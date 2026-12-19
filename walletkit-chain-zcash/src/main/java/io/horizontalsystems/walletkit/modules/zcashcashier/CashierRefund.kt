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
     * the split is a guess to check by hand first).
     */
    fun extra(state: OrderState): BigDecimal? =
        state.takeIf { it.status == OrderStatus.Overpaid && it.settled && !it.paidTogether }
            ?.let { (it.paid - it.order.amountZec).takeIf { extra -> extra.signum() > 0 } }
            ?.stripTrailingZeros()
}
