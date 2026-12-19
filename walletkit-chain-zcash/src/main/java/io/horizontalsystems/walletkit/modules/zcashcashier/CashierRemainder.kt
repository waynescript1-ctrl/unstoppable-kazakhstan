package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import java.math.BigDecimal

/**
 * What an *Underpaid* order still misses, and a link for exactly that: this wallet's address, the
 * missing ZEC and the order's own memo, so the matcher adds the second payment to the first
 * ([CashierMatch.state] sums every payment of an order). Fails closed like an invoice: the link is
 * shown only after it reads back as the remainder of that order ([CashierLinkCheck.Result.Remainder]).
 * The remainder is priced at the order's rate of issue; a payment after the invoice expired is
 * marked late as any other.
 */
object CashierRemainder {
    /** The ZEC still missing; null unless the order is Underpaid and paid by its own payments only. */
    fun missing(state: OrderState): BigDecimal? =
        state.takeIf { it.status == OrderStatus.Underpaid && !it.paidTogether }
            ?.difference
            ?.takeIf { it.signum() > 0 }
            ?.stripTrailingZeros()

    /** [missing] in tenge at the order's rate of issue, for the "≈" line. */
    fun missingKzt(state: OrderState): BigDecimal? = missing(state)?.let { CashierAmount.kztFor(it, state.order.rateKztPerZec) }

    /** The remainders of [orders] by order number: what [CashierLinkCheck] accepts as a remainder link. */
    fun of(orders: List<OrderState>): Map<Int, BigDecimal> =
        orders.mapNotNull { state -> missing(state)?.let { state.order.number to it } }.toMap()

    /** The link for the remainder of [state] to [address], or null: nothing missing, or it does not read back. */
    fun uri(address: String, state: OrderState): String? {
        val missing = missing(state) ?: return null
        val built = (ZcashRequestUri.build(address, missing, state.order.memo, CashierInvoice.label(state.order)) as? ZcashRequestUri.Result.Success)?.uri
        return built?.takeIf {
            CashierLinkCheck.check(it, address, listOf(state.order), mapOf(state.order.number to missing)) ==
                CashierLinkCheck.Result.Remainder(state.order.number)
        }
    }
}
