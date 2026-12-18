package io.horizontalsystems.walletkit.chain.zcash

import cash.z.ecc.android.sdk.model.ZcashNetwork
import co.electriccoin.lightwallet.client.model.LightWalletEndpoint

/**
 * Picks the Zcash network the wallet works on. It is mainnet unless a debug build is started
 * with the testnet switch (Gradle property zcashTestnet=true). A release build ignores the
 * switch whatever its value is.
 */
object ZcashNetworkSelector {

    const val TESTNET_ENDPOINT_HOST = "testnet.zec.rocks"
    const val TESTNET_ENDPOINT_PORT = 443

    fun resolve(isDebugBuild: Boolean, testnetRequested: Boolean): ZcashNetwork =
        if (isDebugBuild && testnetRequested) ZcashNetwork.Testnet else ZcashNetwork.Mainnet

    @Volatile
    var network: ZcashNetwork = ZcashNetwork.Mainnet
        private set

    val isTestnet: Boolean get() = network == ZcashNetwork.Testnet

    fun configure(isDebugBuild: Boolean, testnetRequested: Boolean) {
        network = resolve(isDebugBuild, testnetRequested)
    }

    fun testnetEndpoint() = LightWalletEndpoint(TESTNET_ENDPOINT_HOST, TESTNET_ENDPOINT_PORT, isSecure = true)
}
