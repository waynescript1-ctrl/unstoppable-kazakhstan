package io.horizontalsystems.walletkit.modules.zcashmemojournal

import java.math.BigDecimal

/**
 * One memo of a transaction: the text as received and how it reads as a fund memo on the row's
 * direction. [misdirected] marks a fund memo on the wrong direction, read as plain text; see
 * [MemoDirection]. [value] is what the output carrying the memo was worth to the account (received
 * on an incoming row, sent on an outgoing one), null when it is not known.
 */
data class JournalMemo(
    val text: String,
    val parsed: FundMemo,
    val misdirected: Boolean = false,
    val value: BigDecimal? = null,
)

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

/** Incoming rows: [count] and the [sum] received; outgoing rows: [sentCount] and [sentSum]. */
data class MemoJournalTotals(
    val count: Int,
    val sum: BigDecimal,
    val sentCount: Int = 0,
    val sentSum: BigDecimal = BigDecimal.ZERO,
)

/**
 * One fund campaign (an AQ1 slug) among the rows the journal shows: [count] of those rows in
 * either direction, the [sum] its incoming rows received, and what its outgoing rows (spends and
 * anchors) took out of the account, [spent].
 */
data class CampaignTotals(val slug: String, val count: Int, val sum: BigDecimal, val spent: BigDecimal = BigDecimal.ZERO) {
    /**
     * The amounts the campaign row shows, the first one large: the parts that are not zero,
     * received before spent. A campaign with neither (an anchor whose fee is unknown) shows received 0.
     */
    fun amounts(): List<CampaignAmount> {
        val parts = listOfNotNull(
            sum.takeIf { it.signum() != 0 }?.let { CampaignAmount.Received(it) },
            spent.takeIf { it.signum() != 0 }?.let { CampaignAmount.Spent(it) },
        )
        return parts.ifEmpty { listOf(CampaignAmount.Received(sum)) }
    }
}

/** One amount a campaign row shows: what it received or what it spent. */
sealed interface CampaignAmount {
    val value: BigDecimal

    data class Received(override val value: BigDecimal) : CampaignAmount
    data class Spent(override val value: BigDecimal) : CampaignAmount
}

/** The campaign the journal is narrowed to, chosen by a tap on its row. */
object CampaignSelection {
    /** A tap on [tapped]: selects it, or clears the selection when it is already [current]. */
    fun toggle(current: String?, tapped: String): String? = if (current == tapped) null else tapped
}

/** How a journal row's amount falls to the fund campaigns its memos name. */
object CampaignShares {
    /**
     * How [entry]'s amount falls to the campaigns its counted AQ1 memos name, in memo order. With
     * one campaign, or when an output value is unknown, the first campaign takes the whole amount.
     * Memos naming several campaigns, each with the value of its output known, give each campaign
     * the value of its own outputs; what no fund memo's output carries (the fee, an output with a
     * plain memo) stays with the first campaign, so the shares always add up to the amount.
     */
    /** Every campaign [entry]'s counted AQ1 memos name, once each, in memo order. */
    fun slugs(entry: MemoJournalEntry): List<String> = entry.memos.mapNotNull { it.parsed.campaignSlug }.distinct()

    fun of(entry: MemoJournalEntry): Map<String, BigDecimal> {
        val counted = entry.memos.mapNotNull { memo -> memo.parsed.campaignSlug?.let { it to memo.value } }
        val first = counted.firstOrNull()?.first ?: return emptyMap()
        return splitByOutput(counted, entry.amount) ?: mapOf(first to entry.amount)
    }

    private fun splitByOutput(counted: List<Pair<String, BigDecimal?>>, amount: BigDecimal): Map<String, BigDecimal>? {
        val attributed = counted.fold(BigDecimal.ZERO) { acc, (_, value) -> acc + (value ?: BigDecimal.ZERO) }
        val rest = amount - attributed
        val splittable = counted.map { it.first }.distinct().size > 1 &&
            counted.all { it.second != null } &&
            rest.signum() >= 0
        if (!splittable) return null
        val shares = LinkedHashMap<String, BigDecimal>()
        counted.forEach { (slug, value) -> shares[slug] = (shares[slug] ?: BigDecimal.ZERO) + (value ?: BigDecimal.ZERO) }
        val first = counted.first().first
        shares[first] = shares.getValue(first) + rest
        return shares
    }
}

