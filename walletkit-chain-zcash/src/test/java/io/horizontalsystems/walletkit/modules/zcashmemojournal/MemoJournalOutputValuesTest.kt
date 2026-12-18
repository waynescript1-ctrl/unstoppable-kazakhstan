package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** A transaction whose memos name several campaigns: each one gets the value of its own output. */
class MemoJournalOutputValuesTest {

    private fun d(value: String) = BigDecimal(value)

    private fun incoming(id: String, amount: String, memos: List<String>, values: List<String?>) =
        MemoJournal.entry(id, 100, 1_700_000_000, d(amount), memos, incoming = true, memoValues = values.map { it?.let(::d) })

    private fun outgoing(id: String, amount: String, memos: List<String>, values: List<String?>) =
        MemoJournal.entry(id, 100, 1_700_000_000, d(amount), memos, incoming = false, memoValues = values.map { it?.let(::d) })

    private val asar = "AQ1|asar|7KQ2M9XD|"
    private val baspana = "AQ1|baspana-almaty|05VA0QHP|for the shelter"

    private fun assertAmount(expected: String, actual: BigDecimal?) =
        assertEquals("$expected vs $actual", 0, d(expected).compareTo(actual ?: error("no amount")))

    @Test
    fun entryKeepsEachMemosOutputValueAfterEmptyMemosAreDropped() {
        val entry = incoming("t", "1.5", listOf("", asar, baspana), listOf("0.1", "1", "0.5"))
        assertEquals(listOf(asar, baspana), entry.memos.map { it.text })
        assertAmount("1", entry.memos[0].value)
        assertAmount("0.5", entry.memos[1].value)
    }

    @Test
    fun memosWithoutValuesKeepNone() {
        val entry = MemoJournal.entry("t", 100, 1, d("1"), listOf(asar, baspana))
        assertTrue(entry.memos.all { it.value == null })
        // fewer values than memos: the rest stay unknown
        assertNull(incoming("t", "1", listOf(asar, baspana), listOf("1")).memos[1].value)
    }

    @Test
    fun donationsToTwoCampaignsSplitByOutput() {
        val entry = incoming("t", "1.5", listOf(asar, baspana), listOf("1", "0.5"))
        val shares = CampaignShares.of(entry)
        assertEquals(listOf("asar", "baspana-almaty"), shares.keys.toList())
        assertAmount("1", shares["asar"])
        assertAmount("0.5", shares["baspana-almaty"])

        val totals = MemoJournal.campaignTotals(listOf(entry)).associateBy { it.slug }
        assertAmount("1", totals.getValue("asar").sum)
        assertAmount("0.5", totals.getValue("baspana-almaty").sum)
        assertEquals(1, totals.getValue("baspana-almaty").count)
    }

    @Test
    fun aSplitEntryShowsUnderEachOfItsCampaigns() {
        val entry = incoming("t", "1.5", listOf(asar, baspana), listOf("1", "0.5"))
        assertEquals(listOf("t"), MemoJournal.filter(listOf(entry), "", campaign = "asar").map { it.txId })
        assertEquals(listOf("t"), MemoJournal.filter(listOf(entry), "", campaign = "baspana-almaty").map { it.txId })
        // a campaign row's count is the rows its filter shows
        val rows = MemoJournal.filter(listOf(entry), "", campaign = "baspana-almaty")
        assertEquals(1, MemoJournal.campaignTotals(rows).single { it.slug == "baspana-almaty" }.count)
    }

    @Test
    fun whatNoFundOutputCarriesStaysWithTheFirstCampaign() {
        // two spends of 0.4 and 0.2; the fee of 0.0001 left the account too
        val entry = outgoing(
            "s", "0.6001",
            listOf("AQ1|asar|OUT|P1|invoice 7", "AQ1|baspana-almaty|OUT|P2|invoice 8"),
            listOf("0.4", "0.2"),
        )
        val totals = MemoJournal.campaignTotals(listOf(entry)).associateBy { it.slug }
        assertAmount("0.4001", totals.getValue("asar").spent)
        assertAmount("0.2", totals.getValue("baspana-almaty").spent)
    }

    @Test
    fun sharesAlwaysAddUpToTheEntryAmount() {
        val entries = listOf(
            incoming("a", "1.5", listOf(asar, baspana), listOf("1", "0.5")),
            incoming("b", "2", listOf(asar, "thanks", baspana), listOf("0.3", "1", "0.2")),
            incoming("c", "1", listOf(asar, baspana), listOf("1", null)),
            incoming("d", "1", listOf(asar), listOf("0.4")),
        )
        entries.forEach { entry ->
            val total = CampaignShares.of(entry).values.fold(BigDecimal.ZERO, BigDecimal::add)
            assertAmount(entry.amount.toPlainString(), total)
        }
    }

    @Test
    fun anUnknownOutputValueKeepsTheWholeAmountOnTheFirstCampaign() {
        val entry = incoming("t", "1.5", listOf(asar, baspana), listOf("1", null))
        assertEquals(listOf("asar"), CampaignShares.of(entry).keys.toList())
        assertAmount("1.5", CampaignShares.of(entry)["asar"])
        assertTrue(MemoJournal.filter(listOf(entry), "", campaign = "baspana-almaty").isEmpty())
    }

    @Test
    fun outputValuesAboveTheAmountKeepTheWholeAmountOnTheFirstCampaign() {
        val entry = incoming("t", "1", listOf(asar, baspana), listOf("1", "0.5"))
        assertEquals(mapOf("asar" to d("1")), CampaignShares.of(entry))
    }

    @Test
    fun oneCampaignTakesTheWholeAmountWhateverItsOutputs() {
        val vote = "AQ1|asar|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA"
        val entry = incoming("t", "1.5", listOf(asar, vote, "thanks"), listOf("1", "0.0001", "0.4999"))
        assertEquals(mapOf("asar" to d("1.5")), CampaignShares.of(entry))
    }

    @Test
    fun aMisdirectedMemoNamesNoCampaignEvenWithAValue() {
        // a spend memo on an incoming row is plain text: the donation's campaign takes everything
        val entry = incoming("t", "1.5", listOf(asar, "AQ1|baspana-almaty|OUT|P1|forged"), listOf("1", "0.5"))
        assertEquals(mapOf("asar" to d("1.5")), CampaignShares.of(entry))
    }

    @Test
    fun anEntryWithoutAFundMemoHasNoShares() {
        assertTrue(CampaignShares.of(incoming("t", "1", listOf("thanks"), listOf("1"))).isEmpty())
    }
}
