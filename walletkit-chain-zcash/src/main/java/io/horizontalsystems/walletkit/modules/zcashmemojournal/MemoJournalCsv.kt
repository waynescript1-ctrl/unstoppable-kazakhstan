package io.horizontalsystems.walletkit.modules.zcashmemojournal

import java.time.Instant

/**
 * The journal rows as CSV (RFC 4180): a header, then one record per entry, CRLF line breaks.
 * A field holding a comma, a quote or a line break is quoted, its quotes doubled.
 */
object MemoJournalCsv {
    val HEADER = listOf("txid", "date", "amount_zec", "type", "campaign", "donor_code", "memo")

    private val quoteTriggers = setOf(',', '"', '\n', '\r')

    // A spreadsheet reads a cell starting with one of these as a formula (OWASP: CSV injection)
    private val formulaStarts = setOf('=', '+', '-', '@', '\t', '\r')

    fun build(entries: List<MemoJournalEntry>): String = buildString {
        appendRecord(HEADER)
        entries.forEach { appendRecord(record(it)) }
    }

    fun record(entry: MemoJournalEntry): List<String> {
        val fund = entry.memos.firstOrNull { it.parsed !is FundMemo.Plain }?.parsed
        return listOf(
            entry.txId,
            if (entry.timestamp > 0) Instant.ofEpochSecond(entry.timestamp).toString() else "",
            entry.amount.stripTrailingZeros().toPlainString(),
            type(fund ?: entry.memos.firstOrNull()?.parsed),
            MemoJournal.campaign(entry) ?: "",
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

    private fun type(memo: FundMemo?): String = when (memo) {
        is FundMemo.Donation -> "donation"
        is FundMemo.Vote -> "vote"
        is FundMemo.Spend -> "spend"
        is FundMemo.Anchor -> "anchor"
        is FundMemo.Plain -> "text"
        FundMemo.Empty, null -> "none"
    }

    private fun neutralize(text: String): String =
        if (text.isNotEmpty() && text[0] in formulaStarts) "'$text" else text
}
