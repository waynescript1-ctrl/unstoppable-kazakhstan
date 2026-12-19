package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneOffset

/**
 * What follows an order's settlement (the voice, the amount to give back, the shift
 * reconciliation) at its edges: a block undone under a paid order that meanwhile got a second
 * payment, one transaction paying two orders of which only one is paid, and the half-tenge
 * tolerance one zatoshi either side on the overpaid side.
 */
class CashierSettlementEdgeTest {
    private val a = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), RATE, BigDecimal("0.02"), ISSUED, ISSUED + 900, HEIGHT)
    private val b = ShopOrder(2, SHOP, "05VA0QHP", BigDecimal("2500"), RATE, BigDecimal("0.01"), ISSUED, ISSUED + 900, HEIGHT)

    private fun state(vararg zec: String, mined: Boolean = true) = CashierMatch.state(
        a,
        zec.mapIndexed { i, z -> OrderPayment("tx$i", SHOP, a.code, BigDecimal(z), mined, ISSUED + 30, if (mined) HEIGHT + 1 else null) },
        ISSUED + 60,
        HEIGHT + 5,
    )

    @Test
    fun aPaidOrderWhosePaymentIsUndoneWhileASecondArrivesIsAnnouncedAgainOnceMined() {
        val announcer = CashierAnnouncer()
        announcer.onOrders(listOf(CashierMatch.state(a, emptyList(), ISSUED + 60, HEIGHT + 5)))
        assertEquals(listOf(1), announcer.onOrders(listOf(state("0.02"))).map { it.order.number })
        // a block was undone: the payment is unmined again, and a second one came, unmined too
        val undone = state("0.02", "0.02", mined = false)
        assertEquals(OrderStatus.Overpaid, undone.status)
        assertTrue(announcer.onOrders(listOf(undone)).isEmpty())
        // what was said was no longer true; once mined again it is said again
        assertEquals(listOf(1), announcer.onOrders(listOf(state("0.02", "0.02"))).map { it.order.number })
    }

    @Test
    fun theReconciliationCountsOnlyThePaidOrdersShareOfATransactionPayingTwoOrders() {
        // one transaction: 0.02 for order 1 (paid), 0.005 for order 2 (still short)
        val entries = listOf(
            MemoJournal.entry("ab", HEIGHT + 1, ISSUED + 30, BigDecimal("0.025"), listOf(a.memo, b.memo), memoValues = listOf(BigDecimal("0.02"), BigDecimal("0.005"))),
        )
        val book = CashierMatch.book(listOf(a, b), entries, SHOP, ISSUED + 60, since = ISSUED, tipHeight = HEIGHT + 5)
        assertEquals(OrderStatus.Underpaid, book.orders.single { it.order.number == 2 }.status)
        val day = Instant.ofEpochSecond(ISSUED).atZone(ZoneOffset.UTC).toLocalDate()
        val result = CashierReconcile.of(book, entries, day, ZoneOffset.UTC)
        assertEquals(1, result.orders)
        assertEquals(0, BigDecimal("0.02").compareTo(result.ordersZec))
        assertEquals(0, result.other)
    }

    @Test
    fun overpaidByTheToleranceIsPaidAndOneZatoshiMoreIsOverpaidWithThatExtra() {
        val tolerance = CashierAmount.tolerance(RATE)
        assertEquals(0, BigDecimal("0.000002").compareTo(tolerance))
        val edge = state("0.020002")
        assertEquals(OrderStatus.Paid, edge.status)
        assertNull(CashierRefund.extra(edge))
        val over = state("0.02000201")
        assertEquals(OrderStatus.Overpaid, over.status)
        assertEquals(0, BigDecimal("0.00000201").compareTo(CashierRefund.extra(over)))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        val RATE = BigDecimal("250000")
    }
}
