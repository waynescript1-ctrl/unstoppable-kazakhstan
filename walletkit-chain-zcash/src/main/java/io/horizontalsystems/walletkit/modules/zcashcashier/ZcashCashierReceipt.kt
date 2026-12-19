package io.horizontalsystems.walletkit.modules.zcashcashier

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSButton
import io.horizontalsystems.designkit.theme.ComposeAppTheme
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.helpers.HudHelper
import io.horizontalsystems.walletkit.ui.helpers.TextHelper
import io.horizontalsystems.walletkit.modules.zcashmemojournal.formatZec
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.subhead1_leah
import java.time.ZoneId

/**
 * The buyer's receipt under an order that was paid and mined: its text, Share (the system share
 * sheet, as the invoice link is shared) and a QR code of the same text for the buyer's camera.
 * Nothing is shown for an order that has no receipt ([CashierReceipt.available]).
 */
@Composable
internal fun ReceiptCard(state: OrderState) {
    val context = LocalContext.current
    val words = CashierReceipt.Words(
        title = stringResource(R.string.Zcash_Cashier_Receipt_Title),
        order = { context.getString(R.string.Zcash_Cashier_Order, it) },
        paid = { context.getString(R.string.Zcash_Cashier_Receipt_Paid, it) },
        transaction = { context.getString(R.string.Zcash_Cashier_Receipt_Tx, it) },
        mined = { context.getString(R.string.Zcash_Cashier_Receipt_Mined, it) },
        tip = { context.getString(R.string.Zcash_Cashier_TipLine, it) },
        block = { context.getString(R.string.Zcash_Cashier_Receipt_Block, it) },
    )
    val text = CashierReceipt.text(state, words, ::formatKzt, ::formatZec, ZoneId.systemDefault()) ?: return
    val shareTitle = stringResource(R.string.Button_Share)
    var qrShown by rememberSaveable(state.order.number) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ComposeAppTheme.colors.lawrence)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        subhead1_leah(stringResource(R.string.Zcash_Cashier_Receipt_Title))
        body_leah(text)
        caption_grey(stringResource(R.string.Zcash_Cashier_Receipt_Description))
        if (qrShown) {
            InvoiceQr(text, stringResource(R.string.Zcash_Cashier_Receipt_QrDescription, state.order.number))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HSButton(
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                title = shareTitle,
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(send, shareTitle))
                },
            )
            HSButton(
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                title = stringResource(if (qrShown) R.string.Zcash_Cashier_Receipt_HideQr else R.string.Zcash_Cashier_Receipt_ShowQr),
                onClick = { qrShown = !qrShown },
            )
        }
    }
}

/** Copy and Share of an invoice's verified link. */
@Composable
internal fun LinkButtons(uri: String) {
    val view = LocalView.current
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.Button_Share)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HSButton(
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
            title = stringResource(R.string.Button_Copy),
            onClick = {
                TextHelper.copyText(uri)
                HudHelper.showSuccessMessage(view, R.string.Hud_Text_Copied)
            },
        )
        HSButton(
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
            title = shareTitle,
            onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, uri)
                }
                context.startActivity(Intent.createChooser(send, shareTitle))
            },
        )
    }
}
