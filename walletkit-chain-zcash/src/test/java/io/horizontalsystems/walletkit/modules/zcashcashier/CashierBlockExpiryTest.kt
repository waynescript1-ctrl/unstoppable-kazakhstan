package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

/**
 * docs/CASHIER.md#amounts-and-the-rate: an invoice expires by block height, 12 blocks after the
 * tip known at issue, not by the phone's clock. Moving the clock forward or back changes nothing.
 */
class CashierBlockExpiryTest {
    private val rate = BigDecimal("250000")
    private val order = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), rate, BigDecimal("0.02"), ISSUED, ISSUED + 900, HEIGHT)
    private val expiry = HEIGHT + CashierLedger.EXPIRY_BLOCKS

    private fun tx(id: String, mined: Long?, time: Long = ISSUED + 30): MemoJournalEntry =
        MemoJournal.entry(id, mined, time, BigDecimal("0.02"), listOf(order.memo))

    private fun state(vararg entries: MemoJournalEntry, now: Long = ISSUED + 60, tip: Long?) =
        CashierMatch.book(listOf(order), entries.toList(), SHOP, now, since = ISSUED, tipHeight = tip).orders.single()

    @Test
    fun waitingUntilTheTipReachesTheExpiryHeight() {
        assertEquals(OrderStatus.Waiting, state(tip = HEIGHT).status)
        assertEquals(OrderStatus.Waiting, state(tip = expiry - 1).status)
        assertEquals(OrderStatus.Expired, state(tip = expiry).status)
    }

    @Test
    fun movingThePhoneClockForwardDoesNotExpireAnOrder() {
        listOf(ISSUED + 900, ISSUED + 86_400, ISSUED + 10 * 365 * 86_400L).forEach { now ->
            assertEquals(OrderStatus.Waiting, state(now = now, tip = HEIGHT + 3).status)
        }
    }

    @Test
    fun movingThePhoneClockBackDoesNotReviveAnExpiredOrder() {
        listOf(ISSUED, ISSUED - 86_400, 0L).forEach { now ->
            assertEquals(OrderStatus.Expired, state(now = now, tip = expiry + 1).status)
        }
    }

    @Test
    fun aPaymentMinedAfterTheExpiryHeightStillPaysButIsLateWhateverItsTimestamp() {
        // the block's time says "in time"; its height says late
        val s = state(tx("a", mined = expiry + 1, time = ISSUED + 10), now = ISSUED + 20, tip = expiry + 1)
        assertEquals(OrderStatus.Paid, s.status)
        assertTrue(s.settled)
        assertTrue(s.late)
    }

    @Test
    fun aPaymentMinedInTimeIsNotLateWhateverItsTimestamp() {
        val s = state(tx("a", mined = expiry, time = ISSUED + 10 * 86_400), now = ISSUED + 20 * 86_400, tip = expiry + 50)
        assertEquals(OrderStatus.Paid, s.status)
        assertFalse(s.late)
    }

    @Test
    fun anUnminedPaymentIsLateOnlyOnceTheTipReachedTheExpiryHeight() {
        assertFalse(state(tx("a", mined = null), tip = expiry - 1).late)
        assertTrue(state(tx("a", mined = null), tip = expiry).late)
        // its time cannot make it late or in time
        assertFalse(state(tx("a", mined = null, time = ISSUED + 86_400), now = ISSUED + 86_400, tip = expiry - 1).late)
    }

    @Test
    fun whileTheTipIsUnknownTheClockDecidesExpiry() {
        // after a restart offline the height is not known yet: an hours-old order is not Waiting
        assertEquals(OrderStatus.Waiting, state(now = ISSUED + 60, tip = null).status)
        assertEquals(OrderStatus.Waiting, state(now = ISSUED + 899, tip = null).status)
        assertEquals(OrderStatus.Expired, state(now = ISSUED + 900, tip = null).status)
        assertEquals(OrderStatus.Expired, state(now = ISSUED + 86_400, tip = null).status)
        // once the height arrives, blocks decide again
        assertEquals(OrderStatus.Waiting, state(now = ISSUED + 86_400, tip = HEIGHT + 3).status)
        // a payment is never judged late without the tip
        assertFalse(state(tx("a", mined = null), now = ISSUED + 86_400, tip = null).late)
    }

    @Test
    fun anOrderSavedBeforeHeightsWereKeptStillFollowsItsClockTime() {
        val old = order.copy(issuedHeight = null)
        assertEquals(OrderStatus.Waiting, CashierMatch.state(old, emptyList(), ISSUED + 899, tipHeight = HEIGHT + 100).status)
        assertEquals(OrderStatus.Expired, CashierMatch.state(old, emptyList(), ISSUED + 900, tipHeight = HEIGHT).status)
    }

    @Test
    fun theDayKeepsAnOrderStillOpenByBlocksWhateverTheClockSays() {
        val almaty = ZoneId.of("Asia/Almaty")
        val midnight = CashierDay.start(LocalDate.of(2025, 12, 19), almaty)
        // issued 20 minutes before midnight: by the clock it closed before the day began
        val late = order.copy(issuedAt = midnight - 20 * 60, expiresAt = midnight - 5 * 60)
        val ledger = CashierLedger(SHOP, 2, listOf(late))

        val open = CashierDay.book(ledger, emptyList(), midnight + 60, almaty, tipHeight = expiry - 1)
        assertEquals(OrderStatus.Waiting, open.orders.single().status)
        assertTrue(CashierDay.book(ledger, emptyList(), midnight + 60, almaty, tipHeight = expiry).orders.isEmpty())
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
    }
}
