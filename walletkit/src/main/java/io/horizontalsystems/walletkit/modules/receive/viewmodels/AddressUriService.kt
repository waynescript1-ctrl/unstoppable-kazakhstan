package io.horizontalsystems.walletkit.modules.receive.viewmodels

import io.horizontalsystems.walletkit.core.ServiceState
import io.horizontalsystems.walletkit.core.chainId
import io.horizontalsystems.walletkit.core.factories.uriScheme
import io.horizontalsystems.walletkit.core.isEvm
import io.horizontalsystems.walletkit.core.utils.AddressUriParser
import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import io.horizontalsystems.walletkit.entities.AddressUri
import io.horizontalsystems.marketkit.models.Token
import io.horizontalsystems.marketkit.models.BlockchainType
import io.horizontalsystems.marketkit.models.TokenType
import java.math.BigDecimal

class AddressUriService(val token: Token) : ServiceState<AddressUriService.State>() {
    private var address = ""
    private var amount: BigDecimal? = null
    private var memo: String? = null
    private var label: String? = null
    private var uri = ""
    private val parser = AddressUriParser(token.blockchainType, token.type)

    override fun createState() = State(uri = uri)

    fun setAddress(address: String) {
        this.address = address

        refreshUri()

        emitState()
    }

    fun setAmount(amount: BigDecimal?) {
        this.amount = amount

        refreshUri()

        emitState()
    }

    fun setZcashRequest(amount: BigDecimal?, memo: String?, label: String?) {
        this.amount = amount
        this.memo = memo
        this.label = label

        refreshUri()

        emitState()
    }

    private fun refreshUri() {
        val tmpAmount = amount

        if (token.blockchainType == BlockchainType.Zcash) {
            // ZIP-321 link; a request that cannot be built (memo too long, memo to a transparent
            // address) falls back to the plain address
            val result = ZcashRequestUri.build(address, tmpAmount, memo, label)
            uri = (result as? ZcashRequestUri.Result.Success)?.uri ?: address
            return
        }

        uri = if (tmpAmount == null || tmpAmount <= BigDecimal.ZERO) {
            address
        } else {
            val addressUri = AddressUri(token.blockchainType.uriScheme ?: "")
            //if blockchainType of token is EVM we need to attach chainId with prefix @ after address
            //else we should use old method to add Field.BlockchainUid parameter
            var address = this.address
            if (token.blockchainType.isEvm) {
                // attach chain id after address with '@' prefix
                address += token.blockchainType.chainId?.let { "@${it}" }
            } else {
                addressUri.parameters[AddressUri.Field.BlockchainUid] = token.blockchainType.uid
            }

            addressUri.address = address

            addressUri.parameters[AddressUri.Field.amountField(token.blockchainType)] = tmpAmount.toString()
            if (token.type !is TokenType.Derived && token.type !is TokenType.AddressTyped) {
                addressUri.parameters[AddressUri.Field.TokenUid] = token.type.id
            }

            parser.uri(addressUri)
        }
    }

    data class State(
        val uri: String,
    )
}
