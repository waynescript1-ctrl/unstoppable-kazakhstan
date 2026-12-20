package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal

/**
 * One order as the shop's journal states it: the order rows of a Z-report
 * ([CashierZReport.HEADER]). [status] and [txids] are what the cashier recorded; the check
 * ([CashierVerify]) holds them against the chain. [heights], optional, are the blocks the journal
 * says its payments were mined in (column `mined_heights`, not written by the cashier; added by
 * whoever keeps a journal of already checked orders).
 */
data class JournalOrder(
    val number: Int,
    val shop: String,
    val code: String,
    val amountKzt: BigDecimal?,
    val rateKztPerZec: BigDecimal?,
    val expectedZec: BigDecimal,
    val status: String?,
    val txids: List<String>,
    val heights: List<Long> = emptyList(),
)

/** One output of a transaction that the viewing key decrypts as received, not change. */
data class ChainOutput(val value: BigDecimal, val memo: String?)

/** A transaction the viewing key sees, with [minedHeight] null while it is not mined. */
data class ChainTx(val txid: String, val minedHeight: Long?, val received: List<ChainOutput>)

/** Reads the order rows of a Z-report CSV; any other row (unmatched payments) is skipped. */
object JournalCsv {
    class FormatException(message: String) : IllegalArgumentException(message)

    fun parse(text: String): List<JournalOrder> {
        val records = CsvReader.read(text.removePrefix("\uFEFF"))
        if (records.isEmpty()) throw FormatException("empty journal")
        val header = records.first().map { it.trim() }
        val required = listOf("row", "order", "shop", "code", "expected_zec")
        required.firstOrNull { it !in header }?.let { throw FormatException("journal has no column $it") }
        val at = header.withIndex().associate { (i, name) -> name to i }
        return records.drop(1).filter { it.any(String::isNotBlank) }.mapIndexedNotNull { index, fields ->
            fun field(name: String) = at[name]?.let { fields.getOrNull(it) }?.trim().orEmpty()
            if (field("row") != "order") return@mapIndexedNotNull null
            val line = index + 2
            try {
                JournalOrder(
                    number = field("order").toInt(),
                    shop = field("shop"),
                    code = field("code"),
                    amountKzt = field("amount_kzt").takeIf { it.isNotEmpty() }?.toBigDecimal(),
                    rateKztPerZec = field("rate_kzt_per_zec").takeIf { it.isNotEmpty() }?.toBigDecimal(),
                    expectedZec = field("expected_zec").toBigDecimal(),
                    status = field("status").takeIf { it.isNotEmpty() },
                    txids = field("txids").split(';').map { it.trim().lowercase() }.filter { it.isNotEmpty() },
                    heights = field("mined_heights").split(';').map { it.trim() }.filter { it.isNotEmpty() }.map { it.toLong() },
                )
            } catch (e: NumberFormatException) {
                throw FormatException("line $line: ${e.message}")
            }
        }
    }
}

/**
 * Reads the transcript of `zcash-devtool wallet list-tx` for a view-only wallet made from a
 * viewing key (`wallet init-fvk`, `sync`, `enhance`): every transaction with its block and the
 * outputs received by the wallet, change left out. Devtool decrypts the notes itself
 * (librustzcash); this only reads what it printed.
 */
object DevtoolListTx {
    private val txidLine = Regex("^([0-9a-f]{64})\\s*$")
    private val minedLine = Regex("^\\s+Mined:\\s+([0-9]+)\\b.*")
    private val outputLine = Regex("^\\s+Output [0-9]+ \\(.*\\)\\s*$")
    private val valueLine = Regex("^\\s+Value:\\s+([0-9]+(?:\\.[0-9]+)?) [A-Z]+(.*)$")
    private val memoLine = Regex("^\\s+Memo: (.*)$")

    fun parse(text: String): List<ChainTx> {
        val txs = mutableListOf<ChainTx>()
        var txid: String? = null
        var height: Long? = null
        val outputs = mutableListOf<ChainOutput>()
        var value: BigDecimal? = null
        var change = false
        var receivedBy = false
        var memo: String? = null

        fun closeOutput() {
            val v = value
            if (v != null && receivedBy && !change) outputs.add(ChainOutput(v, memo))
            value = null; change = false; receivedBy = false; memo = null
        }

        fun closeTx() {
            closeOutput()
            txid?.let { txs.add(ChainTx(it, height, outputs.toList())) }
            txid = null; height = null; outputs.clear()
        }

        text.lineSequence().map { it.trimEnd('\r') }.forEach { line ->
            val id = txidLine.matchEntire(line)
            when {
                id != null -> { closeTx(); txid = id.groupValues[1] }
                txid == null -> Unit
                outputLine.matches(line) -> closeOutput()
                else -> {
                    minedLine.matchEntire(line)?.let { if (value == null) height = it.groupValues[1].toLong() }
                    valueLine.matchEntire(line)?.let {
                        value = it.groupValues[1].toBigDecimal()
                        change = it.groupValues[2].contains("(Change)")
                    }
                    if (line.trimStart().startsWith("Received by account:")) receivedBy = true
                    memoLine.matchEntire(line)?.let { memo = memoText(it.groupValues[1]) }
                }
            }
        }
        closeTx()
        return txs
    }

    /** The text of `Memo::Text("…")` with Rust's escapes undone; null for an empty or binary memo. */
    internal fun memoText(debug: String): String? {
        val prefix = "Memo::Text(\""
        if (!debug.startsWith(prefix) || !debug.endsWith("\")")) return null
        val body = debug.substring(prefix.length, debug.length - 2)
        val out = StringBuilder()
        var i = 0
        while (i < body.length) {
            val c = body[i]
            if (c != '\\' || i + 1 >= body.length) { out.append(c); i++; continue }
            when (val n = body[i + 1]) {
                'n' -> out.append('\n')
                't' -> out.append('\t')
                'r' -> out.append('\r')
                '0' -> out.append('\u0000')
                'u' -> {
                    val end = body.indexOf('}', i)
                    val code = body.substring(i + 3, end).toInt(16)
                    out.appendCodePoint(code)
                    i = end + 1
                    continue
                }
                else -> out.append(n)
            }
            i += 2
        }
        return out.toString()
    }
}

/** RFC 4180 records: quoted fields with doubled quotes, CRLF or LF line ends. */
internal object CsvReader {
    fun read(text: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        val fields = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                quoted && c == '"' && text.getOrNull(i + 1) == '"' -> { field.append('"'); i++ }
                quoted && c == '"' -> quoted = false
                quoted -> field.append(c)
                c == '"' -> quoted = true
                c == ',' -> { fields.add(field.toString()); field.clear() }
                c == '\r' -> Unit
                c == '\n' -> { fields.add(field.toString()); field.clear(); records.add(fields.toList()); fields.clear() }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || fields.isNotEmpty()) { fields.add(field.toString()); records.add(fields.toList()) }
        return records
    }
}
