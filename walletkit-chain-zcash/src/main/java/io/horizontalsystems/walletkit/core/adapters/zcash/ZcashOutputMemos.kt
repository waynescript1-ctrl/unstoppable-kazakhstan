package io.horizontalsystems.walletkit.core.adapters.zcash

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * The value of the output each memo came in. The SDK's typed API gives the memos of a transaction
 * and its output pools but no output values, so these are read from the SDK's own output view
 * (`v_tx_outputs`) through `Synchronizer.debugQuery`, which returns the rows as a text table.
 * Only hex and numbers are selected, so a memo's `|` or line breaks cannot break that table.
 * Whatever cannot be read leaves the memo without a value, and the journal then keeps the whole
 * transaction amount, as it does without this.
 */
object ZcashOutputMemos {

    /** One output of the account: its [value] in zatoshi and its memo as text, if it has one. */
    data class Output(val value: Long, val memo: String?)

    private const val MEMO_TEXT_MAX_LEAD = 0xF4
    private val hexOnly = Regex("[0-9a-fA-F]*")

    /**
     * The query for the outputs of [txIdsHex] that belong to the account: on an [incoming]
     * transaction the notes it received, on an outgoing one what it sent; change is left out on
     * both.
     */
    fun query(txIdsHex: List<String>, accountUuid: ByteArray, incoming: Boolean): String {
        require(txIdsHex.isNotEmpty() && txIdsHex.all { it.matches(hexOnly) }) { "txids must be hex" }
        val account = if (incoming) "to_account_uuid" else "from_account_uuid"
        return "SELECT hex(txid) AS tx, value, hex(memo) AS memo_hex FROM v_tx_outputs" +
            " WHERE is_change = 0 AND $account = x'${accountUuid.toHex()}'" +
            " AND txid IN (${txIdsHex.joinToString(", ") { "x'$it'" }})"
    }

    /** The rows of the [query]'s table by transaction id (lowercase hex), in table order. */
    fun parse(table: String): Map<String, List<Output>> =
        table.lineSequence()
            .mapNotNull(::row)
            .groupBy({ it.first }, { it.second })

    private fun row(line: String): Pair<String, Output>? {
        // A memo-less (transparent) output's hex is empty, or "null" as the table writes NULL
        val parts = line.split(" | ").map { it.trim() }.map { if (it == "null") "" else it }
        val value = parts.getOrNull(1)?.toLongOrNull()
        val readable = parts.size == 3 && value != null && value >= 0 &&
            parts[0].length == TXID_HEX_LENGTH && parts[0].matches(hexOnly) &&
            parts[2].length % 2 == 0 && parts[2].matches(hexOnly)
        return if (readable && value != null) parts[0].lowercase() to Output(value, decodeMemo(parts[2])) else null
    }

    /**
     * A ZIP 302 memo as text: a first byte up to 0xF4 is UTF-8 text padded with zeros. The empty
     * memo (0xF6), arbitrary data and invalid UTF-8 are no text.
     */
    fun decodeMemo(hex: String): String? {
        val bytes = hex.takeIf { it.isNotEmpty() && it.length % 2 == 0 && it.matches(hexOnly) }
            ?.chunked(2)?.map { it.toInt(16).toByte() }?.toByteArray()
        val text = bytes?.takeIf { (it[0].toInt() and 0xFF) <= MEMO_TEXT_MAX_LEAD }
            ?.let { it.copyOf(it.indexOfLast { b -> b != 0.toByte() } + 1) }
        return text?.let { utf8(it) }
    }

    private fun utf8(bytes: ByteArray): String? = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (_: CharacterCodingException) {
        null
    }

    /**
     * The value of each of [memos] (in the SDK's order): the first output not taken yet whose memo
     * is the same text, or null when there is none, such as the memo of a change output.
     */
    fun assign(memos: List<String>, outputs: List<Output>): List<Long?> {
        val taken = BooleanArray(outputs.size)
        return memos.map { memo ->
            val index = outputs.indices.firstOrNull { !taken[it] && outputs[it].memo == memo }
            index?.let {
                taken[it] = true
                outputs[it].value
            }
        }
    }

    private const val TXID_HEX_LENGTH = 64

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
