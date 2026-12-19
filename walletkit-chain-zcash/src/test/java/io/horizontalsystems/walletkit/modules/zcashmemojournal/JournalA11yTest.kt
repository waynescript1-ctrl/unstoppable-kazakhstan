package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class JournalA11yTest {

    private fun entry(id: String, vararg memos: String, incoming: Boolean = true, height: Long? = 100) =
        MemoJournal.entry(id, height, 1_700_000_000, BigDecimal("0.05"), memos.toList(), incoming)

    private val words = JournalA11y.Words(
        received = { "Received $it" },
        sent = { "Sent $it" },
        pending = "Pending",
        confirmations = { "$it confirmations" },
        badge = { it.name },
        vote = { if (it) "Yes" else "No" },
        milestone = { "Milestone $it" },
        notCounted = "Not counted",
        noMemo = "No memo",
    )

    private fun label(entry: MemoJournalEntry, date: String? = "17 Dec") =
        JournalA11y.entryLabel(entry, tipHeight = 102, amount = "0.05 ZEC", date = date, words = words)

    @Test
    fun donationReadsAsOneSentence() {
        assertEquals(
            "Donation, baspana-almaty, 7KQ2M9XD, for the shelter, Received 0.05 ZEC, 3 confirmations, 17 Dec",
            label(entry("d", "AQ1|baspana-almaty|7KQ2M9XD|for the shelter")),
        )
    }

    @Test
    fun milestoneSpendReadsItsMilestoneAndTheReceiptWithoutTheLabel() {
        assertEquals(
            "Spend, baspana-almaty, P3, Milestone 2, roof sheets, Sent 0.05 ZEC, 3 confirmations, 17 Dec",
            label(entry("s", "AQ1|baspana-almaty|OUT|P3|M2|roof sheets", incoming = false)),
        )
    }

    @Test
    fun voteReadsItsChoiceAsAWord() {
        assertEquals(
            "Vote, baspana-almaty, P1, 05VA0QHP, No, Received 0.05 ZEC, 3 confirmations, 17 Dec",
            label(entry("v", "AQ1|baspana-almaty|VOTE|P1|05VA0QHP|no|0.7NS9NANXQWWV3HWA")),
        )
    }

    @Test
    fun spendIsSentAndPendingWhileUnmined() {
        assertEquals(
            "Spend, baspana-almaty, P1, receipt 12, Sent 0.05 ZEC, Pending",
            label(entry("s", "AQ1|baspana-almaty|OUT|P1|receipt 12", incoming = false, height = null), date = null),
        )
    }

    @Test
    fun everyMemoIsReadAndAWrongDirectionSaysSo() {
        assertEquals(
            "AQ1|a|OUT|forged, Not counted, thanks, Received 0.05 ZEC, 3 confirmations, 17 Dec",
            label(entry("f", "AQ1|a|OUT|forged", "thanks")),
        )
    }

    @Test
    fun rowWithoutMemoSaysSo() {
        assertEquals("No memo, Received 0.05 ZEC, 3 confirmations, 17 Dec", label(entry("n")))
    }

    @Test
    fun tapCopiesTheDonorCodeOrTheTransactionId() {
        assertEquals(JournalA11y.CopyAction.DonorCode, JournalA11y.copyAction(entry("d", "AQ1|a|7KQ2M9XD")))
        assertEquals(JournalA11y.CopyAction.DonorCode, JournalA11y.copyAction(entry("v", "AQ1|a|VOTE|P1|05VA0QHP|yes|0.7NS9NANXQWWV3HWA")))
        assertEquals(JournalA11y.CopyAction.TxId, JournalA11y.copyAction(entry("p", "thanks")))
        assertEquals(JournalA11y.CopyAction.TxId, JournalA11y.copyAction(entry("n")))
    }

    @Test
    fun campaignTapNarrowsOrWidens() {
        assertEquals(JournalA11y.CampaignAction.ShowOnly, JournalA11y.campaignAction(selected = false))
        assertEquals(JournalA11y.CampaignAction.ShowAll, JournalA11y.campaignAction(selected = true))
    }

    @Test
    fun rowWithoutTimestampLeavesTheDateOut() {
        val undated = MemoJournal.entry("u", 100, 0, BigDecimal("0.05"), listOf("thanks"))
        assertEquals("thanks, Received 0.05 ZEC, 3 confirmations", label(undated))
    }
}
