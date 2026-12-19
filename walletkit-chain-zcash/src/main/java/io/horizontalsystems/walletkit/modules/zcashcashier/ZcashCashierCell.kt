package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.horizontalsystems.designkit.theme.ComposeAppTheme
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.entities.AccountType
import io.horizontalsystems.walletkit.entities.Wallet
import io.horizontalsystems.walletkit.modules.nav3.HSNavigation
import io.horizontalsystems.walletkit.uiv3.components.BoxBordered
import io.horizontalsystems.walletkit.uiv3.components.cell.CellMiddleInfo
import io.horizontalsystems.walletkit.uiv3.components.cell.CellPrimary
import io.horizontalsystems.walletkit.uiv3.components.cell.CellRightNavigation
import io.horizontalsystems.walletkit.uiv3.components.cell.hs

/**
 * The entry to the cashier on the balance page, next to the memo journal. Only a wallet made
 * from a Zcash viewing key has it: the cashier's phone holds no key that can spend.
 */
@Composable
fun ZcashCashierCell(wallet: Wallet, navigation: HSNavigation) {
    if (wallet.account.type !is AccountType.ZcashViewingKey) return
    BoxBordered(bottom = true) {
        CellPrimary(
            middle = {
                CellMiddleInfo(eyebrow = stringResource(R.string.Zcash_Cashier_Title).hs)
            },
            right = {
                CellRightNavigation(
                    subtitle = stringResource(R.string.Zcash_Cashier_Subtitle).hs(color = ComposeAppTheme.colors.leah)
                )
            },
            backgroundColor = ComposeAppTheme.colors.lawrence,
            onClick = { navigation.slideFromRight(ZcashCashierPage(ZcashCashierPage.Input(wallet))) }
        )
    }
}
