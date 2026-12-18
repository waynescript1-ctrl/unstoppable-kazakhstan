package io.horizontalsystems.walletkit.modules.zcashmemojournal

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import io.horizontalsystems.walletkit.entities.Wallet
import io.horizontalsystems.walletkit.modules.nav3.HSNavigation
import io.horizontalsystems.walletkit.modules.nav3.HSPage
import kotlinx.serialization.Serializable

@Serializable
data class ZcashMemoJournalPage(val input: Input) : HSPage() {

    @Composable
    override fun GetContent(navigation: HSNavigation) {
        val viewModel = viewModel<ZcashMemoJournalViewModel>(factory = ZcashMemoJournalViewModel.Factory(input.wallet))
        ZcashMemoJournalScreen(navigation, viewModel)
    }

    @Serializable
    data class Input(val wallet: Wallet)
}
