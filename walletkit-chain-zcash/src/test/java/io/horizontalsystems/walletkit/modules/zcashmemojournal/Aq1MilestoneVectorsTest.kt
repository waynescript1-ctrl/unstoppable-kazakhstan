package io.horizontalsystems.walletkit.modules.zcashmemojournal

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Milestone spends, `AQ1|<slug>|OUT|P<id>|M<n>|<receipt>`. `aq1MilestoneVectors.json` holds
 * what the fund's code gives for each memo: `spend_memo` and `parse_memo` of `core/memo.py`
 * (kind, slug, proposal and text, the `M<n>|` label left in the text) and the milestone and
 * note `core/governance.py` reads from that text. The 72 shared vectors stay as they are; this
 * file is the journal's own.
 */
class Aq1MilestoneVectorsTest {

    private val cases: List<JsonObject> by lazy {
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream("aq1MilestoneVectors.json")) { "vectors not found" }
        JsonParser.parseString(stream.readBytes().toString(Charsets.UTF_8)).asJsonObject
            .getAsJsonArray("cases").map { it.asJsonObject }
    }

    @Test
    fun everyCaseReadsAsTheFundReadsIt() {
        assertEquals(14, cases.size)
        val drift = cases.mapNotNull { case ->
            val memo = case.get("memo").asString
            val expected = listOf(
                case.get("slug").asString,
                case.get("proposal").nullableLong(),
                FundMemo.display(case.get("text").asString),
                case.get("milestone").nullableLong()?.toInt(),
                FundMemo.display(case.get("note").asString),
            )
            val spend = FundMemo.parse(memo) as? FundMemo.Spend
            val actual = spend?.let { listOf(it.slug, it.proposal, it.receipt, it.milestone, it.note) }
            if (expected == actual) null else "memo $memo\n  fund    $expected\n  journal $actual"
        }
        assertTrue("${drift.size} cases differ:\n" + drift.joinToString("\n"), drift.isEmpty())
    }

    @Test
    fun casesCoverLabelsThatAreNoMilestone() {
        val milestones = cases.map { it.get("milestone").nullableLong() }
        assertTrue(milestones.any { it == null })
        assertTrue(milestones.any { it == 1L } && milestones.any { it == 99L })
    }

    @Test
    fun theJournalShowsTheMilestoneBesideTheProposal() {
        val line = MemoLine.of(MemoDirection.read("AQ1|baspana-almaty|OUT|P3|M2|roof sheets", incoming = false))
        assertEquals(MemoLine(MemoBadge.Spend, "baspana-almaty · P3", "roof sheets", null, false, milestone = 2), line)
        // a label without a proposal is part of the receipt
        val bare = MemoLine.of(MemoDirection.read("AQ1|baspana-almaty|OUT|M2|roof sheets", incoming = false))
        assertEquals(MemoLine(MemoBadge.Spend, "baspana-almaty", "M2|roof sheets", null, false), bare)
    }

    private fun JsonElement.nullableLong(): Long? = if (isJsonNull) null else asLong
}
