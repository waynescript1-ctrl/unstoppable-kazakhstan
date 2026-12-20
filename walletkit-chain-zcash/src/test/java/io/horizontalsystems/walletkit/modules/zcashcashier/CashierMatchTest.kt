package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CashierMatchTest {
    private val rate = BigDecimal("250000")
    private val order = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), rate, BigDecimal("0.02"), ISSUED, ISSUED + 900)

    private fun tx(id: String, amount: String, memo: String = order.memo, mined: Long? = 100, time: Long = ISSUED + 30): MemoJournalEntry =
        MemoJournal.entry(id, mined, time, BigDecimal(amount), listOf(memo))

    private fun state(vararg entries: MemoJournalEntry, now: Long = ISSUED + 60) =
        CashierMatch.book(listOf(order), entries.toList(), SHOP, now, since = ISSUED).orders.single()

    @Test
    fun waitingUntilItExpires() {
        assertEquals(OrderStatus.Waiting, state(now = ISSUED + 899).status)
        assertEquals(OrderStatus.Expired, state(now = ISSUED + 900).status)
    }

    @Test
    fun aPaymentAfterExpiryStillPaysButIsLate() {
        val s = state(tx("a", "0.02", time = ISSUED + 1000), now = ISSUED + 2000)
        assertEquals(OrderStatus.Paid, s.status)
        assertTrue(s.late)
    }

    @Test
    fun anUnminedPaymentCarriesNoTimeSoTwoReadingsGiveTheSameBook() {
        // the wallet dates an unmined transaction with the phone's clock at each reading
        val first = CashierMatch.book(listOf(order), listOf(tx("a", "0.02", mined = null, time = ISSUED + 30), tx("b", "0.5", memo = "hi", mined = null, time = ISSUED + 30)), SHOP, ISSUED + 60, ISSUED)
        val later = CashierMatch.book(listOf(order), listOf(tx("a", "0.02", mined = null, time = ISSUED + 86_400), tx("b", "0.5", memo = "hi", mined = null, time = ISSUED + 86_400)), SHOP, ISSUED + 60, ISSUED)
        assertEquals(first, later)
        assertEquals(0L, first.orders.single().payments.single().timestamp)
        // the Z-report row of an unmined payment without an order has no time rather than a moving one
        assertEquals("", CashierZReport.unmatchedRecord(first.unmatched.single())[4])
    }

    @Test
    fun anUnminedPaymentIsPaidButNotConfirmed() {
        val s = state(tx("a", "0.02", mined = null))
        assertEquals(OrderStatus.Paid, s.status)
        assertFalse(s.confirmed)
        assertTrue(state(tx("a", "0.02")).confirmed)
    }

    @Test
    fun paidTwiceIsOverpaidAndFlagged() {
        val s = state(tx("a", "0.02"), tx("b", "0.02"))
        assertEquals(OrderStatus.Overpaid, s.status)
        assertTrue(s.paidTwice)
        assertEquals(0, BigDecimal("0.04").compareTo(s.paid))
        assertEquals(0, BigDecimal("10000").compareTo(s.paidKzt))
    }

    @Test
    fun aDuplicateListingIsNotPaidTwice() {
        val s = state(tx("a", "0.02"), tx("a", "0.02"))
        assertEquals(OrderStatus.Paid, s.status)
        assertFalse(s.paidTwice)
    }

    @Test
    fun underpaidShowsWhatIsMissing() {
        val s = state(tx("a", "0.015"))
        assertEquals(OrderStatus.Underpaid, s.status)
        assertEquals(0, BigDecimal("0.005").compareTo(s.difference))
        assertEquals(0, BigDecimal("3750").compareTo(s.paidKzt))
    }

    @Test
    fun theRateOfIssueDecidesNotTheRateOfToday() {
        // the order was issued at 250 000 tenge for 1 ZEC; 0.02 ZEC pays it whatever the rate is later
        val s = state(tx("a", "0.02"), now = ISSUED + 86_400)
        assertEquals(OrderStatus.Paid, s.status)
        assertEquals(0, BigDecimal("5000").compareTo(s.paidKzt))
    }

    @Test
    fun aPaymentNamingTheCodeInAnotherCaseOrWithTheCheckSymbolPays() {
        assertEquals(OrderStatus.Paid, state(tx("a", "0.02", memo = "aq1|DUKENI-ALMATY|7kq2-m9xd-f|")).status)
    }

    @Test
    fun anOrderOfARenamedShopIsPaidUnderItsOwnName() {
        val book = CashierMatch.book(listOf(order), listOf(tx("a", "0.02")), "new-name", ISSUED + 60, ISSUED)
        assertEquals(OrderStatus.Paid, book.orders.single().status)
        assertTrue(book.unmatched.isEmpty())
    }

    @Test
    fun aCodeOfThisWalletUnderAnotherShopIsTheWrongShop() {
        val book = CashierMatch.book(listOf(order), listOf(tx("a", "0.02", memo = "AQ1|other|7KQ2M9XD|")), SHOP, ISSUED + 60, ISSUED)
        assertEquals(OrderStatus.Waiting, book.orders.single().status)
        assertEquals(UnmatchedReason.WrongShop, book.unmatched.single().reason)
    }

    @Test
    fun unmatchedPaymentsBeforeTheDayAreLeftOutUnlessUnmined() {
        val old = tx("old", "1", memo = "hello", time = ISSUED - 10)
        val pending = tx("pending", "1", memo = "hello", mined = null, time = 0)
        val book = CashierMatch.book(emptyList(), listOf(old, pending), SHOP, ISSUED + 60, ISSUED)
        assertEquals(listOf("pending"), book.unmatched.map { it.txId })
    }

    @Test
    fun withUnknownOutputValuesTheFirstOrderTakesTheWholeAmount() {
        val second = order.copy(number = 2, code = "05VA0QHP", amountKzt = BigDecimal("2500"), amountZec = BigDecimal("0.01"))
        val entry = MemoJournal.entry("a", 100, ISSUED, BigDecimal("0.03"), listOf(order.memo, second.memo))
        val payments = CashierMatch.payments(listOf(entry))
        assertEquals(listOf("0.03", "0"), payments.map { it.amount.stripTrailingZeros().toPlainString() })
    }

    @Test
    fun aPaymentForTwoOrdersWithUnknownOutputsIsFlaggedAndNeverShowsTheSecondAsUnderpaid() {
        val second = order.copy(number = 2, code = "05VA0QHP", amountKzt = BigDecimal("2500"), amountZec = BigDecimal("0.01"))
        val entry = MemoJournal.entry("a", 100, ISSUED, BigDecimal("0.03"), listOf(order.memo, second.memo))
        val book = CashierMatch.book(listOf(order, second), listOf(entry), SHOP, ISSUED + 60, ISSUED)
        val first = book.orders.first { it.order.number == 1 }
        val other = book.orders.first { it.order.number == 2 }
        assertEquals(OrderStatus.Overpaid, first.status)
        assertTrue(first.paidTogether)
        // not "Underpaid, 0 received": it waits, flagged, for the cashier to check
        assertEquals(OrderStatus.Waiting, other.status)
        assertTrue(other.paidTogether)
        assertEquals(0, BigDecimal.ZERO.compareTo(other.paid))
    }

    @Test
    fun aPaymentForTwoOrdersWithKnownOutputsIsSplitAndNotFlagged() {
        val second = order.copy(number = 2, code = "05VA0QHP", amountKzt = BigDecimal("2500"), amountZec = BigDecimal("0.01"))
        val entry = MemoJournal.entry("a", 100, ISSUED, BigDecimal("0.03"), listOf(order.memo, second.memo), memoValues = listOf(BigDecimal("0.02"), BigDecimal("0.01")))
        val book = CashierMatch.book(listOf(order, second), listOf(entry), SHOP, ISSUED + 60, ISSUED)
        assertTrue(book.orders.all { it.status == OrderStatus.Paid && !it.paidTogether })
    }

    @Test
    fun aPaymentForTwoOrdersWithOneOutputValueUnknownIsNotSplitAndIsFlagged() {
        // only some values known: splitting by them would guess the rest, so the first takes it all
        val second = order.copy(number = 2, code = "05VA0QHP", amountKzt = BigDecimal("2500"), amountZec = BigDecimal("0.01"))
        val entry = MemoJournal.entry("a", 100, ISSUED, BigDecimal("0.03"), listOf(order.memo, second.memo), memoValues = listOf(BigDecimal("0.02"), null))
        val book = CashierMatch.book(listOf(order, second), listOf(entry), SHOP, ISSUED + 60, ISSUED)
        assertTrue(book.orders.all { it.paidTogether })
        assertEquals(0, BigDecimal("0.03").compareTo(book.orders.single { it.order.number == 1 }.paid))
    }

    @Test
    fun ordersComeNewestFirst() {
        val orders = (1..3).map { order.copy(number = it, code = "7KQ2M9X$it") }
        assertEquals(listOf(3, 2, 1), CashierMatch.book(orders, emptyList(), SHOP, ISSUED, ISSUED).orders.map { it.order.number })
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
    }
}
