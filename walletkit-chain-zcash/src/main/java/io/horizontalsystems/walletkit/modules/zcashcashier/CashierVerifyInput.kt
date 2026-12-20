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
        require(records.isNotEmpty()) { "empty journal" }
        val header = records.first().map { it.trim() }
        val missing = listOf("row", "order", "shop", "code", "expected_zec").firstOrNull { it !in header }
        require(missing == null) { "journal has no column $missing" }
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
        val reader = Reader()
        text.lineSequence().map { it.trimEnd('\r') }.forEach(reader::line)
        return reader.finish()
    }

    // one transaction at a time, and within it one output at a time
    private class Reader {
        private val txs = mutableListOf<ChainTx>()
        private var txid: String? = null
        private var height: Long? = null
        private val outputs = mutableListOf<ChainOutput>()
        private var value: BigDecimal? = null
        private var change = false
        private var receivedBy = false
        private var memo: String? = null

        fun line(line: String) {
            val id = txidLine.matchEntire(line)
            when {
                id != null -> { closeTx(); txid = id.groupValues[1] }
                txid == null -> Unit
                outputLine.matches(line) -> closeOutput()
                else -> field(line)
            }
        }

        private fun field(line: String) {
            minedLine.matchEntire(line)?.let { if (value == null) height = it.groupValues[1].toLong() }
            valueLine.matchEntire(line)?.let {
                value = it.groupValues[1].toBigDecimal()
                change = it.groupValues[2].contains("(Change)")
            }
            if (line.trimStart().startsWith("Received by account:")) receivedBy = true
            memoLine.matchEntire(line)?.let { memo = memoText(it.groupValues[1]) }
        }

        private fun closeOutput() {
            val v = value
            if (v != null && receivedBy && !change) outputs.add(ChainOutput(v, memo))
            value = null
            change = false
            receivedBy = false
            memo = null
        }

        private fun closeTx() {
            closeOutput()
            txid?.let { txs.add(ChainTx(it, height, outputs.toList())) }
            txid = null
            height = null
            outputs.clear()
        }

        fun finish(): List<ChainTx> {
            closeTx()
            return txs.toList()
        }
    }

    /** The text of `Memo::Text("…")` with Rust's escapes undone; null for an empty or binary memo. */
    internal fun memoText(debug: String): String? {
        val prefix = "Memo::Text(\""
        if (!debug.startsWith(prefix) || !debug.endsWith("\")")) return null
        val body = debug.substring(prefix.length, debug.length - 2)
        val out = StringBuilder()
        var i = 0
        while (i < body.length) i = unescape(body, i, out)
        return out.toString()
    }

    // appends the character or escape at [i], returns where the next one starts
    private fun unescape(body: String, i: Int, out: StringBuilder): Int {
        val c = body[i]
        if (c != '\\' || i + 1 >= body.length) {
            out.append(c)
            return i + 1
        }
        return when (val n = body[i + 1]) {
            'n' -> { out.append('\n'); i + 2 }
            't' -> { out.append('\t'); i + 2 }
            'r' -> { out.append('\r'); i + 2 }
            '0' -> { out.append('\u0000'); i + 2 }
            'u' -> {
                val end = body.indexOf('}', i)
                out.appendCodePoint(body.substring(i + 3, end).toInt(16))
                end + 1
            }
            else -> { out.append(n); i + 2 }
        }
    }
}

/** RFC 4180 records: quoted fields with doubled quotes, CRLF or LF line ends. */
internal object CsvReader {
    fun read(text: String): List<List<String>> {
        val state = State()
        var i = 0
        while (i < text.length) i = state.step(text, i)
        return state.finish()
    }

    private class State {
        val records = mutableListOf<List<String>>()
        val fields = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false

        fun step(text: String, i: Int): Int {
            val c = text[i]
            if (quoted) return quotedStep(text, i, c)
            when (c) {
                '"' -> quoted = true
                ',' -> endField()
                '\r' -> Unit
                '\n' -> endRecord()
                else -> field.append(c)
            }
            return i + 1
        }

        private fun quotedStep(text: String, i: Int, c: Char): Int = when {
            c == '"' && text.getOrNull(i + 1) == '"' -> { field.append('"'); i + 2 }
            c == '"' -> { quoted = false; i + 1 }
            else -> { field.append(c); i + 1 }
        }

        private fun endField() {
            fields.add(field.toString())
            field.clear()
        }

        private fun endRecord() {
            endField()
            records.add(fields.toList())
            fields.clear()
        }

        fun finish(): List<List<String>> {
            if (field.isNotEmpty() || fields.isNotEmpty()) endRecord()
            return records
        }
    }
}
