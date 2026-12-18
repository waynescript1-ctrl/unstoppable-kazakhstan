package io.horizontalsystems.walletkit.modules.receive

import io.horizontalsystems.marketkit.models.BlockchainType
import io.horizontalsystems.walletkit.entities.AccountType

/**
 * Whether Receive offers Set Amount, the payment request. A request is a link built from a receive
 * address and needs no spending key. A Zcash viewing key (UFVK) derives its own receive addresses,
 * so a fund that keeps only its viewing key on the phone still issues donation requests, with the
 * campaign field, and watches the donations arrive in the memo journal. Other watch accounts keep
 * the plain address, as upstream shows it.
 */
object ReceiveRequestGate {
    fun canBuildRequest(accountType: AccountType, blockchainType: BlockchainType): Boolean =
        !accountType.isWatchAccountType ||
            (accountType is AccountType.ZcashViewingKey && blockchainType == BlockchainType.Zcash)
}
