package io.horizontalsystems.walletkit.core.managers

import android.content.Context
import cash.z.ecc.android.sdk.model.BlockHeight
import cash.z.ecc.android.sdk.model.ZcashNetwork
import io.horizontalsystems.walletkit.chain.zcash.ZcashNetworkSelector
import kotlinx.coroutines.runBlocking

class ZcashBirthdayProvider(
    private val context: Context,
) {
    fun getLatestCheckpointBlockHeight(): Long {
        val walletBirthday = runBlocking {
            BlockHeight.ofLatestCheckpoint(context, ZcashNetworkSelector.network)
        }
        return walletBirthday.value
    }
}
