package io.horizontalsystems.walletkit.modules.zcashmemojournal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.horizontalsystems.walletkit.core.ViewModelUiState
import io.horizontalsystems.walletkit.core.adapters.zcash.ZcashAdapter
import io.horizontalsystems.walletkit.modules.zcashcashier.CashierLedgerStore
import io.horizontalsystems.walletkit.modules.zcashcashier.ShopOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.YearMonth
import java.time.ZoneId

data class ZcashMemoJournalUiState(
    val rows: List<MemoJournalEntry>,
    val totals: MemoJournalTotals,
    val campaigns: List<CampaignTotals>,
    val allCount: Int,
    val tipHeight: Long?,
    val query: String,
    val kind: MemoJournalKind,
    val exportSha256: String? = null,
    val campaign: String? = null,
    val reportMonth: YearMonth = YearMonth.now(),
    val reportCanGoNext: Boolean = false,
    val monthExportSha256: String? = null,
)

/**
 * The memo journal of one wallet. [book] reads the orders of the wallet's cashier book, if it has
 * one with orders, for the tenge column of the monthly report; null for a wallet that is no shop.
 */
class ZcashMemoJournalViewModel(
    private val adapter: ZcashAdapter,
    private val book: () -> List<ShopOrder>? = { null },
) : ViewModelUiState<ZcashMemoJournalUiState>() {
    private var all = emptyList<MemoJournalEntry>()
    private var tipHeight: Long? = null
    private var query = ""
    private var kind = MemoJournalKind.All
    private var exportSha256: String? = null
    private var campaign: String? = null
    private var reportMonth = YearMonth.now(ZoneId.systemDefault())
    private var monthExport: MonthExportHash? = null

    init {
        viewModelScope.launch {
            adapter.memoJournal.changedFlow
                .onStart { emit(Unit) }
                .debounce(300)
                .collect {
                    // Decoding every memo is not free; keep it off the main thread
                    val (entries, tip) = withContext(Dispatchers.Default) {
                        adapter.memoJournal.entries() to adapter.memoJournal.tipHeight
                    }
                    all = entries
                    tipHeight = tip
                    emitState()
                }
        }
    }

    fun onQueryChange(value: String) {
        query = value
        emitState()
    }

    /** The visible rows as CSV, built off the main thread. */
    suspend fun csv(): String {
        val rows = uiState.rows
        return withContext(Dispatchers.Default) { MemoJournalCsv.build(rows) }
    }

    fun onPreviousMonth() {
        reportMonth = reportMonth.minusMonths(1)
        emitState()
    }

    fun onNextMonth() {
        reportMonth = MemoJournalMonth.next(reportMonth, YearMonth.now(ZoneId.systemDefault()))
        emitState()
    }

    /** The monthly report of the chosen month as CSV with its month and file name, built off the main thread. */
    suspend fun monthCsv(): MonthReportCsv {
        val month = reportMonth
        val zone = ZoneId.systemDefault()
        return withContext(Dispatchers.Default) {
            val report = MemoJournalMonth.report(adapter.memoJournal.monthEntries(month, zone), month, zone)
            MonthReportCsv(month, MemoJournalMonth.csv(report, zone, book()), MemoJournalMonth.fileName(month))
        }
    }

    /**
     * Keeps the hash of the month report just exported, shown under the report line for [month];
     * it is also the last export, as the header has always shown.
     */
    fun onMonthExported(month: YearMonth, sha256: String) {
        monthExport = MonthExportHash(month, sha256)
        exportSha256 = sha256
        emitState()
    }

    /** Keeps the hash of the file just exported, shown in the header so two exports can be compared. */
    fun onExported(sha256: String) {
        exportSha256 = sha256
        emitState()
    }

    /** A tap on a campaign row narrows the journal to that campaign; a second tap widens it again. */
    fun onCampaignTap(slug: String) {
        campaign = CampaignSelection.toggle(campaign, slug)
        emitState()
    }

    fun onCampaignClear() {
        campaign = null
        emitState()
    }

    fun onKindChange(value: MemoJournalKind) {
        kind = value
        emitState()
    }

    override fun createState(): ZcashMemoJournalUiState {
        val rows = MemoJournal.filter(all, query, kind, campaign)
        return ZcashMemoJournalUiState(
            rows, MemoJournal.totals(rows), MemoJournal.campaignTotals(rows), all.size, tipHeight, query, kind,
            exportSha256, campaign, reportMonth, reportMonth < YearMonth.now(ZoneId.systemDefault()),
            monthExport?.forMonth(reportMonth),
        )
    }

    class Factory(private val adapter: ZcashAdapter, private val filesDir: File, private val accountId: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val store = CashierLedgerStore(filesDir, accountId)
            // read when a month is exported, so orders issued since the journal opened count
            return ZcashMemoJournalViewModel(adapter) { store.peek()?.orders?.takeIf { it.isNotEmpty() } } as T
        }
    }
}
