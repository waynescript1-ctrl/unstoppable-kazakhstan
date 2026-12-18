package io.horizontalsystems.walletkit.modules.receive

import io.horizontalsystems.marketkit.models.BlockchainType
import io.horizontalsystems.walletkit.entities.AccountType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiveRequestGateTest {

    private val viewingKey = AccountType.ZcashViewingKey("uview1fundkey", 3_100_000)
    private val mnemonic = AccountType.Mnemonic(List(12) { "abandon" }, "")

    @Test
    fun zcashViewingKeyBuildsZcashRequests() {
        assertTrue(ReceiveRequestGate.canBuildRequest(viewingKey, BlockchainType.Zcash))
    }

    @Test
    fun walletWithKeysBuildsRequestsOnEveryChain() {
        assertTrue(ReceiveRequestGate.canBuildRequest(mnemonic, BlockchainType.Zcash))
        assertTrue(ReceiveRequestGate.canBuildRequest(mnemonic, BlockchainType.Bitcoin))
        assertTrue(ReceiveRequestGate.canBuildRequest(mnemonic, BlockchainType.Ethereum))
    }

    @Test
    fun otherWatchAccountsKeepThePlainAddress() {
        assertFalse(ReceiveRequestGate.canBuildRequest(AccountType.EvmAddress("0x0000000000000000000000000000000000000001"), BlockchainType.Ethereum))
        assertFalse(ReceiveRequestGate.canBuildRequest(AccountType.TonAddress("UQ0000"), BlockchainType.Ton))
    }

    @Test
    fun viewingKeyGivesNoRequestOnAnotherChain() {
        assertFalse(ReceiveRequestGate.canBuildRequest(viewingKey, BlockchainType.Bitcoin))
    }
}
