package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri

/** The ZIP-321 link of an invoice: the shop's shielded address, the ZEC amount, the memo and a label. */
object CashierInvoice {
    fun label(order: ShopOrder) = "${order.shop} #${order.number}" + (order.item?.let { " · $it" } ?: "")

    /** The link, or null when the address cannot carry a memo (a transparent one). */
    fun uri(address: String, order: ShopOrder): String? =
        (ZcashRequestUri.build(address, order.amountZec, order.memo, label(order)) as? ZcashRequestUri.Result.Success)?.uri

    /**
     * Whether [uri], the link about to be shown, copied or shared for [order], reads back as
     * exactly that order paid to [address]: the last check before a QR is drawn. A link that does
     * not is never shown (fail closed).
     */
    fun verified(uri: String, address: String, order: ShopOrder): Boolean =
        CashierLinkCheck.check(uri, address, listOf(order)) == CashierLinkCheck.Result.Matches(order.number)

    /**
     * The link to show for an order: [uri] only when it passed [verified]; [failed] when it was
     * built but did not; [remainder], the verified link for what an Underpaid order still misses.
     */
    data class Shown(val uri: String?, val failed: Boolean, val remainder: String? = null)

    /** The link of [order] to [address], fail closed: one that does not read back as the order is not shown. */
    fun shown(address: String, order: ShopOrder): Shown {
        val built = uri(address, order)
        val ok = built != null && verified(built, address, order)
        return Shown(if (ok) built else null, failed = built != null && !ok)
    }
}
