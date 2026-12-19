package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.HSInput
import io.horizontalsystems.designkit.components.InputState
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_lucian
import io.horizontalsystems.walletkit.ui.compose.components.subhead2_grey

/**
 * A pasted link checked against this wallet's address and the ledger's orders: a link that pays
 * another address, or changes an order, is shown as a red warning that stays while it is pasted.
 */
@Composable
internal fun LinkCheck(text: String, result: CashierLinkCheck.Result?, onChange: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        body_leah(stringResource(R.string.Zcash_Cashier_CheckLink_Title))
        HSInput(
            value = text,
            onValueChange = onChange,
            hint = stringResource(R.string.Zcash_Cashier_CheckLink_Hint),
            state = if (result.isWarning()) InputState.Error else InputState.Default,
            description = stringResource(R.string.Zcash_Cashier_CheckLink_Description),
            singleLine = true,
        )
        result?.let { LinkCheckResult(it) }
    }
}

private fun CashierLinkCheck.Result?.isWarning() =
    this != null && this !is CashierLinkCheck.Result.Matches && this !is CashierLinkCheck.Result.Remainder

@Composable
private fun LinkCheckResult(result: CashierLinkCheck.Result) {
    val text = when (result) {
        CashierLinkCheck.Result.NotALink -> stringResource(R.string.Zcash_Cashier_CheckLink_Invalid)
        CashierLinkCheck.Result.OtherAddress -> stringResource(R.string.Zcash_Cashier_CheckLink_OtherAddress)
        CashierLinkCheck.Result.AddressNotReady -> stringResource(R.string.Zcash_Cashier_CheckLink_AddressNotReady)
        CashierLinkCheck.Result.NoOrder -> stringResource(R.string.Zcash_Cashier_CheckLink_NoOrder)
        is CashierLinkCheck.Result.Changed -> stringResource(R.string.Zcash_Cashier_CheckLink_Changed, result.number)
        is CashierLinkCheck.Result.Matches -> stringResource(R.string.Zcash_Cashier_CheckLink_Matches, result.number)
        is CashierLinkCheck.Result.Remainder -> stringResource(R.string.Zcash_Cashier_CheckLink_Remainder, result.number)
    }
    val live = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
    if (result is CashierLinkCheck.Result.Matches || result is CashierLinkCheck.Result.Remainder) {
        subhead2_grey(text = text, modifier = live)
    } else {
        caption_lucian(text = text, modifier = live)
    }
}
