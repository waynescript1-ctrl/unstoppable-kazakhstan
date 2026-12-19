package io.horizontalsystems.walletkit.modules.zcashmemojournal

import java.time.Instant

/**
 * The journal rows as CSV (RFC 4180): a header, then one record per entry, CRLF line breaks.
 * A field holding a comma, a quote or a line break is quoted, its quotes doubled.
 */
object MemoJournalCsv {
    val HEADER = listOf("txid", "date", "direction", "amount_zec", "type", "campaign", "donor_code", "memo")

    private val quoteTriggers = setOf(',', '"', '\n', '\r')

    // A spreadsheet reads a cell starting with one of these as a formula (OWASP: CSV injection)
    private val formulaStarts = setOf('=', '+', '-', '@', '\t', '\r')

    fun build(entries: List<MemoJournalEntry>): String = buildString {
        appendRecord(HEADER)
        entries.forEach { appendRecord(record(it)) }
    }

    fun record(entry: MemoJournalEntry): List<String> {
        val fund = entry.memos.firstOrNull { it.parsed !is FundMemo.Plain }
        return listOf(
            entry.txId,
            if (entry.timestamp > 0) Instant.ofEpochSecond(entry.timestamp).toString() else "",
            if (entry.incoming) "in" else "out",
            entry.amount.stripTrailingZeros().toPlainString(),
            type(fund ?: entry.memos.firstOrNull()),
            // Every campaign the row's memos name, as the journal lists them all
            CampaignShares.slugs(entry).joinToString(";"),
            MemoJournal.donorCode(entry) ?: "",
            neutralize(entry.memos.joinToString("\n") { it.text }),
        )
    }

    /** One field, quoted when it has to be. */
    fun field(value: String): String =
        if (value.any { it in quoteTriggers }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    private fun StringBuilder.appendRecord(fields: List<String>) {
        fields.joinTo(this, separator = ",") { field(it) }
        append("\r\n")
    }

    // "other", as the draft names it: a fund memo on the wrong direction, which counts as nothing
    private fun type(memo: JournalMemo?): String = if (memo?.misdirected == true) "other" else when (memo?.parsed) {
        is FundMemo.Donation -> "donation"
        is FundMemo.Vote -> "vote"
        is FundMemo.Spend -> "spend"
        is FundMemo.Anchor -> "anchor"
        is FundMemo.Plain -> "text"
        FundMemo.Empty, null -> "none"
    }

    /**
     * [text] with a `'` in front when a spreadsheet would read it as a formula; free text goes
     * through it. A text that already starts with `'` gets one too, so removing the one leading
     * `'` always gives the text back and `'=1` never shares a cell with `=1`.
     */
    fun neutralize(text: String): String =
        if (text.isNotEmpty() && (text[0] in formulaStarts || text[0] == '\'')) "'$text" else text
}
