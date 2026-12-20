package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.AddressUriParser
import io.horizontalsystems.walletkit.core.utils.AddressUriResult
import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri

/**
 * The shop's own link, to post on social media or print: a ZIP-321 request with the shop's
 * shielded address and its name as the label, and nothing else (no amount, no memo, so the payer
 * types both). Fails closed like an invoice: the link is shown only after it reads back, through
 * the wallet's own parser, as exactly that. Never for a transparent address: a payment to it is
 * public, so the link is refused here too, not only by the screen's check ([CashierReceiver]).
 */
object CashierShopLink {
    /**
     * The link of [shop] to [address]; null for a transparent address, a shop name that is not
     * valid, or a link that does not read back.
     */
    fun uri(address: String, shop: String): String? {
        val built = if (address.isNotEmpty() && !ZcashRequestUri.isTransparent(address) && Aq1DonationMemo.isCampaign(shop)) {
            (ZcashRequestUri.build(address, null, null, shop) as? ZcashRequestUri.Result.Success)?.uri
        } else {
            null
        }
        return built?.takeIf { verified(it, address, shop) }
    }

    /** Whether [text] pays [address] with label [shop] and asks for no amount, memo or message. */
    fun verified(text: String, address: String, shop: String): Boolean {
        val uri = (AddressUriParser(null, null).parse(text.trim()) as? AddressUriResult.Uri)?.addressUri
        return uri != null && uri.scheme == "zcash" && address.isNotEmpty() &&
            CashierLinkCheck.sameAddress(uri.address, address) &&
            uri.amount == null && uri.memo == null && uri.message == null && uri.label == shop
    }
}
