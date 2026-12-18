package io.horizontalsystems.walletkit.modules.zcashmemojournal

import java.math.BigDecimal

/**
 * One memo of a transaction: the text as received and how it reads as a fund memo on the row's
 * direction. [misdirected] marks a fund memo on the wrong direction, read as plain text; see
 * [MemoDirection].
 */
data class JournalMemo(val text: String, val parsed: FundMemo, val misdirected: Boolean = false)

/**
 * A transaction of the journal, [incoming] or outgoing. [amount] is what the chain shows for the
 * account and is never negative. [minedHeight] is null while it is unmined.
 */
data class MemoJournalEntry(
    val txId: String,
    val minedHeight: Long?,
    val timestamp: Long,
    val amount: BigDecimal,
    val memos: List<JournalMemo>,
    val incoming: Boolean = true,
) {
    fun confirmations(tipHeight: Long?): Int {
        if (minedHeight == null || tipHeight == null) return 0
        return (tipHeight - minedHeight + 1).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
    }
}

data class MemoJournalTotals(val count: Int, val sum: BigDecimal)

/** The entries of one fund campaign (an AQ1 slug): how many and how much they received. */
data class CampaignTotals(val slug: String, val count: Int, val sum: BigDecimal)

/** Which entries the journal shows: all of them, or only those carrying a fund donation or vote. */
enum class MemoJournalKind { All, Donations, Votes }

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
        incoming: Boolean = true,
    ) = MemoJournalEntry(
        txId, minedHeight, timestamp, amount,
        // An empty memo is no memo: it takes no row of its own
        rawMemos.map { MemoDirection.read(it, incoming) }.filter { it.parsed != FundMemo.Empty },
        incoming,
    )

    /**
     * Entries of [kind] whose memo text or transaction id contains [query], ignoring case; a blank
     * query keeps every entry of [kind].
     */
    fun filter(
        entries: List<MemoJournalEntry>,
        query: String,
        kind: MemoJournalKind = MemoJournalKind.All,
    ): List<MemoJournalEntry> {
        val q = query.trim()
        if (q.isEmpty() && kind == MemoJournalKind.All) return entries
        return entries.filter { entry -> isOfKind(entry, kind) && matches(entry, q) }
    }

    /** An entry is a donation (or a vote) when any of its memos is one. */
    fun isOfKind(entry: MemoJournalEntry, kind: MemoJournalKind): Boolean = when (kind) {
        MemoJournalKind.All -> true
        MemoJournalKind.Donations -> entry.memos.any { it.parsed is FundMemo.Donation }
        MemoJournalKind.Votes -> entry.memos.any { it.parsed is FundMemo.Vote }
    }

    private fun matches(entry: MemoJournalEntry, q: String): Boolean =
        q.isEmpty() ||
            entry.txId.contains(q, ignoreCase = true) ||
            entry.memos.any { it.text.contains(q, ignoreCase = true) || searchable(it.parsed).contains(q, ignoreCase = true) }

    fun totals(entries: List<MemoJournalEntry>) =
        MemoJournalTotals(entries.size, entries.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount })

    /** The campaign of [entry]: the slug of its first AQ1 memo, or null when it has none. */
    fun campaign(entry: MemoJournalEntry): String? = entry.memos.firstNotNullOfOrNull { it.parsed.campaignSlug }

    /**
     * [entries] grouped by [campaign], largest sum first, then by slug. Each entry counts once, under
     * its own campaign; entries without an AQ1 memo are left out.
     */
    fun campaignTotals(entries: List<MemoJournalEntry>): List<CampaignTotals> =
        entries
            .mapNotNull { entry -> campaign(entry)?.let { it to entry } }
            .groupBy({ it.first }, { it.second })
            .map { (slug, group) -> CampaignTotals(slug, group.size, group.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount }) }
            .sortedWith(compareByDescending<CampaignTotals> { it.sum }.thenBy { it.slug })

    /** The donor code of [entry]'s first donation or vote memo, or null when it has none. */
    fun donorCode(entry: MemoJournalEntry): String? = entry.memos.firstNotNullOfOrNull { searchable(it.parsed).ifEmpty { null } }

    /** What a tap on [entry] copies: its donor code, or the transaction id when it has none. */
    fun copyValue(entry: MemoJournalEntry): String = donorCode(entry) ?: entry.txId

    // The normalized donor code is searchable too: a donor may type it in another case or with dashes
    private fun searchable(memo: FundMemo): String = when (memo) {
        is FundMemo.Donation -> memo.code
        is FundMemo.Vote -> memo.code
        else -> ""
    }
}

/** The campaign a fund memo belongs to; null for a memo that is not AQ1. */
private val FundMemo.campaignSlug: String?
    get() = when (this) {
        is FundMemo.Donation -> slug
        is FundMemo.Vote -> slug
        is FundMemo.Spend -> slug
        is FundMemo.Anchor -> slug
        is FundMemo.Plain, FundMemo.Empty -> null
    }
