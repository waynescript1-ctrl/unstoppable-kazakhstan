package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CashierAnnouncerTest {
    private fun order(number: Int, code: String) =
        ShopOrder(number, "dukeni-almaty", code, BigDecimal("1500"), BigDecimal("250000"), BigDecimal("0.006"), 0, 900)

    private val a = order(1, "7KQ2M9XD")
    private val b = order(2, "8ABCDEFG")

    private fun waiting(o: ShopOrder, now: Long = 0) = CashierMatch.state(o, emptyList(), now)

    private fun paid(o: ShopOrder, vararg zec: String = arrayOf("0.006"), time: Long = 10, mined: Boolean = true) =
        CashierMatch.state(o, zec.mapIndexed { i, z -> OrderPayment("tx$i", o.shop, o.code, BigDecimal(z), mined, time) }, 100)

    private fun numbers(states: List<OrderState>) = states.map { it.order.number }

    @Test
    fun waitingThenPaidIsAnnouncedOnce() {
        val announcer = CashierAnnouncer()
        assertTrue(announcer.onOrders(listOf(waiting(a))).isEmpty())
        assertEquals(listOf(1), numbers(announcer.onOrders(listOf(paid(a)))))
        // the same state again, the 15-second tick: nothing more
        assertTrue(announcer.onOrders(listOf(paid(a))).isEmpty())
        assertTrue(announcer.onOrders(listOf(paid(a))).isEmpty())
    }

    @Test
    fun anOrderAlreadyPaidWhenTheScreenOpensIsNotAnnounced() {
        val announcer = CashierAnnouncer()
        assertTrue(announcer.onOrders(listOf(paid(a), waiting(b))).isEmpty())
        assertTrue(announcer.onOrders(listOf(paid(a), waiting(b))).isEmpty())
        assertEquals(listOf(2), numbers(announcer.onOrders(listOf(paid(a), paid(b)))))
    }

    @Test
    fun nothingIsWatchedBeforeTheLedgerAndJournalAreRead() {
        val announcer = CashierAnnouncer()
        // the ledger is read but the journal not yet: the paid order shows as waiting
        assertTrue(announcer.onOrders(listOf(waiting(a)), dataRead = false).isEmpty())
        // the journal arrives: the order was paid before the screen opened
        assertTrue(announcer.onOrders(listOf(paid(a)), dataRead = true).isEmpty())
    }

    @Test
    fun aLatePaymentOfAnExpiredOrderIsAnnounced() {
        val announcer = CashierAnnouncer()
        val expired = waiting(a, now = 1000)
        assertEquals(OrderStatus.Expired, expired.status)
        assertTrue(announcer.onOrders(listOf(expired)).isEmpty())
        val late = paid(a, time = 950)
        assertTrue(late.late && late.status == OrderStatus.Paid)
        assertEquals(listOf(1), numbers(announcer.onOrders(listOf(late))))
    }

    @Test
    fun underpaidThenToppedUpToPaidIsAnnounced() {
        val announcer = CashierAnnouncer()
        announcer.onOrders(listOf(waiting(a)))
        assertTrue(announcer.onOrders(listOf(paid(a, "0.003"))).isEmpty())
        assertEquals(listOf(1), numbers(announcer.onOrders(listOf(paid(a, "0.003", "0.003")))))
    }

    @Test
    fun overpaidAndMinedIsAnnouncedAndAPaidOrderThatTurnsOverpaidIsNotAnnouncedAgain() {
        val announcer = CashierAnnouncer()
        announcer.onOrders(listOf(waiting(a), waiting(b)))
        // more than the invoice, mined: the customer paid, so it is said (it used to stay silent)
        assertEquals(listOf(2), numbers(announcer.onOrders(listOf(waiting(a), paid(b, "0.012")))))
        assertEquals(listOf(1), numbers(announcer.onOrders(listOf(paid(a), paid(b, "0.012")))))
        // a second payment makes it Overpaid, then the list is shown again: no second announcement
        announcer.onOrders(listOf(paid(a, "0.006", "0.006")))
        assertTrue(announcer.onOrders(listOf(paid(a))).isEmpty())
    }

    @Test
    fun anOrderPaidTogetherWithOthersIsNeverAnnounced() {
        // which order took the payment depends on the order of the memos: a guess, checked by hand
        val announcer = CashierAnnouncer()
        announcer.onOrders(listOf(waiting(a)))
        val together = CashierMatch.state(a, listOf(OrderPayment("tx", a.shop, a.code, BigDecimal("0.012"), true, 10, shared = true)), 100)
        assertTrue(together.settled)
        assertTrue(announcer.onOrders(listOf(together)).isEmpty())
        assertTrue(announcer.onOrders(listOf(together)).isEmpty())
    }

    @Test
    fun twoOrdersPaidAtOnceAreBothAnnounced() {
        val announcer = CashierAnnouncer()
        announcer.onOrders(listOf(waiting(b), waiting(a)))
        assertEquals(listOf(2, 1), numbers(announcer.onOrders(listOf(paid(b), paid(a)))))
    }

    @Test
    fun anOrderThatLeavesTheListAndComesBackIsNotAnnouncedAgain() {
        val announcer = CashierAnnouncer()
        announcer.onOrders(listOf(waiting(a)))
        assertEquals(listOf(1), numbers(announcer.onOrders(listOf(paid(a)))))
        // midnight: yesterday's settled order leaves today's book, then a reload shows it
        assertTrue(announcer.onOrders(emptyList()).isEmpty())
        assertTrue(announcer.onOrders(listOf(paid(a))).isEmpty())
    }

    @Test
    fun aNewOrderIssuedWhileWatchingIsAnnouncedWhenPaid() {
        val announcer = CashierAnnouncer()
        announcer.onOrders(emptyList())
        announcer.onOrders(listOf(waiting(a)))
        assertEquals(listOf(1), numbers(announcer.onOrders(listOf(paid(a)))))
    }

    @Test
    fun anUnminedPaymentIsAnnouncedOnlyOnceMined() {
        val announcer = CashierAnnouncer()
        announcer.onOrders(listOf(waiting(a)))
        // paid in full, but the transaction is not mined: it may still drop out
        assertTrue(announcer.onOrders(listOf(paid(a, mined = false))).isEmpty())
        assertTrue(announcer.onOrders(listOf(paid(a, mined = false))).isEmpty())
        assertEquals(listOf(1), numbers(announcer.onOrders(listOf(paid(a)))))
        assertTrue(announcer.onOrders(listOf(paid(a))).isEmpty())
    }

    @Test
    fun aPaymentThatDropsOutIsNeverAnnouncedAndTheOrderIsAnnouncedWhenReallyPaid() {
        val announcer = CashierAnnouncer()
        announcer.onOrders(listOf(waiting(a)))
        assertTrue(announcer.onOrders(listOf(paid(a, mined = false))).isEmpty())
        // the unmined transaction expired: the order is waiting again
        assertTrue(announcer.onOrders(listOf(waiting(a))).isEmpty())
        // the customer pays again and it is mined
        assertEquals(listOf(1), numbers(announcer.onOrders(listOf(paid(a)))))
    }

    @Test
    fun anOrderWhoseMinedPaymentIsUndoneIsAnnouncedAgainOnlyOnceMinedAgain() {
        val announcer = CashierAnnouncer()
        announcer.onOrders(listOf(waiting(a)))
        assertEquals(listOf(1), numbers(announcer.onOrders(listOf(paid(a)))))
        // a block was undone: the payment is unmined again, then gone
        assertTrue(announcer.onOrders(listOf(paid(a, mined = false))).isEmpty())
        assertTrue(announcer.onOrders(listOf(waiting(a))).isEmpty())
        assertEquals(listOf(1), numbers(announcer.onOrders(listOf(paid(a)))))
    }

    @Test
    fun anOrderUnminedWhenTheScreenOpensIsAnnouncedWhenMined() {
        val announcer = CashierAnnouncer()
        assertTrue(announcer.onOrders(listOf(paid(a, mined = false))).isEmpty())
        assertEquals(listOf(1), numbers(announcer.onOrders(listOf(paid(a)))))
    }
}
