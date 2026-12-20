package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.horizontalsystems.marketkit.models.CoinPrice
import io.horizontalsystems.walletkit.core.AdapterState
import io.horizontalsystems.walletkit.core.App
import io.horizontalsystems.walletkit.core.ViewModelUiState
import io.horizontalsystems.walletkit.core.adapters.zcash.ZcashAdapter
import io.horizontalsystems.walletkit.core.adapters.zcash.ZcashNu8
import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

data class ZcashCashierUiState(
    val shopInput: String,
    val shopValid: Boolean,
    val amountText: String,
    /** The tip chosen for the next invoice, in percent (0: none). */
    val tipPercent: Int,
    /** The typed amount with that tip, its ZEC at the current rate and what the line under it says. */
    val typed: CashierAmount.Preview,
    val rateKztPerZec: BigDecimal?,
    /** When the last price was priced (epoch seconds) and the tenge rate loaded (epoch ms): what the rate line tells. */
    val priceTime: Long?,
    val rateLoadedAtMs: Long?,
    /** A refresh of the price may be asked now: at most one every [CashierRefresh.SECONDS]. */
    val canRefresh: Boolean,
    /** What the shift check reads: the chain tip, the newest block with a time, the tenge rate, the sync. */
    val tipHeight: Long?,
    val newestBlock: CashierShiftCheck.Block?,
    val tengeRateUsable: Boolean,
    val synced: Boolean,
    /** How far the wallet's scan lags behind the network; too far (or unknown) and no invoice is issued. */
    val syncLag: CashierSyncLag,
    val nextNumber: Int,
    val canIssue: Boolean,
    val current: OrderState?,
    /** The current order's link, only once it read back as exactly that order paid to this wallet. */
    val currentUri: String?,
    /** The link for what the current order still misses, only once it read back as exactly that. */
    val currentRemainderUri: String?,
    /** The link was built but did not pass that check, so it is not shown. */
    val currentLinkFailed: Boolean,
    /** What the cashier pasted to check, and what the check says; null while nothing is pasted. */
    val linkCheckText: String,
    val linkCheck: CashierLinkCheck.Result?,
    val orders: List<OrderState>,
    val unmatched: List<UnmatchedPayment>,
    val summary: CashierSummary,
    val date: LocalDate,
    val zReportFileName: String,
    val exportSha256: String?,
    val announce: Boolean,
    /** Orders that settled while this screen watched and are not said yet; empty when the voice is off. */
    val toAnnounce: List<OrderState>,
    /** The quiet signal (vibration and a flash) is on, and the orders it has not signalled yet. */
    val signal: Boolean,
    /** "Hide totals": the day's totals and the shift QR are masked ([CashierTotals]). */
    val totalsHidden: Boolean = false,
    val toSignal: List<OrderState>,
    /** The shop's minimum invoice as typed, the minimum kept (null: none), and whether the typed one is no valid amount. */
    val minimumText: String,
    val minKzt: BigDecimal?,
    /** The new ZEC price is over twice or under half the last order's rate of the hour ([CashierRateJump]): not used. */
    val rateJumped: Boolean = false,
    /** The shop's own link (address and name, no amount, no memo), only once it read back as exactly that. */
    val shopLink: String?,
    /** The shop's product list; a tap on one issues its order. */
    val products: List<CashierProduct>,
    /** Orders can be issued now (shop, rate and block height known), for the typed amount or a product. */
    val canIssueProduct: Boolean,
    /** The wallet's address has no shielded receiver: payments to it are public, so no invoice is issued. */
    val addressPublic: Boolean,
    /** The saved ledger could not be read: it was kept aside and numbering started again. */
    val ledgerDamaged: Boolean,
    /** The phone's date is far past the newest order: no old order was dropped; the date may be wrong. */
    val clockAhead: Boolean,
    /** The last change could not be saved: orders issued since are lost if the app is closed. */
    val saveFailed: Boolean = false,
    /** The shop's refunds: an overpaid order whose extra they cover shows *Refund requested* (*Refunded* once every refund is confirmed) and offers no second refund. */
    val refunds: CashierRefundBook = CashierRefundBook(),
) {
    val amountKzt: BigDecimal? get() = typed.amountKzt
    val tipKzt: BigDecimal? get() = typed.tipKzt
    val totalKzt: BigDecimal? get() = typed.totalKzt
    val previewZec: BigDecimal? get() = typed.zec

    /** The wallet knows the chain tip: an invoice counts its time in blocks from it. */
    val heightKnown: Boolean get() = tipHeight != null

    /** The typed minimum is no valid amount. */
    val minimumInvalid: Boolean get() = minimumText.isNotBlank() && CashierAmount.parseKzt(minimumText) == null

    /** [previewZec] was rounded up to the next zatoshi: worth a little more than the tenge typed. */
    val previewRoundedUp: Boolean get() = typed.roundedUp

    /** What the typed amount allows at the current rate: the line under the amount tells why there is no invoice. */
    val amountCheck: CashierAmount.Check get() = typed.check
}

