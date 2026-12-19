package io.horizontalsystems.walletkit.modules.zcashcashier

import android.content.Context
import android.content.Intent
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.alexzhirkevich.qrose.options.QrErrorCorrectionLevel
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSButton
import io.horizontalsystems.designkit.components.HSInput
import io.horizontalsystems.designkit.components.InputState
import io.horizontalsystems.designkit.theme.ComposeAppTheme
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.core.App
import io.horizontalsystems.walletkit.core.DebugZcashTestnetBadge
import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.helpers.HudHelper
import io.horizontalsystems.walletkit.modules.nav3.HSNavigation
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalCsvShare
import io.horizontalsystems.walletkit.modules.zcashmemojournal.formatZec
import io.horizontalsystems.walletkit.ui.compose.components.HsDivider
import io.horizontalsystems.walletkit.ui.compose.components.HsSwitch
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.caption_lucian
import io.horizontalsystems.walletkit.ui.compose.components.subhead1_leah
import io.horizontalsystems.walletkit.ui.compose.components.subhead2_grey
import io.horizontalsystems.walletkit.ui.helpers.TextHelper
import io.horizontalsystems.walletkit.uiv3.components.HSScaffold
import kotlinx.coroutines.launch
import java.io.IOException
import java.math.BigDecimal

@Composable
internal fun ZcashCashierScreen(navigation: HSNavigation, viewModel: ZcashCashierViewModel) {
    val uiState = viewModel.uiState
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    // local state, not the ViewModel's: a second tap in the same frame cannot issue a second order
    var issueEnabled by remember { mutableStateOf(true) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val voiceState = cashierVoice(uiState.announce, uiState.toAnnounce, viewModel::onAnnounced)
    var customerView by rememberSaveable { mutableStateOf(false) }
    // only the current order, and only while it waits with a verified link or has settled
    val display = CashierCustomerDisplay.of(uiState.current, uiState.currentUri)
    SignalFlash(uiState.toSignal, viewModel::onSignaled) {
        if (customerView && display != null) CustomerDisplayScreen(display) { customerView = false } else HSScaffold(
        title = DebugZcashTestnetBadge.titled(stringResource(R.string.Zcash_Cashier_Title)),
        onBack = navigation::removeLastOrNull,
    ) {
        CashierList(
            uiState = uiState,
            listState = listState,
            form = {
                // the typed amount, or a tapped product: one issue at a time either way
                val onIssue: (CashierProduct?) -> Unit = { product ->
                    issueEnabled = false
                    scope.launch {
                        try {
                            if (viewModel.issue(product)) showNewInvoice(focusManager, keyboard, listState)
                        } finally {
                            issueEnabled = true
                        }
                    }
                }
                Forms(
                    uiState = uiState,
                    voiceState = voiceState,
                    issueEnabled = issueEnabled,
                    onIssue = onIssue,
                    onShopChange = viewModel::onShopChange,
                    onAmountChange = viewModel::onAmountChange,
                    onMinimumChange = viewModel::onMinimumChange,
                    onTipChange = viewModel::onTipChange,
                    onAnnounceChange = viewModel::onAnnounceChange,
                    onSignalChange = viewModel::onSignalChange,
                    onProduct = viewModel::onProduct,
                    onRefresh = viewModel::onRefreshRates,
                )
            },
            onExport = { exportTitle ->
                scope.launch {
                    exportZReport(context, view, viewModel.zReport(), uiState.zReportFileName, exportTitle)
                        ?.let(viewModel::onExported)
                }
            },
            onOrderTap = viewModel::onOrderTap,
            onLinkCheckChange = viewModel::onLinkCheckChange,
            onCustomerView = { customerView = true }.takeIf { display != null },
            onShiftQr = viewModel::shiftReport,
            onTotalsHiddenChange = viewModel::onTotalsHiddenChange,
        )
    } }
}

/** The issue form for a typed amount, then the product list. */
@Composable
private fun Forms(
    uiState: ZcashCashierUiState,
    voiceState: SpeakerState?,
    issueEnabled: Boolean,
    onIssue: (CashierProduct?) -> Unit,
    onShopChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onMinimumChange: (String) -> Unit,
    onTipChange: (Int) -> Unit,
    onAnnounceChange: (Boolean) -> Unit,
    onSignalChange: (Boolean) -> Unit,
    onProduct: (ProductAction) -> Boolean,
    onRefresh: () -> Unit,
) {
    Column {
        ShiftCheck(uiState, voiceState)
        IssueForm(
            uiState = uiState,
            onShopChange = onShopChange,
            onAmountChange = onAmountChange,
            onMinimumChange = onMinimumChange,
            onTipChange = onTipChange,
            voiceState = voiceState,
            onAnnounceChange = onAnnounceChange,
            onSignalChange = onSignalChange,
            issueEnabled = issueEnabled && uiState.canIssue,
            onIssue = { onIssue(null) },
            onRefresh = onRefresh,
        )
        ProductList(
            products = uiState.products,
            sellEnabled = issueEnabled && uiState.canIssueProduct,
            // a product whose invoice (tip included) is below the shop's minimum cannot be sold
            sellable = { CashierAmount.sellable(it, uiState.tipPercent, uiState.minKzt) },
            onSell = onIssue,
            onProduct = onProduct,
        )
    }
}

@Composable
private fun CashierList(
    uiState: ZcashCashierUiState,
    listState: LazyListState,
    form: @Composable () -> Unit,
    onExport: (title: String) -> Unit,
    onOrderTap: (Int) -> Unit,
    onLinkCheckChange: (String) -> Unit,
    onCustomerView: (() -> Unit)?,
    onShiftQr: suspend () -> String,
    onTotalsHiddenChange: (Boolean) -> Unit,
) {
    LazyColumn(state = listState) {
        item { form() }
        uiState.current?.let { current ->
            item { HsDivider() }
            item { CurrentInvoice(current, uiState, onCustomerView) }
        }
        item { HsDivider() }
        item { LinkCheck(uiState.linkCheckText, uiState.linkCheck, onLinkCheckChange) }
        uiState.shopLink?.let { link ->
            item { HsDivider() }
            item { ShopLinkCard(link, uiState.shopInput) }
        }
        item { HsDivider() }
        item {
            val exportTitle = stringResource(R.string.Zcash_Cashier_ZReport)
            DaySummary(uiState, exportTitle, onTotalsHiddenChange) { onExport(exportTitle) }
        }
        // the shift QR carries the day's totals: not offered while they are hidden
        if (!uiState.totalsHidden) item { ShiftQrCard(uiState.summary, onShiftQr) }
        item { HsDivider() }
        if (uiState.orders.isEmpty()) {
            item {
                subhead2_grey(
                    text = stringResource(R.string.Zcash_Cashier_NoOrders),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
        items(uiState.orders, key = { "order:" + it.order.number }) { state ->
            OrderRow(state, selected = state.order.number == uiState.current?.order?.number, tipHeight = uiState.tipHeight) {
                onOrderTap(state.order.number)
            }
            HsDivider()
        }
        if (uiState.unmatched.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.Zcash_Cashier_Unmatched)) }
            items(uiState.unmatched, key = { "unmatched:" + it.txId + it.code }) { payment ->
                UnmatchedRow(payment)
                HsDivider()
            }
        }
    }
}

/** The red lines above the form: each says why invoices are blocked or orders may be lost. */
@Composable
private fun FormWarnings(uiState: ZcashCashierUiState) {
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

@Composable
private fun IssueForm(
    uiState: ZcashCashierUiState,
    onShopChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onMinimumChange: (String) -> Unit,
    onTipChange: (Int) -> Unit,
    voiceState: SpeakerState?,
    onAnnounceChange: (Boolean) -> Unit,
    onSignalChange: (Boolean) -> Unit,
    issueEnabled: Boolean,
    onIssue: () -> Unit,
    onRefresh: () -> Unit,
) {
    val shopError = uiState.shopInput.isNotBlank() && !Aq1DonationMemo.isCampaign(Aq1DonationMemo.normalizeCampaign(uiState.shopInput))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ComposeAppTheme.colors.lawrence)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FormWarnings(uiState)
        HSInput(
            value = uiState.shopInput,
            onValueChange = onShopChange,
            hint = stringResource(R.string.Zcash_Cashier_ShopHint),
            state = if (shopError) InputState.Error else InputState.Default,
            description = stringResource(if (shopError) R.string.Zcash_Cashier_ShopInvalid else R.string.Zcash_Cashier_ShopDescription),
            singleLine = true,
        )
        MinimumField(uiState.minimumText, uiState.minimumInvalid, onMinimumChange)
        HSInput(
            value = uiState.amountText,
            onValueChange = onAmountChange,
            hint = stringResource(R.string.Zcash_Cashier_AmountHint),
            description = amountDescription(uiState),
            state = if (uiState.amountCheck in AMOUNT_ERRORS) InputState.Error else InputState.Default,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            trailing = { subhead1_leah(TENGE) },
        )
        RateSourceLine(uiState.priceTime, uiState.rateLoadedAtMs, uiState.canRefresh, onRefresh)
        // before the QR: the tip goes into this invoice's amount, for a typed amount or a product
        TipRow(uiState.tipPercent, uiState.tipKzt, uiState.totalKzt, onTipChange)
        HSButton(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.Zcash_Cashier_Issue, uiState.nextNumber),
            enabled = issueEnabled,
            onClick = onIssue,
        )
        AnnounceSwitch(uiState.announce, voiceState, onAnnounceChange)
        SignalSwitch(uiState.signal, onSignalChange)
    }
}

