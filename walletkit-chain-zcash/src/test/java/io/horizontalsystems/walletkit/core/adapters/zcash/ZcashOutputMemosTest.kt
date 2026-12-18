package io.horizontalsystems.walletkit.core.adapters.zcash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZcashOutputMemosTest {

    private val txA = "aa".repeat(32)
    private val txB = "0b".repeat(32)
    private val account = byteArrayOf(0x01, 0x23, 0x7f, -0x01)

    private fun memoHex(text: String): String {
        val bytes = text.toByteArray(Charsets.UTF_8).copyOf(512)
        return bytes.joinToString("") { "%02X".format(it) }
    }

    private fun table(vararg rows: String) =
        "tx | value | memo_hex\n" + "-".repeat(30) + "\n" + rows.joinToString("") { "$it\n" }

    @Test
    fun readsTheDebugTableOfTheSdk() {
        val text = table(
            "${txA.uppercase()} | 100000000 | ${memoHex("AQ1|asar|7KQ2M9XD|")}",
            "${txA.uppercase()} | 50000000 | ${memoHex("AQ1|baspana-almaty|05VA0QHP|")}",
            "${txB.uppercase()} | 7 | ",
            "$txB | 8 | null",
        )
        val outputs = ZcashOutputMemos.parse(text)
        assertEquals(listOf(txA, txB), outputs.keys.toList())
        assertEquals(
            listOf(
                ZcashOutputMemos.Output(100_000_000, "AQ1|asar|7KQ2M9XD|"),
                ZcashOutputMemos.Output(50_000_000, "AQ1|baspana-almaty|05VA0QHP|"),
            ),
            outputs.getValue(txA),
        )
        assertEquals(listOf(ZcashOutputMemos.Output(7, null), ZcashOutputMemos.Output(8, null)), outputs.getValue(txB))
    }

    @Test
    fun skipsLinesItCannotRead() {
        val text = table(
            "$txA | not a number | ",
            "short | 5 | ",
            "$txA | 5",
            "$txA | -5 | ",
            "$txA | 5 | 4G",
        )
        assertTrue(ZcashOutputMemos.parse(text).isEmpty())
        assertTrue(ZcashOutputMemos.parse("").isEmpty())
        assertTrue(ZcashOutputMemos.parse("tx | value | memo_hex\n").isEmpty())
    }

    @Test
    fun aMemoWithThePipeAndNewlinesSurvivesTheTable() {
        val memo = "AQ1|asar|OUT|P1|line one\nline | two"
        val outputs = ZcashOutputMemos.parse(table("$txA | 1 | ${memoHex(memo)}"))
        assertEquals(memo, outputs.getValue(txA).single().memo)
    }

    @Test
    fun decodesZip302Memos() {
        assertEquals("hello", ZcashOutputMemos.decodeMemo(memoHex("hello")))
        assertEquals("Сәлем", ZcashOutputMemos.decodeMemo(memoHex("Сәлем")))
        // the empty memo, an arbitrary-data memo, invalid UTF-8 and no memo at all are no text
        assertNull(ZcashOutputMemos.decodeMemo("F6" + "00".repeat(511)))
        assertNull(ZcashOutputMemos.decodeMemo("FF" + "00".repeat(511)))
        assertNull(ZcashOutputMemos.decodeMemo("C3" + "28" + "00".repeat(510)))
        assertNull(ZcashOutputMemos.decodeMemo(""))
        assertNull(ZcashOutputMemos.decodeMemo("ABC"))
    }

    @Test
    fun assignsEachMemoTheValueOfItsOwnOutput() {
        val outputs = listOf(
            ZcashOutputMemos.Output(50, "b"),
            ZcashOutputMemos.Output(7, null),
            ZcashOutputMemos.Output(100, "a"),
        )
        assertEquals(listOf(100L, 50L), ZcashOutputMemos.assign(listOf("a", "b"), outputs))
    }

    @Test
    fun aMemoWithoutItsOutputHasNoValue() {
        // the change output's memo is not among the outputs read; nor is an unknown memo
        val outputs = listOf(ZcashOutputMemos.Output(100, "a"))
        assertEquals(listOf(null, 100L, null), ZcashOutputMemos.assign(listOf("", "a", "x"), outputs))
        assertEquals(listOf<Long?>(null, null), ZcashOutputMemos.assign(listOf("a", "b"), emptyList()))
    }

    @Test
    fun theSameMemoTwiceTakesTwoOutputs() {
        val outputs = listOf(ZcashOutputMemos.Output(1, "a"), ZcashOutputMemos.Output(2, "a"))
        assertEquals(listOf(1L, 2L, null), ZcashOutputMemos.assign(listOf("a", "a", "a"), outputs))
    }

    @Test
    fun queriesOnlyTheAccountsOwnNonChangeOutputs() {
        val received = ZcashOutputMemos.query(listOf(txA, txB), account, incoming = true)
        assertTrue(received, received.contains("FROM v_tx_outputs"))
        assertTrue(received, received.contains("is_change = 0"))
        assertTrue(received, received.contains("to_account_uuid = x'01237fff'"))
        assertTrue(received, received.contains("txid IN (x'$txA', x'$txB')"))
        assertFalse(received, received.contains("from_account_uuid"))

        val sent = ZcashOutputMemos.query(listOf(txA), account, incoming = false)
        assertTrue(sent, sent.contains("from_account_uuid = x'01237fff'"))
        assertFalse(sent, sent.contains("to_account_uuid"))
    }

    @Test
    fun queryRefusesAnythingButHex() {
        assertTrue(runCatching { ZcashOutputMemos.query(listOf("aa' OR 1=1 --"), account, incoming = true) }.isFailure)
    }
}
