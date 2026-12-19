package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSButton
import io.horizontalsystems.designkit.theme.ComposeAppTheme
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.helpers.HudHelper
import io.horizontalsystems.walletkit.modules.zcashmemojournal.formatZec
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.headline1_leah
import io.horizontalsystems.walletkit.ui.compose.components.headline2_leah
import io.horizontalsystems.walletkit.ui.compose.components.subhead1_leah
import io.horizontalsystems.walletkit.ui.compose.components.subhead2_grey
import io.horizontalsystems.walletkit.ui.compose.components.title3_leah
import io.horizontalsystems.walletkit.ui.helpers.TextHelper

/**
 * The screen turned to the customer: the current order alone (tenge large, ZEC below, its number,
 * the QR) or *Paid*. No balance, history or other order is drawn; Back returns to the cashier.
 */
@Composable
internal fun CustomerDisplayScreen(display: CashierCustomerDisplay.Display, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    KeepScreenOn()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ComposeAppTheme.colors.tyler)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        // the words in Kazakh, then Russian, whatever the app's language; the amounts once
        bilingual(R.string.Zcash_Cashier_Order, display.number).forEach { subhead1_leah(it + (display.item?.let { item -> " · $item" } ?: "")) }
        headline1_leah(formatKzt(display.amountKzt))
        headline2_leah(formatZec(display.amountZec))
        val uri = display.uri
        if (uri != null) {
            InvoiceQr(uri, stringResource(R.string.Zcash_Cashier_QrDescription, display.number))
            bilingual(R.string.Zcash_Cashier_CustomerView_Scan).forEach { body_leah(it) }
            bilingual(R.string.Zcash_Cashier_FeeHint).forEach { caption_grey(it) }
        } else if (display.paid) {
            title3_leah(
                text = "✓ " + bilingual(R.string.Zcash_Cashier_Paid).joinToString(" / "),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
        HSButton(
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
            title = stringResource(R.string.Zcash_Cashier_CustomerView_Back),
            onClick = onBack,
        )
    }
}

/**
 * Under an overpaid order whose payments are mined: the extra, which this phone cannot send back,
 * with Copy for the owner who refunds it by hand from the spending wallet.
 */
@Composable
internal fun RefundNote(state: OrderState) {
    val extra = CashierRefund.extra(state) ?: return
    val view = LocalView.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        subhead1_leah(stringResource(R.string.Zcash_Cashier_Refund_Title, formatZec(extra)))
        subhead2_grey(stringResource(R.string.Zcash_Cashier_Refund_Description))
        HSButton(
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
            title = stringResource(R.string.Zcash_Cashier_Refund_Copy),
            onClick = {
                TextHelper.copyText(extra.toPlainString())
                HudHelper.showSuccessMessage(view, R.string.Hud_Text_Copied)
            },
        )
    }
}
