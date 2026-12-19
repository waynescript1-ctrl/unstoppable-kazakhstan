package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.core.App
import io.horizontalsystems.walletkit.core.DebugZcashTestnetBadge
import io.horizontalsystems.walletkit.core.adapters.zcash.ZcashAdapter
import io.horizontalsystems.walletkit.entities.Wallet
import io.horizontalsystems.walletkit.modules.nav3.HSNavigation
import io.horizontalsystems.walletkit.modules.nav3.HSPage
import io.horizontalsystems.walletkit.modules.zcashmemojournal.JournalSource
import io.horizontalsystems.walletkit.modules.zcashmemojournal.JournalSources
import io.horizontalsystems.walletkit.ui.compose.components.ListEmptyView
import io.horizontalsystems.walletkit.uiv3.components.HSScaffold
import kotlinx.serialization.Serializable

@Serializable
data class ZcashCashierPage(val input: Input) : HSPage() {

    @Composable
    override fun GetContent(navigation: HSNavigation) {
        // As the memo journal: wait for the wallet's adapter instead of failing while it starts
        val lookup = { App.adapterManager.getAdapterForWallet<ZcashAdapter>(input.wallet) }
        val sources = remember(input.wallet) { JournalSources.of(App.adapterManager.adaptersReadyFlow, lookup) }
        val source by sources.collectAsState(initial = JournalSources.current(lookup))
        val appContext = LocalContext.current.applicationContext
        val filesDir = appContext.filesDir
        val voiceSettings = remember(appContext) { CashierVoicePrefs(appContext) }
        when (val current = source) {
            JournalSource.Waiting -> WaitingForAdapter(navigation)
            is JournalSource.Ready -> {
                val viewModel = viewModel<ZcashCashierViewModel>(
                    key = "cashier-${System.identityHashCode(current.adapter)}",
                    factory = ZcashCashierViewModel.Factory(current.adapter, input.wallet.coin.uid, filesDir, input.wallet.account.id, voiceSettings),
                )
                ZcashCashierScreen(navigation, viewModel)
            }
        }
    }

    @Serializable
    data class Input(val wallet: Wallet)
}

@Composable
private fun WaitingForAdapter(navigation: HSNavigation) {
    HSScaffold(
        title = DebugZcashTestnetBadge.titled(stringResource(R.string.Zcash_Cashier_Title)),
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
