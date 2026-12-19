package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class MemoJournalTest {

    private fun entry(id: String, amount: String, vararg memos: String, height: Long? = 100) =
        MemoJournal.entry(id, height, 1_700_000_000, BigDecimal(amount), memos.toList())

    private val entries = listOf(
        entry("aa11", "0.5", "AQ1|asar|7KQ2M9XD|hello"),
        entry("bb22", "1.25", "AQ1|asar|05VA0QHP|", "second memo"),
        entry("cc33", "0.01"),
        entry("dd44", "2", "� broken", height = null),
    )

    @Test
    fun emptyMemosTakeNoRow() {
        assertTrue(entries[2].memos.isEmpty())
        assertEquals(2, entries[1].memos.size)
    }

    @Test
    fun blankQueryKeepsEverything() {
        assertEquals(entries, MemoJournal.filter(entries, "  "))
    }

    @Test
    fun searchFindsDonorCodeInAnyCaseAndInSecondMemo() {
        assertEquals(listOf("aa11"), MemoJournal.filter(entries, "7kq2m9xd").map { it.txId })
        assertEquals(listOf("bb22"), MemoJournal.filter(entries, "second").map { it.txId })
        assertEquals(listOf("cc33"), MemoJournal.filter(entries, "CC3").map { it.txId })
    }

    @Test
    fun searchFindsDonationByCodeAsTheReceiptWritesIt() {
        assertEquals(listOf("aa11"), MemoJournal.filter(entries, "7KQ2-M9XD-F").map { it.txId })
        assertEquals(listOf("aa11"), MemoJournal.filter(entries, " 7kq2 m9xd ").map { it.txId })
        assertEquals(listOf("bb22"), MemoJournal.filter(entries, "o5va-oqhp-z").map { it.txId })
        assertEquals(listOf("aa11"), MemoJournal.filter(entries, "7KQ2-M9").map { it.txId })
    }

    @Test
    fun searchByCodeWithWrongCheckSymbolFindsNothing() {
        assertTrue(MemoJournal.filter(entries, "7KQ2-M9XD-Z").isEmpty())
    }

    @Test
    fun searchByCodeFindsVotesOfTheDonor() {
        val withVote = entries + entry("vv55", "0.0001", "AQ1|asar|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA")
        assertEquals(listOf("bb22", "vv55"), MemoJournal.filter(withVote, "05VA-0QHP-Z").map { it.txId })
    }

    @Test
    fun totalsCoverVisibleRowsOnly() {
        val all = MemoJournal.totals(entries)
        assertEquals(4, all.count)
        assertEquals(0, BigDecimal("3.76").compareTo(all.sum))
        val shown = MemoJournal.totals(MemoJournal.filter(entries, "asar"))
        assertEquals(2, shown.count)
        assertEquals(0, BigDecimal("1.75").compareTo(shown.sum))
        assertEquals(0, MemoJournal.totals(emptyList()).count)
    }

    @Test
    fun confirmations() {
        assertEquals(11, entries[0].confirmations(110))
        assertEquals(0, entries[3].confirmations(110))
        assertEquals(0, entries[0].confirmations(null))
        assertEquals(0, entries[0].confirmations(50))
    }

    @Test
    fun limit_keepsTheNewestEntries() {
        val entries = (1..MemoJournal.MAX_ENTRIES + 5).map {
            MemoJournal.entry("tx$it", it.toLong(), it.toLong(), java.math.BigDecimal.ONE, listOf("m$it"))
        }
        val limited = MemoJournal.limit(entries)
        assertEquals(MemoJournal.MAX_ENTRIES, limited.size)
        assertEquals("tx1", limited.first().txId)
    }

    private val voteMemo = "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA"

    private val mixed = listOf(
        entry("don1", "1", "AQ1|baspana-almaty|7KQ2M9XD|for the shelter"),
        entry("vot1", "0.0001", voteMemo),
        entry("both", "0.5", "AQ1|auyl-mektep|05VA0QHP|books", voteMemo),
        entry("spnd", "0.2", "AQ1|auyl-mektep|OUT|invoice 118"),
        entry("plan", "0.3", "Thanks for lunch"),
        entry("none", "0.4"),
    )

    @Test
    fun kindAllKeepsEverything() {
        assertEquals(mixed, MemoJournal.filter(mixed, "", MemoJournalKind.All))
    }

    @Test
    fun kindDonationsKeepsEntriesWithAnyDonationMemo() {
        assertEquals(listOf("don1", "both"), MemoJournal.filter(mixed, "", MemoJournalKind.Donations).map { it.txId })
    }

    @Test
    fun kindVotesKeepsEntriesWithAnyVoteMemo() {
        assertEquals(listOf("vot1", "both"), MemoJournal.filter(mixed, "", MemoJournalKind.Votes).map { it.txId })
    }

    @Test
    fun kindAndQueryAreCombined() {
        assertEquals(listOf("both"), MemoJournal.filter(mixed, "books", MemoJournalKind.Votes).map { it.txId })
        assertEquals(emptyList<String>(), MemoJournal.filter(mixed, "lunch", MemoJournalKind.Donations).map { it.txId })
        assertEquals(listOf("plan"), MemoJournal.filter(mixed, "lunch", MemoJournalKind.All).map { it.txId })
    }

    @Test
    fun malformedVoteIsNotAVote() {
        val broken = listOf(entry("bad", "1", "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|maybe|0.7NS9NANXQWWV3HWA"))
        assertTrue(MemoJournal.filter(broken, "", MemoJournalKind.Votes).isEmpty())
        assertTrue(MemoJournal.filter(broken, "", MemoJournalKind.Donations).isEmpty())
    }

    @Test
    fun campaignIsTheSlugOfTheFirstFundMemo() {
        assertEquals("baspana-almaty", MemoJournal.campaign(mixed[0]))
        assertEquals("auyl-mektep", MemoJournal.campaign(mixed[2]))
        assertEquals(null, MemoJournal.campaign(mixed[3]))
        assertEquals(null, MemoJournal.campaign(mixed[4]))
        assertEquals(null, MemoJournal.campaign(mixed[5]))
        assertEquals("asar", MemoJournal.campaign(entry("x", "1", "plain first", "AQ1|asar|7KQ2M9XD|")))
    }

    @Test
    fun campaignTotalsGroupBySlugLargestSumFirst() {
        val totals = MemoJournal.campaignTotals(mixed)
        assertEquals(listOf("baspana-almaty", "auyl-mektep"), totals.map { it.slug })
        assertEquals(2, totals[0].count)
        assertEquals(0, BigDecimal("1.0001").compareTo(totals[0].sum))
        // "spnd" is an incoming spend memo: it does not count, so it names no campaign
        assertEquals(1, totals[1].count)
        assertEquals(0, BigDecimal("0.5").compareTo(totals[1].sum))
    }

    @Test
    fun campaignTotalsBreakTiesBySlugAndSkipPlainEntries() {
        val tied = listOf(
            entry("1", "1", "AQ1|zeta|7KQ2M9XD|"),
            entry("2", "1", "AQ1|alpha|7KQ2M9XD|"),
            entry("3", "5", "no fund memo"),
        )
        assertEquals(listOf("alpha", "zeta"), MemoJournal.campaignTotals(tied).map { it.slug })
        assertTrue(MemoJournal.campaignTotals(emptyList()).isEmpty())
    }

    @Test
    fun campaignTotalsFollowTheFilter() {
        val votes = MemoJournal.campaignTotals(MemoJournal.filter(mixed, "", MemoJournalKind.Votes))
        assertEquals(listOf(CampaignTotals("auyl-mektep", 1, BigDecimal("0.5")), CampaignTotals("baspana-almaty", 1, BigDecimal("0.0001"))), votes)
    }

    @Test
    fun donorCodeIsTheCodeOfTheFirstDonationOrVote() {
        assertEquals("7KQ2M9XD", MemoJournal.donorCode(mixed[0]))
        assertEquals("05VA0QHP", MemoJournal.donorCode(mixed[1]))
        assertEquals(null, MemoJournal.donorCode(mixed[3]))
        assertEquals(null, MemoJournal.donorCode(mixed[4]))
        assertEquals(null, MemoJournal.donorCode(mixed[5]))
    }

    @Test
    fun copyValueIsTheDonorCodeOrTheTransactionId() {
        assertEquals("7KQ2M9XD", MemoJournal.copyValue(mixed[0]))
        assertEquals("05VA0QHP", MemoJournal.copyValue(mixed[1]))
        assertEquals("spnd", MemoJournal.copyValue(mixed[3]))
        assertEquals("none", MemoJournal.copyValue(mixed[5]))
    }

    private fun out(id: String, amount: String, vararg memos: String) =
        MemoJournal.entry(id, 100, 1_700_000_000, BigDecimal(amount), memos.toList(), incoming = false)

    private val withOutgoing = listOf(
        entry("don1", "1", "AQ1|baspana-almaty|7KQ2M9XD|for the shelter"),
        entry("don2", "2", "AQ1|baspana-almaty|05VA0QHP|"),
        out("spd1", "0.4001", "AQ1|baspana-almaty|OUT|P1|receipt 12"),
        out("anc1", "0.0001", "AQ1|baspana-almaty|PROP|P1|fa5facd07f7b43058606b6460ff411d6412cd1f0e34f0164809960926e4dd419"),
        entry("fake", "0.001", "AQ1|baspana-almaty|OUT|P1|forged receipt"),
        out("rent", "0.2", "office rent"),
    )

    @Test
    fun totalsSplitReceivedAndSent() {
        val totals = MemoJournal.totals(withOutgoing)
        assertEquals(3, totals.count)
        assertEquals(0, BigDecimal("3.001").compareTo(totals.sum))
        assertEquals(3, totals.sentCount)
        assertEquals(0, BigDecimal("0.6002").compareTo(totals.sentSum))
    }

    @Test
    fun campaignTotalsCountReceivedAndSpentApart() {
        val totals = MemoJournal.campaignTotals(withOutgoing)
        assertEquals(1, totals.size)
        val baspana = totals.single()
        assertEquals("baspana-almaty", baspana.slug)
        // the forged incoming spend names no campaign; the plain outgoing rent neither
        assertEquals(4, baspana.count)
        assertEquals(0, BigDecimal("3").compareTo(baspana.sum))
        assertEquals(0, BigDecimal("0.4002").compareTo(baspana.spent))
    }

    @Test
    fun spendsKindKeepsCountedSpendsOnly() {
        assertEquals(listOf("spd1"), MemoJournal.filter(withOutgoing, "", MemoJournalKind.Spends).map { it.txId })
        assertEquals(listOf("don1", "don2"), MemoJournal.filter(withOutgoing, "", MemoJournalKind.Donations).map { it.txId })
    }

    @Test
    fun forgedSpendIsStillFoundBySearch() {
        assertEquals(listOf("fake"), MemoJournal.filter(withOutgoing, "forged").map { it.txId })
    }

    @Test
    fun campaignRowOfTheSpendsFilterCountsTheSpend() {
        val spends = MemoJournal.campaignTotals(MemoJournal.filter(withOutgoing, "", MemoJournalKind.Spends))
        val baspana = spends.single()
        assertEquals(1, baspana.count)
        assertEquals(0, BigDecimal.ZERO.compareTo(baspana.sum))
        assertEquals(0, BigDecimal("0.4001").compareTo(baspana.spent))
        assertEquals(listOf(CampaignAmount.Spent(BigDecimal("0.4001"))), baspana.amounts())
    }

    @Test
    fun campaignRowCountsEveryRowTheFilterShows() {
        MemoJournalKind.entries.forEach { kind ->
            val rows = MemoJournal.filter(withOutgoing, "", kind)
            val counted = rows.count { MemoJournal.campaign(it) != null }
            assertEquals(kind.name, counted, MemoJournal.campaignTotals(rows).sumOf { it.count })
        }
    }

    @Test
    fun campaignAmountsShowTheNonZeroParts() {
        val both = CampaignTotals("a", 3, BigDecimal("3"), BigDecimal("0.4"))
        assertEquals(listOf(CampaignAmount.Received(BigDecimal("3")), CampaignAmount.Spent(BigDecimal("0.4"))), both.amounts())
        val received = CampaignTotals("a", 1, BigDecimal("1"))
        assertEquals(listOf(CampaignAmount.Received(BigDecimal("1"))), received.amounts())
        // an anchor sent to self with no fee known: the row still shows an amount
        val nothing = CampaignTotals("a", 1, BigDecimal.ZERO)
        assertEquals(listOf(CampaignAmount.Received(BigDecimal.ZERO)), nothing.amounts())
    }

    @Test
    fun spendOnlyCampaignsSortBySpent() {
        val rows = listOf(
            out("s1", "0.1", "AQ1|alpha|OUT|small"),
            out("s2", "0.9", "AQ1|zeta|OUT|large"),
        )
        assertEquals(listOf("zeta", "alpha"), MemoJournal.campaignTotals(rows).map { it.slug })
    }

    @Test
    fun campaignFilterKeepsThatCampaignInBothDirections() {
        val rows = MemoJournal.filter(withOutgoing, "", campaign = "baspana-almaty")
        assertEquals(listOf("don1", "don2", "spd1", "anc1"), rows.map { it.txId })
        assertEquals(listOf("auyl-mektep"), MemoJournal.filter(mixed, "", campaign = "auyl-mektep").map { MemoJournal.campaign(it) }.distinct())
        assertEquals(listOf("both"), MemoJournal.filter(mixed, "", campaign = "auyl-mektep").map { it.txId })
    }

    @Test
    fun campaignFilterCombinesWithKindAndQuery() {
        assertEquals(listOf("spd1"), MemoJournal.filter(withOutgoing, "", MemoJournalKind.Spends, "baspana-almaty").map { it.txId })
        assertEquals(listOf("don1"), MemoJournal.filter(withOutgoing, "shelter", campaign = "baspana-almaty").map { it.txId })
        assertTrue(MemoJournal.filter(withOutgoing, "", MemoJournalKind.Votes, "baspana-almaty").isEmpty())
        assertTrue(MemoJournal.filter(withOutgoing, "", campaign = "no-such-campaign").isEmpty())
    }

    @Test
    fun campaignFilterLeavesOutEntriesWithoutACampaign() {
        // the forged incoming spend quotes the slug but names no campaign; the search still finds it
        assertTrue(MemoJournal.filter(withOutgoing, "forged", campaign = "baspana-almaty").isEmpty())
        assertEquals(listOf("fake"), MemoJournal.filter(withOutgoing, "forged").map { it.txId })
    }

    @Test
    fun campaignTotalsOfAFilteredCampaignAreThatCampaignOnly() {
        val totals = MemoJournal.campaignTotals(MemoJournal.filter(mixed, "", campaign = "baspana-almaty"))
        assertEquals(listOf(CampaignTotals("baspana-almaty", 2, BigDecimal("1.0001"))), totals)
    }

    @Test
    fun tappingACampaignTogglesTheSelection() {
        assertEquals("asar", CampaignSelection.toggle(null, "asar"))
        assertEquals(null, CampaignSelection.toggle("asar", "asar"))
        assertEquals("baspana-almaty", CampaignSelection.toggle("asar", "baspana-almaty"))
    }

    @Test
    fun anUnminedTransactionPastItsExpiryHeightIsExpired() {
        // as the SDK decides: unmined, an expiry height set (0 means none) and the chain at it
        assertTrue(JournalExpiry.expired(minedHeight = null, expiryHeight = 120, tipHeight = 120))
        assertTrue(JournalExpiry.expired(minedHeight = null, expiryHeight = 120, tipHeight = 500))
        assertFalse(JournalExpiry.expired(minedHeight = null, expiryHeight = 120, tipHeight = 119))
        assertFalse(JournalExpiry.expired(minedHeight = 110, expiryHeight = 120, tipHeight = 500))
        assertFalse(JournalExpiry.expired(minedHeight = null, expiryHeight = 0, tipHeight = 500))
        assertFalse(JournalExpiry.expired(minedHeight = null, expiryHeight = null, tipHeight = 500))
        assertFalse(JournalExpiry.expired(minedHeight = null, expiryHeight = 120, tipHeight = null))
    }

    @Test
    fun limit_isTheNewestThousand() {
        val entries = (1..1001).map {
            MemoJournal.entry("tx$it", it.toLong(), it.toLong(), java.math.BigDecimal.ONE, listOf("m$it"))
        }
        val limited = MemoJournal.limit(entries)
        assertEquals(1000, limited.size)
        assertEquals("tx1000", limited.last().txId)
    }
}
