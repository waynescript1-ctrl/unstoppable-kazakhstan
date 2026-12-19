package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri

/** The ZIP-321 link of an invoice: the shop's shielded address, the ZEC amount, the memo and a label. */
object CashierInvoice {
    fun label(order: ShopOrder) = "${order.shop} #${order.number}"

    /** The link, or null when the address cannot carry a memo (a transparent one). */
    fun uri(address: String, order: ShopOrder): String? =
        (ZcashRequestUri.build(address, order.amountZec, order.memo, label(order)) as? ZcashRequestUri.Result.Success)?.uri
}
