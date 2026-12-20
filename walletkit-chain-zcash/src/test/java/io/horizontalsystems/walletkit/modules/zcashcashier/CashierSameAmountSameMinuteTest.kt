package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId

/**
 * Two orders of the same amount issued in the same minute, two customers at two tills or one
 * after the other: each payment goes to the order its memo names, in whatever order they arrive,
 * and a payment without an order memo, though it is exactly the amount of both, is guessed onto
 * neither. It is listed as money without an order for the cashier to sort out.
 */
class CashierSameAmountSameMinuteTest {
    private val rate = BigDecimal("250000")
    private val withFirst = CashierLedger(shop = SHOP).issue(BigDecimal("5000"), rate, "7KQ2M9XD", ISSUED, HEIGHT)!!
    private val withSecond = withFirst.first.issue(BigDecimal("5000"), rate, "05VA0QHP", ISSUED + 20, HEIGHT)!!
    private val ledger = withSecond.first
    private val first = withFirst.second
    private val second = withSecond.second

    private fun pay(txId: String, memo: String?, at: Long) =
        MemoJournal.entry(txId, HEIGHT + 1, at, BigDecimal("0.02"), listOfNotNull(memo))

    private fun bookOf(vararg entries: MemoJournalEntry) =
        CashierDay.book(ledger, entries.toList(), ISSUED + 120, ALMATY, HEIGHT + 2)

    private fun CashierBook.of(order: ShopOrder) = orders.single { it.order.code == order.code }

    @Test
    fun theTwoOrdersAreDistinctThoughTheirAmountsAndMinuteAreTheSame() {
        assertEquals(0, first.amountZec.compareTo(second.amountZec))
        assertEquals(listOf(1, 2), listOf(first.number, second.number))
        assertNotEquals(first.code, second.code)
        assertNotEquals(first.memo, second.memo)
    }

    @Test
    fun eachPaymentGoesToTheOrderItsMemoNamesInEitherOrderOfArrival() {
        // the second customer pays first
        val early = bookOf(pay("p2", second.memo, ISSUED + 40))
        assertEquals(OrderStatus.Waiting, early.of(first).status)
        assertEquals(OrderStatus.Paid, early.of(second).status)

        val both = bookOf(pay("p2", second.memo, ISSUED + 40), pay("p1", first.memo, ISSUED + 50))
        assertEquals(OrderStatus.Paid, both.of(first).status)
        assertEquals(OrderStatus.Paid, both.of(second).status)
        assertEquals(listOf("p1"), both.of(first).payments.map { it.txId })
        assertEquals(listOf("p2"), both.of(second).payments.map { it.txId })
        assertEquals(emptyList<UnmatchedPayment>(), both.unmatched)
    }

    @Test
    fun aPaymentWithoutAnOrderMemoIsGuessedOntoNeither() {
        for (memo in listOf(null, "thanks", "#1 5000 KZT")) {
            val book = bookOf(pay("x", memo, ISSUED + 40))
            assertEquals("$memo", OrderStatus.Waiting, book.of(first).status)
            assertEquals("$memo", OrderStatus.Waiting, book.of(second).status)
            val listed = book.unmatched.single()
            assertEquals("$memo", UnmatchedReason.NoOrderMemo, listed.reason)
            assertEquals("$memo", 0, BigDecimal("0.02").compareTo(listed.amount))
        }
        // next to a paid order, it still does not pay the other one
        val book = bookOf(pay("p1", first.memo, ISSUED + 40), pay("x", null, ISSUED + 45))
        assertEquals(OrderStatus.Paid, book.of(first).status)
        assertEquals(OrderStatus.Waiting, book.of(second).status)
        assertEquals(listOf("x"), book.unmatched.map { it.txId })
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
    }
}
