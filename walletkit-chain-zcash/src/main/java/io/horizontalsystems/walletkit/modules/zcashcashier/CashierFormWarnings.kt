package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.ui.compose.components.caption_lucian

/** True when at least one red line is shown above the cashier's form. */
internal val ZcashCashierUiState.hasFormWarnings: Boolean
    get() = addressPublic || ledgerDamaged || saveFailed || clockAhead

/**
 * The red lines above the form: each says why invoices are blocked or orders may be lost.
 * Emits one Column, and nothing at all when no line is shown, so the form keeps its spacing.
 */
@Composable
internal fun CashierFormWarnings(uiState: ZcashCashierUiState) {
    if (!uiState.hasFormWarnings) return
    // same gap as between the form's own fields
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (uiState.addressPublic) {
            // blocking: no invoice is issued to an address whose payments are public
            caption_lucian(
                text = stringResource(R.string.Zcash_Cashier_PublicAddress),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
        if (uiState.ledgerDamaged) {
            // never silent: the numbers start again at 1 and the earlier orders are not listed
            caption_lucian(
                text = stringResource(R.string.Zcash_Cashier_LedgerDamaged),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (uiState.saveFailed) {
            // never silent: an order that was not saved is gone after a restart
            caption_lucian(
                text = stringResource(R.string.Zcash_Cashier_NotSaved),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
        if (uiState.clockAhead) {
            caption_lucian(
                text = stringResource(R.string.Zcash_Cashier_CheckDate),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
