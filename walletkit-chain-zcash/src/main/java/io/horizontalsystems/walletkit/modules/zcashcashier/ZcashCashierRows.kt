package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSIconButton
import io.horizontalsystems.designkit.theme.ComposeAppTheme
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.core.App
import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.helpers.HudHelper
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalExport
import io.horizontalsystems.walletkit.modules.zcashmemojournal.formatZec
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.captionSB_leah
import io.horizontalsystems.walletkit.ui.compose.components.subhead1_leah
import io.horizontalsystems.walletkit.ui.compose.components.subhead2_grey
import io.horizontalsystems.walletkit.ui.compose.components.subhead2_leah
import io.horizontalsystems.walletkit.ui.helpers.TextHelper
import java.math.BigDecimal

// The cashier's lists: the day's figures, the orders and the payments no order claims

@Composable
internal fun DaySummary(uiState: ZcashCashierUiState, exportTitle: String, onTotalsHiddenChange: (Boolean) -> Unit, onExport: () -> Unit) {
    val summary = uiState.summary
    val hidden = uiState.totalsHidden
    val view = LocalView.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ComposeAppTheme.colors.lawrence)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                caption_grey(stringResource(R.string.Zcash_Cashier_Today, uiState.date.toString()))
                subhead1_leah(CashierTotals.shown(stringResource(R.string.Zcash_Cashier_PaidOf, summary.paidOrders, summary.orders), hidden))
                PaymentMixLines(summary.mix, hidden)
            }
            DayTotals(summary, hidden) { onTotalsHiddenChange(false) }
            HSIconButton(
                modifier = Modifier.padding(start = 12.dp),
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                icon = painterResource(if (hidden) R.drawable.eye_off_24 else R.drawable.eye_on_24),
                contentDescription = stringResource(if (hidden) R.string.Zcash_Cashier_ShowTotals else R.string.Zcash_Cashier_HideTotals),
                onClick = { onTotalsHiddenChange(!hidden) },
            )
            HSIconButton(
                modifier = Modifier.padding(start = 12.dp),
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                icon = painterResource(R.drawable.share_24),
                contentDescription = exportTitle,
                enabled = summary.orders > 0 || summary.unmatched > 0,
                onClick = onExport,
            )
        }
        // times, not amounts: shown while the totals are hidden too
        summary.hours?.let { caption_grey(stringResource(R.string.Zcash_Cashier_ShiftHours, it.firstText, it.lastText)) }
        CashierReconcileLine(summary.reconciliation, hidden)
        uiState.exportSha256?.let { sha256 ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.Button_Copy), role = Role.Button) {
                        TextHelper.copyText(sha256)
                        HudHelper.showSuccessMessage(view, R.string.Hud_Text_Copied)
                    }
            ) {
                caption_grey(stringResource(R.string.Zcash_Cashier_ZReportHash))
                subhead2_leah(MemoJournalExport.shortHash(sha256))
            }
        }
    }
}

/** The day's tenge and ZEC totals; masked while hidden, and a tap on the mask shows them. */
@Composable
private fun DayTotals(summary: CashierSummary, hidden: Boolean, onShow: () -> Unit) {
    val hiddenWords = stringResource(R.string.Zcash_Cashier_TotalsHidden)
    val modifier = if (hidden) {
        Modifier
            .clickable(onClickLabel = stringResource(R.string.Zcash_Cashier_ShowTotals), role = Role.Button, onClick = onShow)
            .clearAndSetSemantics { contentDescription = hiddenWords }
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.End) {
        subhead1_leah(CashierTotals.shown(formatKzt(summary.paidKzt), hidden))
        caption_grey(CashierTotals.shown(formatZec(summary.paidZec), hidden))
    }
}

@Composable
internal fun OrderRow(state: OrderState, selected: Boolean, tipHeight: Long?, refund: CashierRefund.Shown? = null, onTap: () -> Unit) {
    val order = state.order
    val kzt = formatKzt(order.amountKzt)
    val zec = formatZec(order.amountZec)
    val blocks = blockLine(CashierBlocks.progress(state, tipHeight))
    val refundedWord = refund?.let { stringResource(refundTitle(it)) }
    val label = listOfNotNull(CashierA11y.orderLabel(state, kzt, zec, formatZec(state.paid), a11yWords()), refundedWord, blocks).joinToString(", ")
    val showLabel = stringResource(R.string.Zcash_Cashier_ShowInvoice)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) ComposeAppTheme.colors.blade else Color.Transparent)
            .clickable(onClickLabel = showLabel, role = Role.Button, onClick = onTap)
            // one TalkBack stop that reads the whole order as a sentence
            .clearAndSetSemantics {
                contentDescription = label
                onClick(label = showLabel) { onTap(); true }
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            subhead1_leah(stringResource(R.string.Zcash_Cashier_Order, order.number) + " · " + kzt)
            caption_grey(listOfNotNull(order.item, zec).joinToString(" · "))
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StatusLine(state, refund = refund)
            if (state.status == OrderStatus.Underpaid || state.status == OrderStatus.Overpaid) {
                caption_grey(stringResource(R.string.Zcash_Cashier_Received, formatZec(state.paid)))
            }
            blocks?.let { caption_grey(it) }
        }
    }
}

