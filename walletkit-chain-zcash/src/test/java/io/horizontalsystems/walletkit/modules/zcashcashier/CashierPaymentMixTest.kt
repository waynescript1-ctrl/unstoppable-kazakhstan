package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

/** The day's paid orders by how they were paid: one payment, in parts, or together with another order. */
class CashierPaymentMixTest {
    private fun order(number: Int, code: String) =
        ShopOrder(number, SHOP, code, BigDecimal("5000"), RATE, BigDecimal("0.02"), ISSUED, ISSUED + 900, HEIGHT)

    private val a = order(1, "7KQ2M9XD")
    private val b = order(2, "05VA0QHP")
    private val c = order(3, "8ABCDEFG")
    private val d = order(4, "9ABCDEFG")

    private fun pay(order: ShopOrder, id: String, zec: String, mined: Boolean = true, shared: Boolean = false) =
        OrderPayment(id, SHOP, order.code, BigDecimal(zec), mined, if (mined) ISSUED + 30 else 0, if (mined) HEIGHT + 1 else null, shared)

    private fun state(order: ShopOrder, vararg payments: OrderPayment) = CashierMatch.state(order, payments.toList(), ISSUED + 60, HEIGHT + 5)

    @Test
    fun eachPaidOrderIsCountedOnceByHowItWasPaid() {
        val orders = listOf(
            state(a, pay(a, "a1", "0.02")),
            state(b, pay(b, "b1", "0.015"), pay(b, "b2", "0.005")),
            state(c, pay(c, "c1", "0.02"), pay(c, "c2", "0.02")),
            state(d, pay(d, "d1", "0.03", shared = true)),
        )
        assertEquals(CashierPaymentMix(onePayment = 1, inParts = 2, together = 1), CashierPaymentMix.of(orders))
    }

    @Test
    fun onlyPaidOrdersCountAndTheyAddUpToTheSummarysPaidOrders() {
        val orders = listOf(
            state(a),
            state(b, pay(b, "b1", "0.01")),
            state(c, pay(c, "c1", "0.02", mined = false)),
            state(d, pay(d, "d1", "0.02")),
        )
        val mix = CashierPaymentMix.of(orders)
        assertEquals(CashierPaymentMix(onePayment = 1), mix)
        val summary = CashierZReport.summary(CashierBook(orders, emptyList()))
        assertEquals(summary.paidOrders, mix.total)
        assertEquals(mix, summary.mix)
    }

    @Test
    fun anExtraNoteNotMinedYetDoesNotMakeAnOrderPaidInParts() {
        val orders = listOf(state(a, pay(a, "a1", "0.02"), pay(a, "a2", "0.00001", mined = false)))
        assertEquals(CashierPaymentMix(onePayment = 1), CashierPaymentMix.of(orders))
        // once mined it is a second payment of its own
        val mined = listOf(state(a, pay(a, "a1", "0.02"), pay(a, "a2", "0.00001")))
        assertEquals(CashierPaymentMix(inParts = 1), CashierPaymentMix.of(mined))
    }

    @Test
    fun twoOutputsOfOneTransactionToTheSameOrderAreOnePayment() {
        // a wallet that splits the amount into two notes still paid with one transaction
        val orders = listOf(state(a, pay(a, "a1", "0.01"), pay(a, "a1", "0.01")))
        assertEquals(CashierPaymentMix(onePayment = 1), CashierPaymentMix.of(orders))
    }

    @Test
    fun anOrderPaidTogetherButShortIsNotCountedAsTogether() {
        // only paid orders are counted: a short share of a shared payment leaves it out of all three
        val orders = listOf(state(d, pay(d, "d1", "0.01", shared = true)))
        assertEquals(OrderStatus.Underpaid, orders.single().status)
        assertEquals(CashierPaymentMix(), CashierPaymentMix.of(orders))
    }

    @Test
    fun oneTransactionPayingTwoOrdersWithKnownSharesIsOnePaymentForEach() {
        val entries = listOf(
            MemoJournal.entry("ab", HEIGHT + 1, ISSUED + 30, BigDecimal("0.04"), listOf(a.memo, b.memo), memoValues = listOf(BigDecimal("0.02"), BigDecimal("0.02"))),
        )
        val book = CashierMatch.book(listOf(a, b), entries, SHOP, ISSUED + 60, since = ISSUED, tipHeight = HEIGHT + 5)
        assertEquals(CashierPaymentMix(onePayment = 2), CashierPaymentMix.of(book.orders))
        // without the shares, the order that took it all is paid together; the other is not paid
        val unknown = listOf(MemoJournal.entry("cd", HEIGHT + 1, ISSUED + 30, BigDecimal("0.04"), listOf(a.memo, b.memo)))
        val guessed = CashierMatch.book(listOf(a, b), unknown, SHOP, ISSUED + 60, since = ISSUED, tipHeight = HEIGHT + 5)
        assertEquals(CashierPaymentMix(together = 1), CashierPaymentMix.of(guessed.orders))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        val RATE = BigDecimal("250000")
    }
}