/** What the cashier does to the product list. */
sealed interface ProductAction {
    data class Add(val name: String, val priceText: String) : ProductAction
    data class Remove(val name: String) : ProductAction
}

/**
 * The cashier of a watch-only Zcash wallet: issues tenge invoices as ZIP-321 requests with an
 * invoice memo, and matches the wallet's incoming transactions to them. It reads the memo
 * journal of the wallet and never asks for a spending key: the wallet has none.
 */
// one screen's ViewModel: each user action is its own entry point
@Suppress("TooManyFunctions")
class ZcashCashierViewModel(
    private val adapter: ZcashAdapter,
    private val coinUid: String,
    private val store: CashierLedgerStore,
    private val refundStore: CashierRefundBookStore,
    private val voiceSettings: CashierVoiceSettings,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModelUiState<ZcashCashierUiState>() {
    private val mutex = Mutex()
    private val saveMutex = Mutex()

    @Volatile
    private var ledger = CashierLedger()

    @Volatile
    private var refundBook = CashierRefundBook()
    private var shopInput = ""
    private var amountText = ""
    private var tipPercent = 0
    private var minimumText = ""
    private var linkCheckText = ""
    private var price: CoinPrice? = null
    private var entries = emptyList<MemoJournalEntry>()
    private var tipHeight: Long? = null
    private var newestBlock: CashierShiftCheck.Block? = null
    private var currentNumber: Int? = null
    private var exportSha256: String? = null
    private var refreshedAt = 0L

    // nothing is written before the saved ledger is read: an early save would overwrite it
    private var loaded = false
    private var ledgerDamaged = false
    private var clockAhead = false

    // null until checked: no invoice is issued before the address is known to be shielded
    private var addressShielded: Boolean? = null

    // the voice listens only once the ledger and the journal were both read: before that, an
    // order paid long ago would look as if it had just turned Paid
    private var entriesLoaded = false
    private val announcer = CashierAnnouncer()
    private val alerts = CashierAlerts()

    init {
        viewModelScope.launch {
            // checked before the first state, so an invoice's link is never shown for a public address
            addressShielded = withContext(Dispatchers.IO) {
                CashierReceiver.isShielded(adapter.receiveAddress, ZcashNu8::hasShieldedReceiver)
            }
            val saved = withContext(Dispatchers.IO) { store.load() }
            refundBook = withContext(Dispatchers.IO) { refundStore.load() }
            // a clock that jumped far ahead would drop every order: then nothing is dropped
            clockAhead = saved.clockLooksAhead(now())
            ledger = saved.pruneAt(now())
            shopInput = ledger.shop
            minimumText = ledger.minKzt?.let { OrderMemo.plainKzt(it) }.orEmpty()
            ledgerDamaged = store.damaged
            loaded = true
            currentNumber = ledger.orders.lastOrNull()?.takeIf { CashierDay.of(it.issuedAt, zone) == CashierDay.of(now(), zone) }?.number
            emitState()
            // the journal is read once the ledger is: which payments to read depends on its orders
            adapter.memoJournal.changedFlow
                .onStart { emit(Unit) }
                .debounce(300)
                .collect {
                    // every incoming payment since the oldest order kept, not the journal's newest rows
                    val since = CashierJournal.since(ledger.orders, now())
                    entries = withContext(Dispatchers.Default) { adapter.memoJournal.cashierEntries(since) }
                    newestBlock = withContext(Dispatchers.Default) { adapter.memoJournal.newestBlock() }
                    tipHeight = adapter.memoJournal.tipHeight
                    entriesLoaded = true
                    emitState()
                }
        }
        viewModelScope.launch {
            // the price known now, then every new one; a missing price keeps the last
            App.marketKit.coinPriceObservable(TAG, coinUid, KZT)
                .onStart { App.marketKit.coinPrice(coinUid, KZT)?.let { emit(it) } }
                .collect {
                    price = it
                    emitState()
                }
        }
        // the shift check shows whether the wallet is synced
        viewModelScope.launch {
            adapter.balanceStateUpdatedFlow.collect { emitState() }
        }
        // the announce queue ages with time alone (orders expire with blocks, which the journal flow brings)
        viewModelScope.launch {
            while (true) {
                delay(TICK_MS)
                emitState()
            }
        }
    }

    fun onShopChange(value: String) {
        if (!loaded) return
        shopInput = value
        val shop = Aq1DonationMemo.normalizeCampaign(value)
        if (Aq1DonationMemo.isCampaign(shop) && shop != ledger.shop) {
            ledger = ledger.withShop(shop)
            save()
        }
        emitState()
    }

    fun onAmountChange(value: String) {
        amountText = value
        emitState()
    }

    /** The shop's minimum invoice as typed: kept once it is blank (no minimum) or a valid amount. */
    fun onMinimumChange(value: String) {
        if (!loaded) return
        minimumText = value
        ledger.withMinimum(value)?.takeIf { it.minKzt != ledger.minKzt }?.let {
            ledger = it
            save()
        }
        emitState()
    }

    /** The day's figures and the Z-report's hash for the accountant's QR code, built off the main thread. */
    suspend fun shiftReport(): String {
        val now = now()
        val book = CashierDay.book(ledger, entries, now, zone, tipHeight)
        val date = CashierDay.of(now, zone)
        val hours = CashierShiftHours.of(ledger.orders, date, zone)
        // a tenge rate more than a day old: its day on a last line
        val rateMs = App.marketKit.fallbackRateLoadedAt(KZT)
        return withContext(Dispatchers.Default) {
            CashierRateAge.withLine(CashierShiftQr.of(ledger.shop.ifEmpty { "shop" }, date, book, hours), rateMs, now * 1000)
        }
    }

    /** The tip for the next invoice, in percent: one of [CashierTip.PERCENTS]; anything else is ignored. */
    fun onTipChange(percent: Int) {
        if (percent in CashierTip.PERCENTS) tipPercent = percent
        emitState()
    }

    /**
     * Issues the next order at the current rate, for [product] when one was tapped (its price, its
     * name in the label) or else for the amount typed; false when it cannot.
     */
    suspend fun issue(product: CashierProduct? = null): Boolean = mutex.withLock {
        // a wallet far behind would see the payment only after the invoice expired: fails closed
        if (!loaded || addressShielded != true || adapter.syncLag.tooFarBehind) return false
        val base = product?.priceKzt ?: CashierAmount.parseKzt(amountText) ?: return false
        // the invoice is for the price and the tip together; the memo names that total
        val amount = CashierTip.total(base, tipPercent) ?: return false
        val tip = CashierTip.of(base, tipPercent)
        val currentRate = usableRate(price, now(), ledger.orders) ?: return false
        // the invoice's time is counted in blocks from the tip known now; without one, no invoice
        val height = adapter.memoJournal.tipHeight ?: return false
        var issued: Pair<CashierLedger, ShopOrder>? = null
        // a new random code; retried in the unlikely case it is already taken
        repeat(CODE_ATTEMPTS) {
            if (issued == null) issued = ledger.issue(amount, currentRate, Aq1DonationMemo.newDonorCode(), now(), height, product?.name, tip)
        }
        val (next, order) = issued ?: return false
        ledger = next
        currentNumber = order.number
        if (product == null) amountText = ""
        // a tip is chosen for one customer: the next invoice starts without one
        tipPercent = 0
        save()
        emitState()
        true
    }

    /**
     * Records a refund of order [number]'s extra (what is left of it after earlier refunds) to the
     * buyer's [address] ([CashierRefund.record]): its ZIP-321 request, for the owner to open in the
     * shop's spending wallet, or why nothing was recorded (a bad address; no extra left, or the
     * book not saved). A refund is never offered twice.
     */
    suspend fun refund(number: Int, address: String): CashierRefund.Recorded = mutex.withLock {
        val state = CashierDay.book(ledger, entries, now(), zone, tipHeight).orders.firstOrNull { it.order.number == number }
        val recorded = state?.let { s ->
            withContext(Dispatchers.IO) { CashierRefund.record(s, refundBook, address, adapter.receiveAddress, refundStore::save) }
        } ?: CashierRefund.Recorded.Failed
        if (recorded is CashierRefund.Recorded.Ok) {
            refundBook = recorded.book
            emitState()
        }
        recorded
    }

    /** Adds or removes a product; false when an added one is not valid (name, price, a name taken, a full list). */
    fun onProduct(action: ProductAction): Boolean {
        val next = if (!loaded) {
            null
        } else {
            when (action) {
                is ProductAction.Add -> ledger.withProduct(action.name, action.priceText)
                is ProductAction.Remove -> ledger.withoutProduct(action.name)
            }
        }
        if (next != null) {
            ledger = next
            save()
            emitState()
        }
        return next != null
    }

    fun onAnnounceChange(on: Boolean) {
        voiceSettings.set(ledger.shop, on)
        emitState()
    }

    /** The order with invoice [code] was said aloud (or cannot be said on this phone). */
    fun onAnnounced(code: String) {
        alerts.said(code)
        emitState()
    }

    /** "Hide totals" on the cashier screen, kept per shop. */
    fun onTotalsHiddenChange(hidden: Boolean) {
        voiceSettings.setTotalsHidden(ledger.shop, hidden)
        emitState()
    }

    fun onSignalChange(on: Boolean) {
        voiceSettings.setSignal(ledger.shop, on)
        emitState()
    }

    /** The phone vibrated and the screen flashed for the order with invoice [code]. */
    fun onSignaled(code: String) {
        alerts.signaled(code)
        emitState()
    }

    /**
     * Asks for a new price through the wallet's usual path (`MarketKitWrapper.refreshCoinPrices`:
     * the price server, and the National Bank only when its saved rate is older than 12 hours).
     * No other server is asked; a tap within [CashierRefresh.SECONDS] of the last one does nothing.
     */
    fun onRefreshRates() {
        val now = now()
        if (!CashierRefresh.allowed(now, refreshedAt)) return
        refreshedAt = now
        viewModelScope.launch(Dispatchers.IO) { App.marketKit.refreshCoinPrices(KZT) }
        emitState()
    }

    fun onLinkCheckChange(value: String) {
        linkCheckText = value
        emitState()
    }

    fun onOrderTap(number: Int) {
        currentNumber = number
        emitState()
    }

    /** The Z-report of today with its records line, built off the main thread. */
    suspend fun zReport(): ZReportExport {
        val book = CashierDay.book(ledger, entries, now(), zone, tipHeight)
        val (rateMs, nowMs) = App.marketKit.fallbackRateLoadedAt(KZT) to System.currentTimeMillis()
        return withContext(Dispatchers.Default) {
            ZReportExport(CashierZReport.build(book), CashierRateAge.withLine(CashierZReport.recordsLine(book), rateMs, nowMs))
        }
    }

    /** The draft of form 910.00 for the half-year of today, with its short text and file name, built off the main thread. */
    suspend fun taxDraft(words: CashierTaxDraft.Words): Pair<ZReportExport, String> {
        // read here, built off the main thread
        val kept = ledger
        val refunds = refundBook
        val seen = entries
        val at = now()
        return withContext(Dispatchers.Default) {
            val period = TaxHalfYear.of(CashierDay.of(at, zone))
            val draft = CashierTaxDraft.build(kept, refunds, seen, period, at, zone)
            ZReportExport(CashierTaxDraftCsv.build(draft), CashierTaxDraft.summary(draft, words)) to
                CashierTaxDraft.fileName(kept.shop.ifEmpty { "shop" }, period)
        }
    }

    fun onExported(sha256: String) {
        exportSha256 = sha256
        emitState()
    }

    private fun save() {
        val snapshot = ledger
        viewModelScope.launch(Dispatchers.IO) {
            // saves may start out of order; only the newest ledger is written, and last
            val failedBefore = store.saveFailed
            saveMutex.withLock { if (snapshot === ledger) store.trySave(snapshot) }
            // never silent: an order that was not saved is gone after a restart
            if (store.saveFailed != failedBefore) emitState()
        }
    }

    override fun createState(): ZcashCashierUiState {
        val now = now()
        val currentRate = usableRate(price, now, ledger.orders)
        val typed = CashierAmount.preview(amountText, tipPercent, currentRate, ledger.minKzt)
        val shopValid = Aq1DonationMemo.isCampaign(ledger.shop) && Aq1DonationMemo.normalizeCampaign(shopInput) == ledger.shop
        val date = CashierDay.of(now, zone)
        val book = CashierDay.book(ledger, entries, now, zone, tipHeight)
        val current = book.orders.firstOrNull { it.order.number == currentNumber }
        val (announce, signal) = voiceSettings.isOn(ledger.shop) to voiceSettings.isSignalOn(ledger.shop)
        val (address, syncLag) = adapter.receiveAddress to adapter.syncLag
        // no invoice to a public address, with an unknown tip (its time is in blocks) or far behind the network
        val issuable = addressShielded == true && tipHeight != null && !syncLag.tooFarBehind
        val link = current?.let { linkOf(it, address) }
        queueSettled(book.orders, now, announce, signal)
        return ZcashCashierUiState(
            shopInput = shopInput,
            shopValid = shopValid,
            amountText = amountText,
            tipPercent = tipPercent,
            typed = typed,
            rateKztPerZec = currentRate,
            priceTime = price?.timestamp,
            rateLoadedAtMs = App.marketKit.fallbackRateLoadedAt(KZT),
            canRefresh = CashierRefresh.allowed(now, refreshedAt),
            tipHeight = tipHeight,
            newestBlock = newestBlock,
            tengeRateUsable = App.marketKit.fiatRateUsable(KZT),
            synced = adapter.balanceState == AdapterState.Synced,
            syncLag = syncLag,
            nextNumber = ledger.nextNumber,
            canIssue = issuable && shopValid && typed.zec != null && typed.check == CashierAmount.Check.Ok,
            minimumText = minimumText,
            minKzt = ledger.minKzt,
            rateJumped = usableRate(price, now)?.let { CashierRateJump.jumped(it, ledger.orders, now) } == true,
            shopLink = if (addressShielded == true && shopValid) CashierShopLink.uri(address, ledger.shop) else null,
            products = ledger.products,
            canIssueProduct = issuable && shopValid && currentRate != null,
            current = current,
            currentUri = link?.uri,
            currentLinkFailed = link?.failed == true,
            currentRemainderUri = link?.remainder,
            linkCheckText = linkCheckText,
            linkCheck = checkPasted(address, book.orders),
            orders = book.orders,
            unmatched = book.unmatched,
            summary = CashierZReport.daySummary(book, ledger, entries, date, zone),
            date = date,
            zReportFileName = CashierZReport.fileName(ledger.shop.ifEmpty { "shop" }, date),
            exportSha256 = exportSha256,
            announce = announce,
            toAnnounce = alerts.toSay(book.orders, now, announce),
            signal = signal,
            totalsHidden = voiceSettings.isTotalsHidden(ledger.shop),
            toSignal = alerts.toSignal(book.orders, now, signal),
            addressPublic = addressShielded == false,
            ledgerDamaged = ledgerDamaged,
            clockAhead = clockAhead,
            saveFailed = store.saveFailed,
            refunds = refundBook,
        )
    }

    /** What [CashierLinkCheck] says of the pasted link; null while nothing is pasted. */
    private fun checkPasted(address: String, orders: List<OrderState>): CashierLinkCheck.Result? =
        linkCheckText.takeIf { it.isNotBlank() }?.let { CashierLinkCheck.check(it, address, ledger.orders, CashierRemainder.of(orders)) }

    // createState runs on the main thread with every new state, so each change is seen once;
    // what settled stays queued until the screen reports it said, even if no screen listens now
    private fun queueSettled(orders: List<OrderState>, now: Long, announce: Boolean, signal: Boolean) {
        val settledNow = announcer.onOrders(orders, dataRead = loaded && entriesLoaded)
        alerts.add(settledNow, now, voiceOn = announce, signalOn = signal)
    }

    /**
     * The link of [current], only for a shielded address (a public one's payment would carry no
     * memo and show everything) and a known tip (whether it still holds its rate is told in blocks).
     */
    private fun linkOf(current: OrderState, address: String): CashierInvoice.Shown? =
        if (addressShielded == true && tipHeight != null) {
            CashierInvoice.shown(address, current.order).copy(remainder = CashierRemainder.uri(address, current))
        } else {
            null
        }

    class Factory(
        private val adapter: ZcashAdapter,
        private val coinUid: String,
        private val filesDir: File,
        private val accountId: String,
        private val voiceSettings: CashierVoiceSettings,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ZcashCashierViewModel(
                adapter,
                coinUid,
                CashierLedgerStore(filesDir, accountId),
                CashierRefundBookStore(filesDir, accountId),
                voiceSettings,
            ) as T
    }

    companion object {
        private const val KZT = "KZT"
        private const val TAG = "zcash-cashier"
        private const val TICK_MS = 15_000L
        private const val CODE_ATTEMPTS = 3
    }
}

private fun now(): Long = System.currentTimeMillis() / 1000

// an expired price, one converted with a tenge rate older than 3 days, or (given [orders]) one
// over twice or under half the last order's rate of the hour is not good enough to fix the
// amount of an invoice; checked at every use
private fun usableRate(price: CoinPrice?, now: Long, orders: List<ShopOrder> = emptyList()): BigDecimal? =
    price?.let { CashierRate.usable(it.value, it.timestamp, now, App.marketKit.fiatRateUsable("KZT")) }
        ?.takeUnless { CashierRateJump.jumped(it, orders, now) }
