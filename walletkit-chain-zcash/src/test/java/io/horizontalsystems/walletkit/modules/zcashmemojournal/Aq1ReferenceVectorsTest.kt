package io.horizontalsystems.walletkit.modules.zcashmemojournal

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The shared AQ1 vectors: `aq1MemoVectors.json` holds 72 memos with the result of the fund's
 * reference parser (`parse_memo` in the Ashyq Qor `core/memo.py`). It is written by
 * `scripts/aq1-vectors/generate.py` of the Zingo fork, which runs that parser, and is copied here
 * byte for byte; the Zingo fork's TypeScript parser checks the same file.
 *
 * Mapping of the reference fields: kind `foreign` is [FundMemo.Plain], `empty` is [FundMemo.Empty];
 * `code`, `proposal`, `level` and `key` compare as they are, `choice` is yes or no; `text` is the
 * donation note, the spend receipt or the anchor digest, which the journal keeps in its display
 * form ([FundMemo.display]: control characters dropped, spaces collapsed).
 */
class Aq1ReferenceVectorsTest {

    private val vectors: List<JsonObject> by lazy {
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream("aq1MemoVectors.json")) { "vectors not found" }
        JsonParser.parseString(stream.readBytes().toString(Charsets.UTF_8)).asJsonArray.map { it.asJsonObject }
    }

    /**
     * Where the reference parser slips and the journal deliberately differs. Fields are trimmed of
     * spaces and tabs only, and the slug pattern of `core/memo.py` ends in `$`, which in Python
     * also matches before a final line break, so `re.match` accepts the slug "fund\n" that the
     * pattern is meant to refuse. The journal refuses it: the memo is plain text.
     */
    private val knownReferenceSlips = setOf("AQ1|fund\n|7KQ2M9XD|")

    @Test
    fun theOnlySlipIsTheSlugWithALineBreak() {
        val slips = vectors.filter { it.string("memo") in knownReferenceSlips }
        assertEquals(listOf("fund\n"), slips.map { it.string("slug") })
        slips.forEach { assertEquals(FundMemo.Plain("AQ1|fund |7KQ2M9XD|"), FundMemo.parse(it.string("memo"))) }
    }

    @Test
    fun theFileHoldsEveryKind() {
        assertEquals(72, vectors.size)
        assertEquals(
            setOf("donation", "spend", "vote", "anchor", "foreign", "empty"),
            vectors.map { it.string("kind") }.toSet(),
        )
    }

    @Test
    fun everyVectorReadsAsTheReferenceParserReadsIt() {
        val drift = vectors.mapNotNull { vector ->
            val memo = vector.string("memo")
            val expected = expected(vector)
            val actual = actual(FundMemo.parse(memo))
            if (expected == actual) null else "memo ${escape(memo)}\n  reference $expected\n  journal   $actual"
        }
        assertTrue("${drift.size} vectors differ:\n" + drift.joinToString("\n"), drift.isEmpty())
    }

    @Test
    fun fundMemosCountOnTheirOwnDirection() {
        // donations and votes are read on incoming rows, spends and anchors on outgoing ones
        vectors.filter { it.string("kind") in setOf("donation", "vote", "spend", "anchor") && it.string("memo") !in knownReferenceSlips }.forEach { vector ->
            val memo = vector.string("memo")
            val incoming = vector.string("kind") in setOf("donation", "vote")
            val read = MemoDirection.read(memo, incoming)
            assertEquals(escape(memo), FundMemo.parse(memo), read.parsed)
            assertTrue(escape(memo), !read.misdirected)
            assertTrue(escape(memo), MemoDirection.read(memo, !incoming).misdirected)
        }
    }

    private fun expected(vector: JsonObject): Map<String, String> {
        val memo = vector.string("memo")
        val kind = vector.string("kind")
        val fields = sortedMapOf("kind" to if (memo in knownReferenceSlips) "foreign" else kind)
        if (fields["kind"] == "foreign" || kind == "empty") return fields
        fields["slug"] = vector.string("slug")
        listOf("code", "proposal", "choice", "level", "key").forEach { name ->
            if (vector.has(name)) fields[name] = vector.get(name).asString
        }
        if (vector.has("text")) fields["text"] = FundMemo.display(vector.string("text"))
        return fields
    }

    private fun actual(memo: FundMemo): Map<String, String> = when (memo) {
        FundMemo.Empty -> sortedMapOf("kind" to "empty")
        is FundMemo.Plain -> sortedMapOf("kind" to "foreign")
        is FundMemo.Donation -> sortedMapOf("kind" to "donation", "slug" to memo.slug, "code" to memo.code, "text" to memo.note)
        is FundMemo.Spend -> sortedMapOf("kind" to "spend", "slug" to memo.slug, "text" to memo.receipt).apply {
            memo.proposal?.let { put("proposal", it.toString()) }
        }
        is FundMemo.Vote -> sortedMapOf(
            "kind" to "vote", "slug" to memo.slug, "proposal" to memo.proposal.toString(), "code" to memo.code,
            "choice" to if (memo.yes) "yes" else "no", "level" to memo.level.toString(), "key" to memo.key,
        )
        is FundMemo.Anchor -> sortedMapOf("kind" to "anchor", "slug" to memo.slug, "proposal" to memo.proposal.toString(), "text" to memo.digest)
    }

    private fun JsonObject.string(name: String): String = get(name).asString

    private fun escape(text: String): String =
        text.take(60).map { if (it.code in 32..126) it.toString() else "\\u%04x".format(it.code) }.joinToString("", "`", "`")
}
