package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * The announcer and its queues live only as long as the cashier screen: nothing of them is saved.
 * A restart of the app, or the cashier opened again, starts both afresh. These tests pin what
 * that means: an order announced before is never said twice, an order still waiting to be said
 * when the cashier closed is not said later, and an order still unmined is said once when mined.
 */
class CashierAnnouncerRestartTest {
    private val a = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("1500"), RATE, BigDecimal("0.006"), ISSUED, ISSUED + 900, HEIGHT)
    private val b = ShopOrder(2, SHOP, "8ABCDEFG", BigDecimal("2500"), RATE, BigDecimal("0.01"), ISSUED, ISSUED + 900, HEIGHT)

    private fun state(order: ShopOrder, vararg zec: String, mined: Boolean = true) = CashierMatch.state(
        order,
        zec.mapIndexed { i, z -> OrderPayment("${order.code}$i", SHOP, order.code, BigDecimal(z), mined, if (mined) ISSUED + 30 else 0, if (mined) HEIGHT + 1 else null) },
        ISSUED + 60,
        HEIGHT + 5,
    )

    /** One opening of the cashier screen: a fresh announcer and alerts, as the screen's model creates them. */
    private class Screen {
        val announcer = CashierAnnouncer()
        val alerts = CashierAlerts()

        fun tick(orders: List<OrderState>, now: Long, dataRead: Boolean = true): List<Int> {
            alerts.add(announcer.onOrders(orders, dataRead), now, voiceOn = true, signalOn = true)
            return alerts.toSay(orders, now, voiceOn = true).map { it.order.number }
        }
    }

    @Test
    fun anOrderSaidBeforeARestartIsNotSaidAgainAfterIt() {
        val before = Screen()
        before.tick(listOf(state(a)), 0)
        assertEquals(listOf(1), before.tick(listOf(state(a, "0.006")), 1))
        before.alerts.said(a.code)
        val after = Screen()
        assertTrue(after.tick(listOf(state(a, "0.006")), 100).isEmpty())
        // a second payment after the restart keeps it settled: still nothing
        assertTrue(after.tick(listOf(state(a, "0.006", "0.006")), 101).isEmpty())
        assertTrue(after.alerts.toSignal(listOf(state(a, "0.006", "0.006")), 101, signalOn = true).isEmpty())
    }

    @Test
    fun anOrderStillQueuedWhenTheCashierClosedIsNotSaidAfterItOpensAgain() {
        val before = Screen()
        before.tick(listOf(state(a)), 0)
        // settled, queued, but the screen closed before the engine said it
        assertEquals(listOf(1), before.tick(listOf(state(a, "0.006")), 1))
        val after = Screen()
        assertTrue(after.tick(listOf(state(a, "0.006")), 5).isEmpty())
        assertTrue(after.alerts.toSignal(listOf(state(a, "0.006")), 5, signalOn = true).isEmpty())
    }

    @Test
    fun anOrderUnminedAtTheRestartIsSaidOnceWhenMined() {
        val after = Screen()
        assertTrue(after.tick(listOf(state(a, "0.006", mined = false), state(b, "0.01")), 0).isEmpty())
        assertEquals(listOf(1), after.tick(listOf(state(a, "0.006"), state(b, "0.01")), 15))
        after.alerts.said(a.code)
        assertTrue(after.tick(listOf(state(a, "0.006"), state(b, "0.01")), 30).isEmpty())
        // the next restart: both settled when it opens, neither said
        assertTrue(Screen().tick(listOf(state(a, "0.006"), state(b, "0.01")), 45).isEmpty())
    }

    @Test
    fun ordersThatLookWaitingBeforeTheJournalIsReadAfterARestartAreNotSaid() {
        val after = Screen()
        // the ledger is read, the journal not yet: every order still looks waiting
        assertTrue(after.tick(listOf(state(a), state(b)), 0, dataRead = false).isEmpty())
        assertTrue(after.tick(listOf(state(a, "0.006"), state(b, "0.01")), 1).isEmpty())
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        val RATE = BigDecimal("250000")
    }
}