/** "Announce payments aloud", and a note when the phone has no voice the cashier can use. */
@Composable
private fun AnnounceSwitch(on: Boolean, voiceState: SpeakerState?, onChange: (Boolean) -> Unit) {
    val noVoice = on && voiceState is SpeakerState.Ready && voiceState.language == null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            body_leah(stringResource(R.string.Zcash_Cashier_Announce))
            if (noVoice) {
                caption_lucian(stringResource(R.string.Zcash_Cashier_AnnounceNoVoice))
            } else {
                caption_grey(stringResource(R.string.Zcash_Cashier_AnnounceDescription))
            }
        }
        Spacer(Modifier.width(12.dp))
        HsSwitch(checked = on, onCheckedChange = null)
    }
}

/** Under the amount: its ZEC at the current rate, or why there is none. */
@Composable
private fun amountDescription(uiState: ZcashCashierUiState): String {
    val rate = uiState.rateKztPerZec
    return when {
        // a typed amount that cannot be an invoice says why, whatever else is missing
        uiState.amountCheck == CashierAmount.Check.Invalid -> stringResource(R.string.Zcash_Cashier_AmountInvalid)
        uiState.amountCheck == CashierAmount.Check.TooSmall -> stringResource(R.string.Zcash_Cashier_AmountTooSmall)
        uiState.amountCheck == CashierAmount.Check.BelowMinimum ->
            stringResource(R.string.Zcash_Cashier_BelowMinimum, formatKzt(uiState.minKzt ?: BigDecimal.ZERO))
        rate == null -> stringResource(R.string.Zcash_Cashier_RateUnavailable)
        // an invoice counts its time in blocks: without the chain height none is issued
        !uiState.heightKnown -> stringResource(R.string.Zcash_Cashier_NoHeight)
        else -> {
            val rateText = stringResource(R.string.Zcash_Cashier_Rate, formatKzt(rate))
            val rounded = if (uiState.previewRoundedUp) ", " + stringResource(R.string.Zcash_Cashier_RoundedUp) else ""
            uiState.previewZec?.let { "≈ ${formatZec(it)}$rounded · $rateText" } ?: rateText
        }
    }
}

