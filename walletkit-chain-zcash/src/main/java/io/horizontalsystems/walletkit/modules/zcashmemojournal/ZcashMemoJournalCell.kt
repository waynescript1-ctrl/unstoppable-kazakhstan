package io.horizontalsystems.walletkit.modules.zcashmemojournal

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.horizontalsystems.designkit.theme.ComposeAppTheme
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.entities.Wallet
import io.horizontalsystems.walletkit.modules.nav3.HSNavigation
import io.horizontalsystems.walletkit.uiv3.components.BoxBordered
import io.horizontalsystems.walletkit.uiv3.components.cell.CellMiddleInfo
import io.horizontalsystems.walletkit.uiv3.components.cell.CellPrimary
import io.horizontalsystems.walletkit.uiv3.components.cell.CellRightNavigation
import io.horizontalsystems.walletkit.uiv3.components.cell.hs

/** The entry to the memo journal on the balance page of a watch-only Zcash wallet. */
@Composable
fun ZcashMemoJournalCell(wallet: Wallet, navigation: HSNavigation) {
    if (!wallet.account.isWatchAccount) return
    BoxBordered(bottom = true) {
        CellPrimary(
            middle = {
                CellMiddleInfo(eyebrow = stringResource(R.string.Zcash_MemoJournal_Title).hs)
            },
            right = {
                CellRightNavigation(
                    subtitle = stringResource(R.string.Zcash_MemoJournal_Subtitle).hs(color = ComposeAppTheme.colors.leah)
                )
            },
            backgroundColor = ComposeAppTheme.colors.lawrence,
            onClick = { navigation.slideFromRight(ZcashMemoJournalPage(ZcashMemoJournalPage.Input(wallet))) }
        )
    }
}
