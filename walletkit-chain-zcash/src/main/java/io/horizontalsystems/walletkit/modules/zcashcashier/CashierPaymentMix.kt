package io.horizontalsystems.walletkit.modules.zcashcashier

/**
 * How the day's paid orders were paid, for the Z-report: by one transaction, in parts (more than
 * one transaction of its own: a remainder after a short payment, or a second payment on top), or
 * together with other orders by one transaction whose split is not known. Only orders the
 * summary counts as paid ([OrderState.settled]) are counted, so the three add up to its paid
 * orders. Only mined payments count: an extra still unmined does not make an order "in parts".
 */
data class CashierPaymentMix(val onePayment: Int = 0, val inParts: Int = 0, val together: Int = 0) {
    val total: Int get() = onePayment + inParts + together

    companion object {
        fun of(orders: List<OrderState>): CashierPaymentMix {
            val paid = orders.filter { it.settled }
            val together = paid.count { it.paidTogether }
            val own = paid.filterNot { it.paidTogether }
            val inParts = own.count { state -> state.payments.filter { it.confirmed }.map { it.txId }.distinct().size > 1 }
            return CashierPaymentMix(own.size - inParts, inParts, together)
        }
    }
}
