package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * The remainder link never asks for more than the order's own remainder: every amount received
 * from one zatoshi to half again the invoice, the half-tenge tolerance one zatoshi either side, an
 * order already expired or paid late, and a transaction that paid the order together with another.
 */
class CashierRemainderEdgeTest {
    private val a = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), RATE, BigDecimal("0.02"), ISSUED, ISSUED + 900, HEIGHT)
    private val b = ShopOrder(2, SHOP, "05VA0QHP", BigDecimal("2500"), RATE, BigDecimal("0.01"), ISSUED, ISSUED + 900, HEIGHT)

    // an odd rate: half a tenge is 0.00000406 ZEC, rounded up
    private val odd = ShopOrder(3, SHOP, "8ABCDEFG", BigDecimal("5000"), BigDecimal("123456.78"), BigDecimal("0.04050000"), ISSUED, ISSUED + 900, HEIGHT)

    private fun pay(order: ShopOrder, id: String, zec: BigDecimal, height: Long? = HEIGHT + 1) =
        OrderPayment(id, SHOP, order.code, zec, height != null, if (height != null) ISSUED + 30 else 0, height)

    private fun state(order: ShopOrder, vararg payments: OrderPayment, tip: Long = HEIGHT + 5) =
        CashierMatch.state(order, payments.toList(), ISSUED + 60, tip)

    /** What every remainder must be: the order's own shortfall, above the tolerance, and exactly what makes it Paid. */
    private fun assertOwnRemainder(order: ShopOrder, received: BigDecimal, shown: OrderState) {
        if (shown.status != OrderStatus.Underpaid) {
            assertNull("$received", CashierRemainder.missing(shown))
            assertNull("$received", CashierRemainder.uri(OURS, shown))
            return
        }
        val missing = requireNotNull(CashierRemainder.missing(shown)) { "no remainder after $received" }
        assertEquals("$received", 0, (order.amountZec - received).compareTo(missing))
        assertTrue("$received", missing > CashierAmount.tolerance(order.rateKztPerZec) && missing <= order.amountZec)
        val link = requireNotNull(CashierRemainder.uri(OURS, shown)) { "no remainder link after $received" }
        assertEquals(CashierLinkCheck.Result.Remainder(order.number), CashierLinkCheck.check(link, OURS, listOf(order), CashierRemainder.of(listOf(shown))))
        val paidUp = state(order, *shown.payments.toTypedArray(), pay(order, "rest", missing, HEIGHT + 2))
        assertEquals("$received", OrderStatus.Paid, paidUp.status)
        assertEquals("$received", 0, order.amountZec.compareTo(paidUp.paid))
    }

    @Test
    fun everyAmountReceivedLeavesExactlyTheOrdersOwnShortfall() {
        listOf(a, odd).forEach { order ->
            (1..3000).forEach { i ->
                // 1 zatoshi up to about one and a half invoices, in steps that hit every last digit
                val received = BigDecimal.valueOf(i * order.amountZec.movePointRight(8).toLong() / 2000 + i % 7, 8)
                assertOwnRemainder(order, received, state(order, pay(order, "a", received)))
            }
        }
    }

    @Test
    fun oneZatoshiEitherSideOfTheToleranceDecidesWhetherThereIsARemainder() {
        listOf(a, odd).forEach { order ->
            val edge = order.amountZec - CashierAmount.tolerance(order.rateKztPerZec)
            val zat = BigDecimal("0.00000001")
            assertNull(CashierRemainder.missing(state(order, pay(order, "a", edge))))
            assertNull(CashierRemainder.missing(state(order, pay(order, "a", edge + zat))))
            val short = state(order, pay(order, "a", edge - zat))
            assertEquals(OrderStatus.Underpaid, short.status)
            assertEquals(0, (CashierAmount.tolerance(order.rateKztPerZec) + zat).compareTo(CashierRemainder.missing(short)))
            assertOwnRemainder(order, edge - zat, short)
        }
        assertEquals(0, BigDecimal("0.00000406").compareTo(CashierAmount.tolerance(odd.rateKztPerZec)))
    }

    @Test
    fun aShortPaymentMinedAfterExpiryStillAsksOnlyTheRestAtTheRateOfIssue() {
        val lateShort = state(a, pay(a, "a", BigDecimal("0.015"), HEIGHT + 20), tip = HEIGHT + 100)
        assertEquals(OrderStatus.Underpaid, lateShort.status)
        assertTrue(lateShort.late)
        assertEquals(0, BigDecimal("0.005").compareTo(CashierRemainder.missing(lateShort)))
        assertEquals(0, BigDecimal("1250").compareTo(CashierRemainder.missingKzt(lateShort)))
        assertOwnRemainder(a, BigDecimal("0.015"), lateShort)
        // two short payments, one unmined: both count, so the link asks less, never more
        val two = state(a, pay(a, "a", BigDecimal("0.01")), pay(a, "b", BigDecimal("0.004"), null), tip = HEIGHT + 100)
        assertEquals(0, BigDecimal("0.006").compareTo(CashierRemainder.missing(two)))
    }

    @Test
    fun aTransactionPayingTwoOrdersLeavesEachOnlyItsOwnRemainder() {
        // 0.005 of the transaction for order 1 (short), 0.015 for order 2 (paid too much)
        val split = listOf(
            MemoJournal.entry("ab", HEIGHT + 1, ISSUED + 30, BigDecimal("0.02"), listOf(a.memo, b.memo), memoValues = listOf(BigDecimal("0.005"), BigDecimal("0.015"))),
        )
        val book = CashierMatch.book(listOf(a, b), split, SHOP, ISSUED + 60, since = ISSUED, tipHeight = HEIGHT + 5)
        val first = book.orders.single { it.order.number == 1 }
        assertEquals(OrderStatus.Overpaid, book.orders.single { it.order.number == 2 }.status)
        // order 2's extra does not shorten order 1's remainder, and order 2 has none
        val remainders = CashierRemainder.of(book.orders)
        assertEquals(setOf(1), remainders.keys)
        assertEquals(0, BigDecimal("0.015").compareTo(remainders.getValue(1)))
        assertOwnRemainder(a, BigDecimal("0.005"), first)
        // the link for order 1's remainder is never taken for order 2
        val link = CashierRemainder.uri(OURS, first)!!
        assertEquals(CashierLinkCheck.Result.Remainder(1), CashierLinkCheck.check(link, OURS, listOf(a, b), CashierRemainder.of(book.orders)))
    }

    @Test
    fun aTransactionPayingTwoOrdersWithoutKnownSharesGivesNoRemainderLink() {
        val unknown = listOf(MemoJournal.entry("ab", HEIGHT + 1, ISSUED + 30, BigDecimal("0.02"), listOf(a.memo, b.memo)))
        val book = CashierMatch.book(listOf(a, b), unknown, SHOP, ISSUED + 60, since = ISSUED, tipHeight = HEIGHT + 5)
        assertTrue(book.orders.all { it.paidTogether })
        assertTrue(CashierRemainder.of(book.orders).isEmpty())
        book.orders.forEach { assertNull(CashierRemainder.uri(OURS, it)) }
        // the same with the first order short: 0.015 is a guess, not a remainder to ask for
        val short = listOf(MemoJournal.entry("cd", HEIGHT + 1, ISSUED + 30, BigDecimal("0.015"), listOf(a.memo, b.memo)))
        val shortBook = CashierMatch.book(listOf(a, b), short, SHOP, ISSUED + 60, since = ISSUED, tipHeight = HEIGHT + 5)
        assertEquals(OrderStatus.Underpaid, shortBook.orders.single { it.order.number == 1 }.status)
        assertTrue(CashierRemainder.of(shortBook.orders).isEmpty())
    }

    private companion object {
        const val OURS = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        val RATE = BigDecimal("250000")
    }
}
