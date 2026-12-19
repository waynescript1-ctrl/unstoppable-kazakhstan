package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.AddressUriParser
import io.horizontalsystems.walletkit.core.utils.AddressUriResult
import io.horizontalsystems.walletkit.entities.AddressUri
import java.math.BigDecimal
import java.util.Locale

/**
 * Whether a payment link really is one of this cashier's invoices: the guard against a swapped QR
 * or link (a sticker over the screen, a link edited in a chat). Fails closed: only a link that
 * pays exactly this wallet's address the exact amount and memo of an order passes, or the exact
 * amount an Underpaid order still misses with that order's memo.
 */
object CashierLinkCheck {
    sealed interface Result {
        /** Not a `zcash:` link the wallet accepts (refused by the ZIP-321 rules, or not a link). */
        data object NotALink : Result

        /** Pays another address than this cashier's: never to be shown or paid. */
        data object OtherAddress : Result

        /** This wallet's own address is not known yet, so no link can be checked against it: refused. */
        data object AddressNotReady : Result

        /** Pays this cashier and names order [number], but its amount or memo is not the order's. */
        data class Changed(val number: Int) : Result

        /** Pays this cashier, but names no order of this phone's ledger. */
        data object NoOrder : Result

        /** Exactly the invoice of order [number]: this address, its amount, its memo. */
        data class Matches(val number: Int) : Result

        /** Exactly what Underpaid order [number] still misses: this address, that amount, its memo. */
        data class Remainder(val number: Int) : Result
    }

    /**
     * [text] checked against [ownAddress], this wallet's cashier address, and the ledger's [orders];
     * [remainders] is what each Underpaid order still misses, by number ([CashierRemainder.of]).
     */
    fun check(text: String, ownAddress: String, orders: List<ShopOrder>, remainders: Map<Int, BigDecimal> = emptyMap()): Result {
        val uri = parse(text.trim())
        val memo = uri?.memo
        val parts = memo?.let { OrderMemo.parse(it) }
        val order = parts?.let { p -> orders.firstOrNull { it.shop == p.shop && it.code == p.code } }
        val amount = (uri?.amount as? AddressUri.Amount.Decimals)?.value
        return when {
            uri == null -> Result.NotALink
            ownAddress.isEmpty() -> Result.AddressNotReady
            !sameAddress(uri.address, ownAddress) -> Result.OtherAddress
            order == null -> Result.NoOrder
            memo != order.memo || amount == null -> Result.Changed(order.number)
            amount.compareTo(order.amountZec) == 0 -> Result.Matches(order.number)
            remainders[order.number]?.let { amount.compareTo(it) == 0 } == true -> Result.Remainder(order.number)
            else -> Result.Changed(order.number)
        }
    }

    /**
     * [address] is [own]: the same text, or, for a bech32 address (Unified or Sapling), the same
     * address written all in capitals, as an alphanumeric QR code carries it. Bech32 refuses mixed
     * case, and a transparent (base58) address is case-sensitive: neither is ever matched loosely.
     */
    fun sameAddress(address: String, own: String): Boolean =
        address == own ||
            (bech32Prefixes.any { own.startsWith(it) } && address == address.uppercase(Locale.ROOT) && address.lowercase(Locale.ROOT) == own)

    private val bech32Prefixes = listOf("u1", "utest1", "zs1", "ztestsapling1")

    private fun parse(text: String): AddressUri? =
        text.takeIf { it.isNotEmpty() }
            ?.let { AddressUriParser(null, null).parse(it) as? AddressUriResult.Uri }
            ?.addressUri
            ?.takeIf { it.scheme == SCHEME }

    private const val SCHEME = "zcash"
}