@Composable
private fun CurrentInvoice(state: OrderState, uiState: ZcashCashierUiState, onCustomerView: (() -> Unit)?) {
    val order = state.order
    val uri = uiState.currentUri
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        subhead1_leah(stringResource(R.string.Zcash_Cashier_Order, order.number) + " · " + formatKzt(order.amountKzt))
        subhead2_grey(listOfNotNull(order.item, formatZec(order.amountZec)).joinToString(" · "))
        order.tipKzt?.let { caption_grey(stringResource(R.string.Zcash_Cashier_TipLine, formatKzt(it))) }
        StatusLine(state, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        // always shown: Paid comes only from the wallet's own received notes (CashierMatch.state)
        caption_grey(stringResource(R.string.Zcash_Cashier_NoScreenshots))
        // paid and mined: the buyer's receipt (no address, no memo), before the link of the invoice
        ReceiptCard(state)
        RefundNote(state)
        RemainderNote(state, uiState.currentRemainderUri)
        onCustomerView?.let {
            HSButton(title = stringResource(R.string.Zcash_Cashier_CustomerView), size = ButtonSize.Small, onClick = it)
        }
        if (uri == null) {
            caption_lucian(
                text = stringResource(
                    when {
                        uiState.currentLinkFailed -> R.string.Zcash_Cashier_LinkCheckFailed
                        !uiState.heightKnown -> R.string.Zcash_Cashier_NoHeight
                        else -> R.string.Zcash_Cashier_NoLink
                    }
                ),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
            return@Column
        }
        if (state.status == OrderStatus.Waiting) {
            KeepScreenOn()
            InvoiceQr(uri, stringResource(R.string.Zcash_Cashier_QrDescription, order.number))
            caption_grey(stringResource(R.string.Zcash_Cashier_FeeHint))
        }
        caption_grey(stringResource(R.string.Zcash_Cashier_InvoiceCode, Aq1DonationMemo.displayCode(order.code)))
        LinkButtons(uri)
    }
}

@Composable
internal fun InvoiceQr(uri: String, description: String) {
    val painter = rememberQrCodePainter(uri) {
        errorCorrectionLevel = QrErrorCorrectionLevel.MediumHigh
    }
    Box(
        modifier = Modifier
            .size(240.dp)
            .clip(RoundedCornerShape(16.dp))
            // a QR code is read dark on white, in the dark theme too
            .background(Color.White)
            .padding(12.dp)
    ) {
        Image(
            painter = painter,
            contentDescription = description,
            contentScale = ContentScale.FillWidth,
        )
    }
}

/**
 * The speech engine, only while this screen is open and the switch is on; null when off. The
 * orders [toAnnounce] stay queued in the ViewModel until [onAnnounce] reports them said, so one that
 * settles while the engine starts or another screen is in front is said when this one can speak.
 */
@Composable
private fun cashierVoice(on: Boolean, toAnnounce: List<OrderState>, onAnnounce: (String) -> Unit): SpeakerState? {
    if (!on) return null
    val speaker = rememberCashierSpeaker(App.languageManager.currentLanguage)
    val state = speaker.state
    LaunchedEffect(speaker, state, toAnnounce) {
        if (state is SpeakerState.Ready) toAnnounce.forEach { speaker.announce(it, onAnnounce) }
    }
    return state
}

/** The keyboard would cover the new invoice's QR code: hidden, and the list scrolled to the invoice. */
private suspend fun showNewInvoice(focusManager: FocusManager, keyboard: SoftwareKeyboardController?, listState: LazyListState) {
    focusManager.clearFocus()
    keyboard?.hide()
    listState.animateScrollToItem(CURRENT_INVOICE_ITEM)
}

private val AMOUNT_ERRORS = setOf(CashierAmount.Check.Invalid, CashierAmount.Check.TooSmall, CashierAmount.Check.BelowMinimum)

// the form, the divider, then the invoice just issued
private const val CURRENT_INVOICE_ITEM = 2

/** Writes and shares the Z-report; returns the SHA-256 of the file, or null when it could not be written. */
private suspend fun exportZReport(context: Context, view: View, csv: String, fileName: String, title: String): String? =
    try {
        val export = MemoJournalCsvShare.write(context, csv, fileName)
        context.startActivity(MemoJournalCsvShare.chooser(export, title))
        export.sha256
    } catch (_: IOException) {
        HudHelper.showErrorMessage(view, R.string.Zcash_MemoJournal_ExportFailed)
        null
    }

