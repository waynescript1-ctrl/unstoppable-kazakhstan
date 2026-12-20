package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** docs/CASHIER.md#talking-cashier: an announcement waits until it is said, but not for long. */
class CashierAnnounceQueueTest {
    private fun order(number: Int, code: String) =
        ShopOrder(number, "dukeni-almaty", code, BigDecimal("1500"), BigDecimal("250000"), BigDecimal("0.006"), 0, 900)

    private val a = order(1, "7KQ2M9XD")
    private val b = order(2, "8ABCDEFG")

    private fun waiting(o: ShopOrder) = CashierMatch.state(o, emptyList(), 0)

    private fun paid(o: ShopOrder, mined: Boolean = true) =
        CashierMatch.state(o, listOf(OrderPayment("tx" + o.number, o.shop, o.code, BigDecimal("0.006"), mined, 10)), 100)

    private fun numbers(states: List<OrderState>) = states.map { it.order.number }

    @Test
    fun anOrderPaidWhileNothingCouldSpeakIsKeptUntilSaid() {
        val announcer = CashierAnnouncer()
        val queue = CashierAnnounceQueue()
        announcer.onOrders(listOf(waiting(a)))
        // the order settles while the engine is still starting, or another screen is in front
        queue.add(announcer.onOrders(listOf(paid(a))), NOW)
        // several screen updates later, still waiting to be said, and only once in the list
        assertEquals(listOf(1), numbers(queue.pending(listOf(paid(a)), NOW + 15)))
        queue.add(announcer.onOrders(listOf(paid(a))), NOW + 30)
        assertEquals(listOf(1), numbers(queue.pending(listOf(paid(a)), NOW + 30)))
        // the speaker reports it said: never given again
        queue.spoken(a.code)
        assertTrue(queue.pending(listOf(paid(a)), NOW + 45).isEmpty())
        queue.add(announcer.onOrders(listOf(paid(a))), NOW + 60)
        assertTrue(queue.pending(listOf(paid(a)), NOW + 60).isEmpty())
    }

    @Test
    fun ordersAreSaidInTheOrderTheySettled() {
        val queue = CashierAnnounceQueue()
        queue.add(listOf(paid(b)), NOW)
        queue.add(listOf(paid(a)), NOW + 1)
        assertEquals(listOf(2, 1), numbers(queue.pending(listOf(paid(a), paid(b)), NOW + 2)))
    }

    @Test
    fun anOrderNoLongerSettledIsNotSaid() {
        val queue = CashierAnnounceQueue()
        queue.add(listOf(paid(a), paid(b)), NOW)
        // a's payment was undone before the screen could speak; b left today's list
        assertTrue(queue.pending(listOf(paid(a, mined = false)), NOW + 1).isEmpty())
        // dropped for good: settling again goes through the announcer, which queues it again
        assertTrue(queue.pending(listOf(paid(a), paid(b)), NOW + 2).isEmpty())
    }

    @Test
    fun anAnnouncementNotSaidWithinTwoMinutesIsDropped() {
        val queue = CashierAnnounceQueue()
        queue.add(listOf(paid(a)), NOW)
        assertEquals(listOf(1), numbers(queue.pending(listOf(paid(a)), NOW + CashierAnnounceQueue.MAX_WAIT_SECONDS)))
        // by now the badge has told the cashier; a late voice could be taken for the next customer
        assertTrue(queue.pending(listOf(paid(a)), NOW + CashierAnnounceQueue.MAX_WAIT_SECONDS + 1).isEmpty())
        assertEquals(120L, CashierAnnounceQueue.MAX_WAIT_SECONDS)
    }

    @Test
    fun queuingAnOrderAgainDoesNotRestartItsTwoMinutes() {
        val queue = CashierAnnounceQueue()
        queue.add(listOf(paid(a)), NOW)
        // the screen hands the same order over again later: it still counts from when it settled
        queue.add(listOf(paid(a)), NOW + 100)
        assertTrue(queue.pending(listOf(paid(a)), NOW + CashierAnnounceQueue.MAX_WAIT_SECONDS + 1).isEmpty())
    }

    @Test
    fun aClockSetBackWhileQueuedDropsTheAnnouncement() {
        // its age can no longer be told: better silent than a "payment received" of unknown age
        val queue = CashierAnnounceQueue()
        queue.add(listOf(paid(a)), NOW)
        assertTrue(queue.pending(listOf(paid(a)), NOW - 10).isEmpty())
        assertTrue(queue.pending(listOf(paid(a)), NOW).isEmpty())
    }

    @Test
    fun anOrderFoundPaidTogetherWithOthersWhileQueuedIsNotSaid() {
        // a second listing shows the payment also named another order: the split is now a guess
        val queue = CashierAnnounceQueue()
        queue.add(listOf(paid(a)), NOW)
        val together = CashierMatch.state(a, listOf(OrderPayment("tx1", a.shop, a.code, BigDecimal("0.006"), true, 10, shared = true)), 100)
        assertTrue(together.settled)
        assertTrue(queue.pending(listOf(together), NOW + 1).isEmpty())
    }

    @Test
    fun turningTheVoiceOffForgetsWhatWasQueued() {
        val queue = CashierAnnounceQueue()
        queue.add(listOf(paid(a)), NOW)
        queue.clear()
        assertTrue(queue.pending(listOf(paid(a)), NOW).isEmpty())
    }

    private companion object {
        const val NOW = 1_766_000_000L
    }
}
