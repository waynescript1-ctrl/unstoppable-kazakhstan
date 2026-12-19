package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSButton
import io.horizontalsystems.designkit.components.HSInput
import io.horizontalsystems.designkit.components.InputState
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.subhead1_leah
import kotlinx.coroutines.launch

/** The shop's minimum invoice in tenge; empty for none. */
@Composable
internal fun MinimumField(text: String, invalid: Boolean, onChange: (String) -> Unit) {
    HSInput(
        value = text,
        onValueChange = onChange,
        hint = stringResource(R.string.Zcash_Cashier_Minimum),
        state = if (invalid) InputState.Error else InputState.Default,
        description = stringResource(if (invalid) R.string.Zcash_Cashier_AmountInvalid else R.string.Zcash_Cashier_MinimumDescription),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        trailing = { subhead1_leah(TENGE) },
    )
}

/** The shop's own verified link (address and name only), as a QR code on request, with Copy and Share. */
@Composable
internal fun ShopLinkCard(uri: String, shop: String) {
    var qrShown by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        subhead1_leah(stringResource(R.string.Zcash_Cashier_ShopLink))
        caption_grey(stringResource(R.string.Zcash_Cashier_ShopLinkDescription))
        if (qrShown) InvoiceQr(uri, stringResource(R.string.Zcash_Cashier_ShopLinkQr, shop))
        HSButton(
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
            title = stringResource(if (qrShown) R.string.Zcash_Cashier_Receipt_HideQr else R.string.Zcash_Cashier_Receipt_ShowQr),
            onClick = { qrShown = !qrShown },
        )
        LinkButtons(uri)
    }
}

/**
 * The day's figures for the accountant as one QR code, built when asked: no address, memo, code or
 * txid. A code shown is dropped once the day's [summary] changes, so it never shows older figures.
 */
@Composable
internal fun ShiftQrCard(summary: CashierSummary, onBuild: suspend () -> String) {
    val scope = rememberCoroutineScope()
    var payload by remember(summary) { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        subhead1_leah(stringResource(R.string.Zcash_Cashier_ShiftQr))
        caption_grey(stringResource(R.string.Zcash_Cashier_ShiftQrDescription))
        payload?.let {
            InvoiceQr(it, stringResource(R.string.Zcash_Cashier_ShiftQr))
            body_leah(it)
        }
        HSButton(
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
            enabled = summary.orders > 0 || payload != null,
            title = stringResource(if (payload == null) R.string.Zcash_Cashier_Receipt_ShowQr else R.string.Zcash_Cashier_Receipt_HideQr),
            onClick = {
                if (payload != null) payload = null else scope.launch { payload = onBuild() }
            },
        )
    }
}