/** Transactions the journal leaves out. */
object JournalExpiry {
    /**
     * Whether a transaction expired unmined, as the SDK decides: it has an expiry height (0 means
     * none) and the chain tip reached it. It never made it into a block, so nothing moved.
     */
    fun expired(minedHeight: Long?, expiryHeight: Long?, tipHeight: Long?): Boolean =
        minedHeight == null && expiryHeight != null && expiryHeight != 0L && tipHeight != null && expiryHeight <= tipHeight
}

/** Which entries the journal shows: all of them, or only those carrying a counted fund memo of one type. */
enum class MemoJournalKind { All, Donations, Votes, Spends }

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
        // The value of each memo's output, in the order of [rawMemos]; missing ones are unknown
        memoValues: List<BigDecimal?> = emptyList(),
    ) = MemoJournalEntry(
        txId, minedHeight, timestamp, amount,
        // An empty memo is no memo: it takes no row of its own
        rawMemos
            .mapIndexed { i, raw -> MemoDirection.read(raw, incoming).copy(value = memoValues.getOrNull(i)) }
            .filter { it.parsed != FundMemo.Empty },
        incoming,
    )

    /**
     * Entries of [kind] whose memo text or transaction id contains [query], ignoring case, or
     * whose donor code contains the code [query] names ([DonorCodeQuery]); a blank query keeps
     * every entry of [kind]. With a [campaign] only the entries of that campaign stay.
     */
    fun filter(
        entries: List<MemoJournalEntry>,
        query: String,
        kind: MemoJournalKind = MemoJournalKind.All,
        campaign: String? = null,
    ): List<MemoJournalEntry> {
        val q = query.trim()
        if (q.isEmpty() && kind == MemoJournalKind.All && campaign == null) return entries
        val code = DonorCodeQuery.key(q)
        return entries.filter { entry ->
            isOfKind(entry, kind) && matches(entry, q, code) && (campaign == null || campaign in CampaignShares.of(entry))
        }
    }

    /** An entry is a donation (a vote, a spend) when any of its memos counts as one. */
    fun isOfKind(entry: MemoJournalEntry, kind: MemoJournalKind): Boolean = when (kind) {
        MemoJournalKind.All -> true
        MemoJournalKind.Donations -> entry.memos.any { it.parsed is FundMemo.Donation }
        MemoJournalKind.Votes -> entry.memos.any { it.parsed is FundMemo.Vote }
        MemoJournalKind.Spends -> entry.memos.any { it.parsed is FundMemo.Spend }
    }

    private fun matches(entry: MemoJournalEntry, q: String, code: String?): Boolean =
        q.isEmpty() ||
            entry.txId.contains(q, ignoreCase = true) ||
            entry.memos.any { memo ->
                val donorCode = searchable(memo.parsed)
                memo.text.contains(q, ignoreCase = true) ||
                    donorCode.contains(q, ignoreCase = true) ||
                    (code != null && donorCode.contains(code))
            }

    fun totals(entries: List<MemoJournalEntry>): MemoJournalTotals {
        val (incoming, outgoing) = entries.partition { it.incoming }
        return MemoJournalTotals(incoming.size, incoming.sum(), outgoing.size, outgoing.sum())
    }

    /** The campaign of [entry]: the slug of its first AQ1 memo, or null when it has none. */
    fun campaign(entry: MemoJournalEntry): String? = entry.memos.firstNotNullOfOrNull { it.parsed.campaignSlug }

    /**
     * [entries] grouped by campaign, each with its [CampaignShares]: largest sum received first,
     * then largest spent, then by slug. An entry counts once under each campaign it has a share
     * in, whatever its direction, so a row's count always matches the rows its campaign filter
     * shows; entries without a counted AQ1 memo are left out.
     */
    fun campaignTotals(entries: List<MemoJournalEntry>): List<CampaignTotals> =
        entries
            .flatMap { entry -> CampaignShares.of(entry).map { (slug, share) -> slug to (entry.incoming to share) } }
            .groupBy({ it.first }, { it.second })
            .map { (slug, shares) ->
                val (incoming, outgoing) = shares.partition { it.first }
                CampaignTotals(slug, shares.size, incoming.sumOf { it.second }, outgoing.sumOf { it.second })
            }
            .sortedWith(
                compareByDescending<CampaignTotals> { it.sum }.thenByDescending { it.spent }.thenBy { it.slug }
            )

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

private fun List<MemoJournalEntry>.sum(): BigDecimal = fold(BigDecimal.ZERO) { acc, e -> acc + e.amount }
