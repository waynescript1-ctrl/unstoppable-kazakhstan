package io.horizontalsystems.walletkit.modules.zcashclaim

import io.horizontalsystems.walletkit.modules.zcashclaim.ClaimEvent.Cancel
import io.horizontalsystems.walletkit.modules.zcashclaim.ClaimEvent.FundingDropped
import io.horizontalsystems.walletkit.modules.zcashclaim.ClaimEvent.FundingMined
import io.horizontalsystems.walletkit.modules.zcashclaim.ClaimEvent.FundingSent
import io.horizontalsystems.walletkit.modules.zcashclaim.ClaimEvent.SpendConfirmed
import io.horizontalsystems.walletkit.modules.zcashclaim.ClaimEvent.SpendDropped
import io.horizontalsystems.walletkit.modules.zcashclaim.ClaimEvent.SpendSeen
import io.horizontalsystems.walletkit.modules.zcashclaim.ClaimEvent.Tip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ClaimLinkMachineTest {
    private val funded = listOf(FundingSent("f1"), FundingMined(height = 1000, zatoshi = 123_001_000))

    private fun run(vararg events: ClaimEvent) = ClaimLinkMachine.run(events.toList())

    @Test
    fun claimedByTheRecipient() {
        val s = ClaimLinkMachine.run(funded + listOf(SpendSeen("c1", bySender = false), SpendConfirmed("c1", 3)))
        assertEquals(ClaimStatus.Claiming, s.status)
        // not final before 10 confirmations
        assertFalse(s.keyCanBeForgotten)
        val done = ClaimLinkMachine.next(s, SpendConfirmed("c1", 10))
        assertEquals(ClaimStatus.Claimed, done.status)
        assertTrue(done.keyCanBeForgotten)
    }

    @Test
    fun reclaimedBySender() {
        val s = ClaimLinkMachine.run(funded + listOf(SpendSeen("s1", bySender = true), SpendConfirmed("s1", 10)))
        assertEquals(ClaimStatus.Reclaimed, s.status)
    }

    @Test
    fun aLinkIsOneTime() {
        // after Claimed nothing reopens it: neither another spend nor a late funding event
        val claimed = ClaimLinkMachine.run(funded + listOf(SpendSeen("c1", false), SpendConfirmed("c1", 10)))
        listOf(SpendSeen("c2", false), SpendSeen("s1", true), FundingMined(2000, 5), FundingDropped, Tip(99_999), Cancel)
            .forEach { assertEquals(it.toString(), ClaimStatus.Claimed, ClaimLinkMachine.next(claimed, it).status) }
    }

    @Test
    fun theSendersDeadlineOnlyOffersTheSweep() {
        val atDeadline = ClaimLinkMachine.run(funded + Tip(1000 + ClaimState.DEFAULT_EXPIRY_BLOCKS))
        assertEquals(ClaimStatus.Expired, atDeadline.status)
        assertTrue(atDeadline.canReclaim)
        val before = ClaimLinkMachine.run(funded + Tip(1000 + ClaimState.DEFAULT_EXPIRY_BLOCKS - 1))
        assertEquals(ClaimStatus.Funded, before.status)
        // the link is still claimable after the sender's deadline: there is no expiry on chain
        val lateClaim = ClaimLinkMachine.next(atDeadline, SpendSeen("c1", bySender = false))
        assertEquals(ClaimStatus.Claiming, lateClaim.status)
    }

    @Test
    fun raceBetweenClaimAndSweepFirstSpendHolds() {
        val claiming = ClaimLinkMachine.run(funded + SpendSeen("c1", bySender = false))
        val sweepTooLate = ClaimLinkMachine.next(claiming, SpendSeen("s1", bySender = true))
        assertEquals(ClaimStatus.Claiming, sweepTooLate.status)
        assertEquals("c1", sweepTooLate.spendTxid)
        // confirmations of the other transaction do not finish the claim
        assertEquals(ClaimStatus.Claiming, ClaimLinkMachine.next(sweepTooLate, SpendConfirmed("s1", 10)).status)
    }

    @Test
    fun anExpiredClaimTransactionPutsTheLinkBack() {
        val s = ClaimLinkMachine.run(funded + listOf(SpendSeen("c1", false), SpendDropped("c1")))
        assertEquals(ClaimStatus.Funded, s.status)
        assertTrue(s.canReclaim)
        // another txid dropping changes nothing
        val claiming = ClaimLinkMachine.run(funded + SpendSeen("c1", false))
        assertEquals(ClaimStatus.Claiming, ClaimLinkMachine.next(claiming, SpendDropped("x")).status)
    }

    @Test
    fun aDroppedFundingGoesBackToCreated() {
        val s = run(FundingSent("f1"), FundingMined(1000, 5), FundingDropped)
        assertEquals(ClaimStatus.Created, s.status)
        assertEquals(null, s.fundedHeight)
        // a link not yet funded can be cancelled; a funded one cannot (it must be swept)
        assertEquals(ClaimStatus.Cancelled, ClaimLinkMachine.next(s, Cancel).status)
        assertEquals(ClaimStatus.Funded, ClaimLinkMachine.run(funded + Cancel).status)
    }

    @Test
    fun eventsOutOfOrderAreIgnored() {
        assertEquals(ClaimStatus.Created, run(FundingMined(1000, 5)).status)
        assertEquals(ClaimStatus.Created, run(SpendSeen("c1", false)).status)
        assertEquals(ClaimStatus.Funding, run(FundingSent("f1"), FundingMined(1000, 0)).status)
        assertEquals(ClaimStatus.Funding, run(FundingSent("f1"), SpendSeen("c1", false)).status)
    }

    @Test
    fun recipientNeverClaimsTheSameLinkTwice() {
        val link = ClaimLink.create(ClaimNetwork.Testnet, BigDecimal("0.01"), "gift")
        val book = ClaimedLinks()
        assertFalse(book.alreadyClaimed(link))
        assertTrue(book.markClaimed(link))
        val reopened = ClaimLink.parse(link.uri)!!
        assertTrue(book.alreadyClaimed(reopened))
        assertFalse(book.markClaimed(reopened))
        // only the fingerprint is kept, never the key
        val keyText = link.uri.substringAfter("&key=")
        assertTrue(book.fingerprints().none { keyText.contains(it) || it.length > 16 })
    }

    @Test
    fun paymentIndexesAreNeverReused() {
        val book = ClaimIndexBook(listOf(0, 1, 4))
        assertEquals(5, book.take())
        assertEquals(6, book.take())
        assertTrue(book.isUsed(4))
        assertEquals(0, ClaimIndexBook().take())
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6, 7), book.recoveryScan(setOf(1, 4)))
        assertEquals(listOf(0, 1, 2), book.recoveryScan(emptySet()))
    }
}
