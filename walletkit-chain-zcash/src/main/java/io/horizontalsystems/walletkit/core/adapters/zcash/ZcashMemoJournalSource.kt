package io.horizontalsystems.walletkit.core.adapters.zcash

import cash.z.ecc.android.sdk.ext.convertZatoshiToZec
import io.horizontalsystems.bitcoincore.extensions.toReversedHex
import io.horizontalsystems.walletkit.modules.transactions.FilterTransactionType
import io.horizontalsystems.walletkit.modules.zcashcashier.CashierJournal
import io.horizontalsystems.walletkit.modules.zcashcashier.CashierShiftCheck
import io.horizontalsystems.walletkit.modules.zcashmemojournal.JournalExpiry
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoDirection
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import java.time.YearMonth
import java.time.ZoneId

/** What the memo journal reads from a Zcash wallet. */
class ZcashMemoJournalSource(
    private val transactionsProvider: ZcashTransactionsProvider,
    private val latestHeight: () -> Long?,
    private val lastBlockUpdatedFlow: Flow<Unit>,
    private val decimalCount: Int,
) {
    /**
     * Incoming and outgoing transactions with all their memos, newest first. A transaction the
     * account sends only to itself is one outgoing row whose amount is the fee. A transaction
     * that expired unmined is left out: it moved nothing, so no total counts it.
     */
    fun entries(): List<MemoJournalEntry> {
        val tip = latestHeight()
        return transactionsProvider.allTransactions()
            .filterNot { JournalExpiry.expired(it.minedHeight, it.expiryHeight?.toLong(), tip) }
            .take(MemoJournal.MAX_ENTRIES)
            .map(::entry)
    }

    /**
     * The incoming transactions the cashier matches: every one mined from [since] on, and every
     * unmined one, without the journal's cap of [MemoJournal.MAX_ENTRIES] rows (a busy shop's
     * outgoing and older rows would push its orders' payments out of it). Newest first.
     */
    fun cashierEntries(since: Long): List<MemoJournalEntry> {
        val tip = latestHeight()
        return transactionsProvider.allTransactions()
            .filterNot { JournalExpiry.expired(it.minedHeight, it.expiryHeight?.toLong(), tip) }
            .filter { CashierJournal.wanted(it.isIncoming, it.minedHeight, it.timestamp, since) }
            .map(::entry)
    }

    /**
     * The mined transactions of [month] in [zone], without the journal's cap of
     * [MemoJournal.MAX_ENTRIES] rows, so a busy month is not cut short. Newest first.
     */
    fun monthEntries(month: YearMonth, zone: ZoneId): List<MemoJournalEntry> {
        val window = MemoJournalMonth.window(month, zone)
        return transactionsProvider.allTransactions()
            .filter { it.minedHeight != null && it.timestamp in window }
            .map(::entry)
    }

    /**
     * The newest mined transaction's block, height and time, that the cashier's shift check holds
     * the phone's clock against; null while the wallet holds no mined transaction with a time.
     */
    fun newestBlock(): CashierShiftCheck.Block? =
        transactionsProvider.allTransactions()
            .mapNotNull { tx -> tx.minedHeight?.takeIf { tx.timestamp > 0 }?.let { CashierShiftCheck.Block(it, tx.timestamp) } }
            .maxByOrNull { it.height }

    private fun entry(tx: ZcashTransaction): MemoJournalEntry {
        val toSelf = tx.sentToSelf || tx.shieldDirection != null
        return MemoJournal.entry(
            txId = tx.transactionHash.toReversedHex(),
            minedHeight = tx.minedHeight,
            timestamp = tx.timestamp,
            amount = MemoDirection.amount(
                incoming = tx.isIncoming,
                toSelf = toSelf,
                netValue = tx.value.convertZatoshiToZec(decimalCount),
                fee = tx.feePaid?.convertZatoshiToZec(decimalCount),
            ),
            rawMemos = tx.memos,
            incoming = tx.isIncoming,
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
