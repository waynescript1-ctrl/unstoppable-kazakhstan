package io.horizontalsystems.walletkit.modules.send.address

import io.horizontalsystems.walletkit.core.title
import io.horizontalsystems.walletkit.core.utils.AddressUriParser
import io.horizontalsystems.walletkit.core.utils.AddressUriResult
import io.horizontalsystems.walletkit.core.utils.ToncoinUriParser
import io.horizontalsystems.walletkit.entities.AddressUri
import io.horizontalsystems.walletkit.modules.address.AddressValidationException
import io.horizontalsystems.marketkit.models.BlockchainType

class AddressExtractor(
    private val blockchainType: BlockchainType,
    private val addressUriParser: AddressUriParser,
) {
    fun extractAddressFromUri(text: String): String {
        if (blockchainType == BlockchainType.Ton && text.contains("//")) {
            ToncoinUriParser.getAddress(text)?.let { address ->
                return address
            }
        }
        when (val result = addressUriParser.parse(text)) {
            is AddressUriResult.Uri -> {
                return result.addressUri.address
            }

            AddressUriResult.InvalidBlockchainType -> {
                throw AddressValidationException.Invalid(Throwable("Invalid Blockchain Type"), blockchainType.title)
            }

            AddressUriResult.InvalidTokenType -> {
                throw AddressValidationException.Invalid(Throwable("Invalid Token Type"), blockchainType.title)
            }

            AddressUriResult.NoUri, AddressUriResult.WrongUri -> {
                return text
            }
        }
    }

    /**
     * The amount and memo of a Zcash payment link entered as the recipient, read by the same
     * parser a link scanned from the balance screen goes through, so a pasted link fills the send
     * form as a scanned one does. Null for anything that is not a link that parser accepts (a
     * plain address, another chain, a link it refuses): then nothing but the address is taken.
     */
    fun linkPrefill(text: String): LinkPrefill? {
        val uri = if (blockchainType == BlockchainType.Zcash) {
            (addressUriParser.parse(text) as? AddressUriResult.Uri)?.addressUri
        } else {
            null
        }
        return uri?.let { LinkPrefill(it.amount, it.memo) }
    }
}

/** What a payment link entered as the recipient carries besides its address. */
data class LinkPrefill(val amount: AddressUri.Amount?, val memo: String?)
