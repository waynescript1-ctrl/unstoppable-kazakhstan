package io.horizontalsystems.walletkit.modules.zcashmemojournal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.core.App
import io.horizontalsystems.walletkit.core.DebugZcashTestnetBadge
import io.horizontalsystems.walletkit.core.adapters.zcash.ZcashAdapter
import io.horizontalsystems.walletkit.entities.Wallet
import io.horizontalsystems.walletkit.modules.nav3.HSNavigation
import io.horizontalsystems.walletkit.modules.nav3.HSPage
import io.horizontalsystems.walletkit.ui.compose.components.ListEmptyView
import io.horizontalsystems.walletkit.uiv3.components.HSScaffold
import kotlinx.serialization.Serializable

@Serializable
data class ZcashMemoJournalPage(val input: Input) : HSPage() {

    @Composable
    override fun GetContent(navigation: HSNavigation) {
        // Right after launch, or while the wallet reloads, the adapter does not exist yet;
        // the journal waits for it instead of failing.
        val adapter by produceState(App.adapterManager.getAdapterForWallet<ZcashAdapter>(input.wallet)) {
            App.adapterManager.adaptersReadyFlow.collect {
                value = App.adapterManager.getAdapterForWallet<ZcashAdapter>(input.wallet)
            }
        }
        val current = adapter
        if (current == null) {
            WaitingForAdapter(navigation)
        } else {
            val viewModel = viewModel<ZcashMemoJournalViewModel>(
                key = "memo-journal-${System.identityHashCode(current)}",
                factory = ZcashMemoJournalViewModel.Factory(current),
            )
            ZcashMemoJournalScreen(navigation, viewModel)
        }
    }

    @Serializable
    data class Input(val wallet: Wallet)
}

@Composable
private fun WaitingForAdapter(navigation: HSNavigation) {
    HSScaffold(
        title = DebugZcashTestnetBadge.titled(stringResource(R.string.Zcash_MemoJournal_Title)),
        onBack = navigation::removeLastOrNull,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ListEmptyView(
                text = stringResource(R.string.Transactions_WaitForSync),
                icon = R.drawable.warning_filled_24
            )
        }
    }
}
