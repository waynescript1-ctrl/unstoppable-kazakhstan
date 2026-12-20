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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import io.horizontalsystems.designkit.components.HSInput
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
import kotlinx.coroutines.launch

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
 * Under an overpaid order whose payments are mined: the extra not refunded yet, which this phone
 * cannot send back, with Copy for the owner who refunds it by hand from the spending wallet, and
 * the buyer's address to record the refund in [book] and copy its ZIP-321 request. Once [book]'s
 * refunds cover the extra, only *Refund requested* (or *Refunded*, once every one is confirmed
 * mined) is shown: the same overpayment is never offered twice.
 */
@Composable
internal fun RefundNote(state: OrderState, book: CashierRefundBook, onRefund: suspend (address: String) -> CashierRefund.Recorded) {
    CashierRefund.shown(state, book)?.let {
        subhead1_leah(stringResource(refundTitle(it)))
        return
    }
    val extra = CashierRefund.extra(state, book) ?: return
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
        RefundRequest(onRefund)
    }
}

/**
 * The buyer's address, and the button that records the refund and copies its request; an address
 * that is not one says so, and a refund not recorded (nothing left, the book not saved) says it failed.
 */
@Composable
private fun RefundRequest(onRefund: suspend (address: String) -> CashierRefund.Recorded) {
    var address by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    HSInput(
        value = address,
        onValueChange = { address = it },
        hint = stringResource(R.string.SwapInfo_RefundAddress),
        singleLine = true,
    )
    HSButton(
        variant = ButtonVariant.Secondary,
        size = ButtonSize.Small,
        title = stringResource(R.string.SwapInfo_RequestRefund),
        enabled = address.isNotBlank(),
        onClick = {
            scope.launch {
                when (val recorded = onRefund(address)) {
                    is CashierRefund.Recorded.Ok -> {
                        TextHelper.copyText(recorded.uri)
                        HudHelper.showSuccessMessage(view, R.string.Hud_Text_Copied)
                    }
                    CashierRefund.Recorded.BadAddress -> HudHelper.showErrorMessage(view, R.string.Send_Address_Error_InvalidAddress)
                    CashierRefund.Recorded.Failed -> HudHelper.showErrorMessage(view, R.string.WalletConnect_RequestFailedDescription)
                }
            }
        },
    )
}
