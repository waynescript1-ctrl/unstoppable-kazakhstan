package io.horizontalsystems.walletkit.core.adapters.zcash

import cash.z.ecc.android.sdk.ext.convertZatoshiToZec
import io.horizontalsystems.bitcoincore.extensions.toReversedHex
import io.horizontalsystems.walletkit.modules.transactions.FilterTransactionType
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

/** What the memo journal reads from a Zcash wallet. */
class ZcashMemoJournalSource(
    private val transactionsProvider: ZcashTransactionsProvider,
    private val latestHeight: () -> Long?,
    private val lastBlockUpdatedFlow: Flow<Unit>,
    private val decimalCount: Int,
) {
    /** Incoming transactions with all their memos, newest first. */
    fun entries(): List<MemoJournalEntry> =
        transactionsProvider.incomingTransactions().take(MemoJournal.MAX_ENTRIES).map { tx ->
            MemoJournal.entry(
                txId = tx.transactionHash.toReversedHex(),
                minedHeight = tx.minedHeight,
                timestamp = tx.timestamp,
                amount = tx.value.convertZatoshiToZec(decimalCount),
                rawMemos = tx.memos,
            )
        }

    /** Chain tip, for counting confirmations. */
    val tipHeight: Long?
        get() = latestHeight()

    /** Emits when the journal may have changed: new transactions or a new block. */
    val changedFlow: Flow<Unit>
        get() = merge(
            transactionsProvider.getNewTransactionsFlow(FilterTransactionType.All, null).map { },
            lastBlockUpdatedFlow
        )
}