/** The status badge and, under it, what the cashier must know before handing over the goods. */
@Composable
internal fun StatusLine(state: OrderState, modifier: Modifier = Modifier, refund: CashierRefund.Shown? = null) {
    val color = if (refund != null) ComposeAppTheme.colors.grey else when (state.status) {
        OrderStatus.Paid -> if (state.confirmed) ComposeAppTheme.colors.remus else ComposeAppTheme.colors.jacob
        OrderStatus.Underpaid, OrderStatus.Overpaid -> ComposeAppTheme.colors.lucian
        OrderStatus.Waiting, OrderStatus.Expired -> ComposeAppTheme.colors.grey
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(color)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            // the check mark is for the eye only: TalkBack reads the row label, which says "Paid";
            // a payment not mined yet is "waiting for confirmation", with no check mark
            // an overpayment whose refund is requested or confirmed is no longer shown as Overpaid
            captionSB_leah(refund?.let { stringResource(refundTitle(it)) } ?: (statusTitle(state) + if (state.settled) " ✓" else ""))
        }
        val notes = listOfNotNull(
            stringResource(R.string.Zcash_Cashier_Unconfirmed).takeIf { state.payments.isNotEmpty() && !state.confirmed && !state.awaitingConfirmation },
            stringResource(R.string.Zcash_Cashier_Late).takeIf { state.late },
            stringResource(R.string.Zcash_Cashier_PaidTwice).takeIf { state.paidTwice },
            stringResource(R.string.Zcash_Cashier_PaidInParts).takeIf { state.paidInParts },
            stringResource(R.string.Zcash_Cashier_PaidTogether).takeIf { state.paidTogether },
        )
        if (notes.isNotEmpty()) caption_grey(notes.joinToString(" · "))
    }
}

@Composable
internal fun UnmatchedRow(payment: UnmatchedPayment) {
    val reason = stringResource(
        when (payment.reason) {
            UnmatchedReason.UnknownOrder -> R.string.Zcash_Cashier_UnknownOrder
            UnmatchedReason.WrongShop -> R.string.Zcash_Cashier_WrongShop
            UnmatchedReason.NoOrderMemo -> R.string.Zcash_Cashier_NoOrderMemo
            UnmatchedReason.ShopNotSet -> R.string.Zcash_Cashier_ShopNotSet
        }
    )
    val amount = formatZec(payment.amount)
    val pending = if (payment.confirmed) null else stringResource(R.string.Zcash_Cashier_Unconfirmed)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            subhead1_leah("+$amount")
            pending?.let { caption_grey(it) }
        }
        subhead2_grey(reason)
        val names = listOfNotNull(payment.shop, payment.code?.let(Aq1DonationMemo::displayCode)).joinToString(" · ")
        if (names.isNotEmpty()) caption_grey(names)
        caption_grey(payment.txId, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun SectionHeader(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(ComposeAppTheme.colors.lawrence)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
    ) {
        caption_grey(title)
    }
}

/** *Refund requested* until every refund of the order is confirmed mined, then *Refunded*. */
internal fun refundTitle(shown: CashierRefund.Shown): Int = when (shown) {
    CashierRefund.Shown.Requested -> R.string.Zcash_Cashier_RefundRequested
    CashierRefund.Shown.Refunded -> R.string.SwapInfo_StatusRefunded
}

@Composable
private fun statusTitle(state: OrderState): String = stringResource(
    if (state.awaitingConfirmation) {
        R.string.Zcash_Cashier_AwaitingConfirmation
    } else {
        when (state.status) {
            OrderStatus.Waiting -> R.string.Zcash_Cashier_Waiting
            OrderStatus.Expired -> R.string.Zcash_Cashier_Expired
            OrderStatus.Paid -> R.string.Zcash_Cashier_Paid
            OrderStatus.Underpaid -> R.string.Zcash_Cashier_Underpaid
            OrderStatus.Overpaid -> R.string.Zcash_Cashier_Overpaid
        }
    }
)

/** The words of [CashierA11y] in the app's language. */
@Composable
private fun a11yWords(): CashierA11y.Words {
    val resources = LocalContext.current.resources
    return CashierA11y.Words(
        order = { resources.getString(R.string.Zcash_Cashier_Order, it) },
        status = { status ->
            resources.getString(
                when (status) {
                    OrderStatus.Waiting -> R.string.Zcash_Cashier_Waiting
                    OrderStatus.Expired -> R.string.Zcash_Cashier_Expired
                    OrderStatus.Paid -> R.string.Zcash_Cashier_Paid
                    OrderStatus.Underpaid -> R.string.Zcash_Cashier_Underpaid
                    OrderStatus.Overpaid -> R.string.Zcash_Cashier_Overpaid
                }
            )
        },
        awaitingConfirmation = resources.getString(R.string.Zcash_Cashier_AwaitingConfirmation),
        unconfirmed = resources.getString(R.string.Zcash_Cashier_Unconfirmed),
        late = resources.getString(R.string.Zcash_Cashier_Late),
        paidTwice = resources.getString(R.string.Zcash_Cashier_PaidTwice),
        paidTogether = resources.getString(R.string.Zcash_Cashier_PaidTogether),
        paidInParts = resources.getString(R.string.Zcash_Cashier_PaidInParts),
        received = { resources.getString(R.string.Zcash_Cashier_Received, it) },
    )
}

internal const val TENGE = "₸"

internal fun formatKzt(value: BigDecimal): String = App.numberFormatter.formatFiatFull(value, TENGE)

/** "paid · confirmations: 3 · block 3 000 002" or "blocks left: about 7 (~9 min)"; null while not known. */
@Composable
private fun blockLine(progress: CashierBlocks.Progress?): String? = when (progress) {
    null -> null
    is CashierBlocks.Progress.Confirmed -> stringResource(R.string.Zcash_Cashier_Confirmations, progress.confirmations, progress.block)
    is CashierBlocks.Progress.Left -> stringResource(R.string.Zcash_Cashier_BlocksLeft, progress.blocks, progress.minutes)
}
