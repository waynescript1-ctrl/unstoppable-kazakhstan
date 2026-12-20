package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSButton
import io.horizontalsystems.walletkit.R

/** The half-year draft of form 910.00 for the accountant, shared like the Z-report with its short text. */
@Composable
internal fun TaxDraftButton(onExport: (title: String, words: CashierTaxDraft.Words) -> Unit) {
    val title = stringResource(R.string.Zcash_Cashier_TaxDraft)
    val context = LocalContext.current
    HSButton(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        variant = ButtonVariant.Secondary,
        size = ButtonSize.Small,
        title = title,
        onClick = {
            onExport(title) { period, income, sales, refunds, rate, tax, ipn, social, from, to ->
                context.getString(R.string.Zcash_Cashier_TaxDraftSummary, period, income, sales, refunds, rate, tax, ipn, social, from, to)
            }
        },
    )
}
