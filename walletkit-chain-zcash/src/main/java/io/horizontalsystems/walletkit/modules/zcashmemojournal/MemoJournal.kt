package io.horizontalsystems.walletkit.modules.zcashmemojournal

import java.math.BigDecimal

/** One memo of a transaction: the text as received and how it reads as a fund memo. */
data class JournalMemo(val text: String, val parsed: FundMemo)

/** An incoming transaction of the journal. [minedHeight] is null while it is unmined. */
data class MemoJournalEntry(
    val txId: String,
    val minedHeight: Long?,
    val timestamp: Long,
    val amount: BigDecimal,
    val memos: List<JournalMemo>,
) {
    fun confirmations(tipHeight: Long?): Int {
        val mined = minedHeight ?: return 0
        val tip = tipHeight ?: return 0
        return (tip - mined + 1).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
    }
}

data class MemoJournalTotals(val count: Int, val sum: BigDecimal)

object MemoJournal {
    /** The journal shows the newest entries only: it keeps memory and search time bounded. */
    const val MAX_ENTRIES = 1000

    /** [entries] (newest first) cut to [MAX_ENTRIES]. */
    fun limit(entries: List<MemoJournalEntry>): List<MemoJournalEntry> = entries.take(MAX_ENTRIES)

    fun entry(
        txId: String,
        minedHeight: Long?,
        timestamp: Long,
        amount: BigDecimal,
        rawMemos: List<String>,
    ) = MemoJournalEntry(
        txId, minedHeight, timestamp, amount,
        // An empty memo is no memo: it takes no row of its own
        rawMemos.map { JournalMemo(it, FundMemo.parse(it)) }.filter { it.parsed != FundMemo.Empty },
    )

    /** Entries whose memo text or transaction id contains [query], ignoring case; blank keeps all. */
    fun filter(entries: List<MemoJournalEntry>, query: String): List<MemoJournalEntry> {
        val q = query.trim()
        if (q.isEmpty()) return entries
        return entries.filter { entry ->
            entry.txId.contains(q, ignoreCase = true) ||
                    entry.memos.any { it.text.contains(q, ignoreCase = true) || searchable(it.parsed).contains(q, ignoreCase = true) }
        }
    }

    fun totals(entries: List<MemoJournalEntry>) =
        MemoJournalTotals(entries.size, entries.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount })

    // The normalized donor code is searchable too: a donor may type it in another case or with dashes
    private fun searchable(memo: FundMemo): String = when (memo) {
        is FundMemo.Donation -> memo.code
        is FundMemo.Vote -> memo.code
        else -> ""
    }
}
