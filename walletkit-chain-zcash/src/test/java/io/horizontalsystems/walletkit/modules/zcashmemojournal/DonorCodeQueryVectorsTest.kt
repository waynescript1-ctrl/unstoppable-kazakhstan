package io.horizontalsystems.walletkit.modules.zcashmemojournal

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * The shared donor search vectors: `donorSearchVectors.json` holds queries searched against donor
 * codes of the AQ1 vectors, each with its kind (match, none or mismatch), the code it names and
 * the codes it finds. The Zingo fork writes the file from its History search and checks it too;
 * it is copied here byte for byte.
 */
class DonorCodeQueryVectorsTest {

    private val vectors: JsonObject by lazy {
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream("donorSearchVectors.json")) { "vectors not found" }
        JsonParser.parseString(stream.readBytes().toString(Charsets.UTF_8)).asJsonObject
    }

    private val codes: List<String> by lazy { vectors.getAsJsonArray("codes").map { it.asString } }

    private val cases: List<JsonObject> by lazy { vectors.getAsJsonArray("cases").map { it.asJsonObject } }

    private val entries: List<MemoJournalEntry> by lazy {
        codes.mapIndexed { i, code -> MemoJournal.entry("tx$i", 100, 1_700_000_000, BigDecimal.ONE, listOf("AQ1|fund|$code|")) }
    }

    @Test
    fun theFileHoldsEveryKind() {
        assertTrue(cases.size >= 40)
        assertTrue(cases.map { it.get("kind").asString }.toSet() == setOf("match", "none", "mismatch"))
    }

    @Test
    fun everyQueryReadsAsTheZingoForkReadsIt() {
        val drift = cases.mapNotNull { case ->
            val query = case.get("query").asString
            val expected = listOf(
                case.get("normalized").takeUnless { it.isJsonNull }?.asString,
                case.get("kind").asString == "mismatch",
                case.getAsJsonArray("matches").map { it.asString },
            )
            val found = MemoJournal.filter(entries, query).map { codes[it.txId.removePrefix("tx").toInt()] }
            val actual = listOf(DonorCodeQuery.key(query.trim()), DonorCodeQuery.checkSymbolMismatch(query), found)
            if (expected == actual) null else "query ${escape(query)}\n  zingo   $expected\n  journal $actual"
        }
        assertTrue("${drift.size} queries differ:\n" + drift.joinToString("\n"), drift.isEmpty())
    }

    private fun escape(text: String): String =
        text.map { if (it.code in 0x21..0x7e) it.toString() else "\\u%04x".format(it.code) }.joinToString("")
}
