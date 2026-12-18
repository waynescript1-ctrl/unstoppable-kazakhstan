package io.horizontalsystems.walletkit.modules.zcashmemojournal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.horizontalsystems.walletkit.core.App
import io.horizontalsystems.walletkit.core.ViewModelUiState
import io.horizontalsystems.walletkit.core.adapters.zcash.ZcashAdapter
import io.horizontalsystems.walletkit.entities.Wallet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
)

class ZcashMemoJournalViewModel(private val adapter: ZcashAdapter) : ViewModelUiState<ZcashMemoJournalUiState>() {
    private var all = emptyList<MemoJournalEntry>()
    private var tipHeight: Long? = null
    private var query = ""
    private var kind = MemoJournalKind.All
    private var exportSha256: String? = null
    private var campaign: String? = null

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
            exportSha256, campaign,
        )
    }

    class Factory(private val wallet: Wallet) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val adapter = App.adapterManager.getAdapterForWallet<ZcashAdapter>(wallet)
                ?: throw IllegalStateException("ZcashAdapter is null")
            return ZcashMemoJournalViewModel(adapter) as T
        }
    }
}
