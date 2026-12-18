package io.horizontalsystems.walletkit.chain.zcash

import cash.z.ecc.android.sdk.model.ZcashNetwork
import org.junit.Assert.assertEquals
import org.junit.Test

class ZcashNetworkSelectorTest {
    @Test
    fun debugBuildWithSwitchUsesTestnet() =
        assertEquals(ZcashNetwork.Testnet, ZcashNetworkSelector.resolve(true, true))

    @Test
    fun debugBuildWithoutSwitchUsesMainnet() =
        assertEquals(ZcashNetwork.Mainnet, ZcashNetworkSelector.resolve(true, false))

    @Test
    fun releaseBuildIgnoresSwitch() =
        assertEquals(ZcashNetwork.Mainnet, ZcashNetworkSelector.resolve(false, true))
}
