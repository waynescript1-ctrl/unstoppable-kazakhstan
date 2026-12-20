package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.horizontalsystems.walletkit.R

/** Why no invoice can be issued now, in the order the amount line has always checked it. */
@Composable
internal fun noInvoiceReason(uiState: ZcashCashierUiState): String = when {
    // a price far from the last order's rate of the hour is not used: no invoice
    uiState.rateJumped -> stringResource(R.string.Zcash_Cashier_RateJump)
    uiState.rateKztPerZec == null -> stringResource(R.string.Zcash_Cashier_RateUnavailable)
    // an invoice counts its time in blocks: without the chain height none is issued
    !uiState.heightKnown -> stringResource(R.string.Zcash_Cashier_NoHeight)
    // a wallet far behind would see a payment only after its invoice expired
    else -> uiState.syncLag.blocksBehind
        ?.let { stringResource(R.string.Zcash_Cashier_SyncBehind, it) }
        ?: stringResource(R.string.Zcash_Cashier_SyncUnknown)
}
