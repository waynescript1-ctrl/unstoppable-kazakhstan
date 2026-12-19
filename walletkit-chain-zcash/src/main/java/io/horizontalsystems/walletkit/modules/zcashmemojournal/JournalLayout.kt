package io.horizontalsystems.walletkit.modules.zcashmemojournal

/**
 * What the journal screen shows for a state, decided apart from Compose so the decisions are
 * tested on the JVM; the screen only draws them.
 */
data class JournalLayout(
    /** The campaign chip above the list; it stays when the narrowed journal is empty, so it can be cleared. */
    val campaignChip: String?,
    /** The outgoing totals line: only once the fund has spent. */
    val showsSentTotals: Boolean,
    /** The hash of the last export, once there was one. */
    val exportHash: String?,
    val body: Body,
    /** The search names a donor code whose check symbol does not match: a one-line hint says so. */
    val checkSymbolHint: Boolean,
) {
    sealed interface Body {
        /** The wallet has no transactions yet. */
        data object NothingYet : Body

        /** There are transactions, but none matches the kind, the campaign and the search. */
        data object NothingMatches : Body

        /** The rows, under the campaign block when any visible row names a campaign. */
        data class Rows(val showsCampaigns: Boolean) : Body
    }

    companion object {
        fun of(state: ZcashMemoJournalUiState) = JournalLayout(
            campaignChip = state.campaign,
            showsSentTotals = state.totals.sentCount > 0,
            exportHash = state.exportSha256,
            body = when {
                state.rows.isNotEmpty() -> Body.Rows(showsCampaigns = state.campaigns.isNotEmpty())
                state.allCount == 0 -> Body.NothingYet
                else -> Body.NothingMatches
            },
            checkSymbolHint = DonorCodeQuery.checkSymbolMismatch(state.query),
        )
    }
}

/** The top lines of a journal row. */
data class EntryLine(
    val incoming: Boolean,
    /** Confirmations to show, or null while the transaction is unmined (shown as pending). */
    val confirmations: Int?,
    val showsDate: Boolean,
    /** A row without any memo says so instead of showing nothing. */
    val showsNoMemo: Boolean,
) {
    companion object {
        fun of(entry: MemoJournalEntry, tipHeight: Long?) = EntryLine(
            incoming = entry.incoming,
            confirmations = entry.minedHeight?.let { entry.confirmations(tipHeight) },
            showsDate = entry.timestamp > 0,
            showsNoMemo = entry.memos.isEmpty(),
        )
    }
}

enum class MemoBadge { Donation, Spend, Vote, Anchor }

/**
 * How one memo of a row reads: a badge with its fields for a fund memo, the text alone for
 * anything else. [vote] is the choice of a vote (shown as a word), [text] the rest; a line
 * shows the one that is set and not empty. [notCounted] marks a fund memo on the wrong direction.
 * [milestone] is the milestone a spend names; its text is then the receipt without the label.
 */
data class MemoLine(
    val badge: MemoBadge?,
    val head: String?,
    val text: String?,
    val vote: Boolean?,
    val notCounted: Boolean,
    val milestone: Int? = null,
) {
    companion object {
        /** The line of [memo], or null for an empty memo, which takes no line. */
        fun of(memo: JournalMemo): MemoLine? {
            val line = when (val parsed = memo.parsed) {
                is FundMemo.Donation -> MemoLine(MemoBadge.Donation, "${parsed.slug} · ${parsed.code}", parsed.note, null, false)
                is FundMemo.Spend -> MemoLine(
                    MemoBadge.Spend, parsed.slug + (parsed.proposal?.let { " · P$it" } ?: ""), parsed.note, null, false,
                    parsed.milestone,
                )
                is FundMemo.Vote -> MemoLine(MemoBadge.Vote, "${parsed.slug} · P${parsed.proposal} · ${parsed.code}", null, parsed.yes, false)
                is FundMemo.Anchor -> MemoLine(MemoBadge.Anchor, "${parsed.slug} · P${parsed.proposal}", parsed.digest, null, false)
                is FundMemo.Plain -> MemoLine(null, null, parsed.text, null, false)
                FundMemo.Empty -> null
            }
            return line?.copy(notCounted = memo.misdirected)
        }
    }
}
