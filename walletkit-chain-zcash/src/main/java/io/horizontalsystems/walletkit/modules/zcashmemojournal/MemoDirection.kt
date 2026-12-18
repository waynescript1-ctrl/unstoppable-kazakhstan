package io.horizontalsystems.walletkit.modules.zcashmemojournal

/**
 * The direction rule of public fund memos (ZIP draft "Public fund memos", Rows and directions):
 * anyone can send the fund an incoming transaction with any memo, but only the spending key
 * creates an outgoing one. So donations and votes count on incoming rows only, spends and
 * proposal anchors on outgoing rows only. A fund memo on the other direction counts as nothing:
 * the journal shows its text as plain text.
 */
object MemoDirection {

    /** Whether [memo] counts on a row of this direction; text that is not AQ1 always shows as is. */
    fun countsOn(memo: FundMemo, incoming: Boolean): Boolean = when (memo) {
        is FundMemo.Donation, is FundMemo.Vote -> incoming
        is FundMemo.Spend, is FundMemo.Anchor -> !incoming
        is FundMemo.Plain, FundMemo.Empty -> true
    }

    /** [raw] read on a row of this direction: a misdirected fund memo becomes plain text. */
    fun read(raw: String, incoming: Boolean): JournalMemo {
        val parsed = FundMemo.parse(raw)
        return if (countsOn(parsed, incoming)) {
            JournalMemo(raw, parsed)
        } else {
            JournalMemo(raw, FundMemo.Plain(FundMemo.display(raw)), misdirected = true)
        }
    }
}
