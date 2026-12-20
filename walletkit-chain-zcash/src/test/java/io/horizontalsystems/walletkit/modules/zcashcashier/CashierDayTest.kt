package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

/** The cashier's day around local midnight: an order issued before it and paid after it. */
class CashierDayTest {
    private val almaty = ZoneId.of("Asia/Almaty")
    private val midnight = CashierDay.start(LocalDate.of(2025, 12, 19), almaty)
    private val rate = BigDecimal("250000")

    private fun order(number: Int, code: String, issuedAt: Long) =
        ShopOrder(number, SHOP, code, BigDecimal("5000"), rate, BigDecimal("0.02"), issuedAt, issuedAt + CashierLedger.TTL_SECONDS)

    private fun paying(order: ShopOrder, txId: String, at: Long, mined: Long? = 100) =
        MemoJournal.entry(txId, mined, at, BigDecimal("0.02"), listOf(order.memo))

    @Test
    fun anOrderIssuedBeforeMidnightAndPaidAfterItIsPaidOnTheNewDay() {
        val order = order(1, "7KQ2M9XD", midnight - 5 * 60)
        val ledger = CashierLedger(SHOP, 2, listOf(order))

        val book = CashierDay.book(ledger, listOf(paying(order, "tx1", midnight + 2 * 60)), midnight + 5 * 60, almaty)

        assertEquals(listOf(1), book.orders.map { it.order.number })
        assertEquals(OrderStatus.Paid, book.orders.single().status)
        // the payment names an order of this wallet: it is no "unknown order"
        assertEquals(emptyList<UnmatchedPayment>(), book.unmatched)
    }

    @Test
    fun anInvoiceStillOpenAtMidnightStaysOnScreen() {
        val order = order(1, "7KQ2M9XD", midnight - 2 * 60)
        val ledger = CashierLedger(SHOP, 2, listOf(order))

        val book = CashierDay.book(ledger, emptyList(), midnight + 60, almaty)

        assertEquals(OrderStatus.Waiting, book.orders.single().status)
    }

    @Test
    fun anUnpaidInvoiceThatRanOutExactlyAtMidnightStaysOnTheOldDay() {
        // its 15 minutes end at 00:00: nothing of it is open on the new day
        val closed = order(1, "7KQ2M9XD", midnight - CashierLedger.TTL_SECONDS)
        val open = order(2, "05VA0QHP", midnight - CashierLedger.TTL_SECONDS + 1)
        val book = CashierDay.book(CashierLedger(SHOP, 3, listOf(closed, open)), emptyList(), midnight + 60, almaty)
        assertEquals(listOf(2), book.orders.map { it.order.number })
    }

    @Test
    fun onADaylightSavingDayTheBookSpansTheDaysRealLength() {
        // a phone set to a zone that moves its clocks: 23 hours in spring, 25 in autumn
        val berlin = ZoneId.of("Europe/Berlin")
        val spring = CashierDay.start(LocalDate.of(2026, 3, 29), berlin)
        val autumn = CashierDay.start(LocalDate.of(2026, 10, 25), berlin)
        assertEquals(23 * 3600L, CashierDay.book(CashierLedger(SHOP), emptyList(), spring + 60, berlin).day!!.let { it.last + 1 - it.first })
        assertEquals(25 * 3600L, CashierDay.book(CashierLedger(SHOP), emptyList(), autumn + 60, berlin).day!!.let { it.last + 1 - it.first })
    }

    @Test
    fun aLatePaymentForYesterdaysExpiredOrderIsMatchedAndMarkedLate() {
        val order = order(1, "7KQ2M9XD", midnight - 60 * 60)
        val ledger = CashierLedger(SHOP, 2, listOf(order))

        val book = CashierDay.book(ledger, listOf(paying(order, "tx1", midnight + 10 * 60)), midnight + 20 * 60, almaty)

        val state = book.orders.single()
        assertEquals(OrderStatus.Paid, state.status)
        assertTrue(state.late)
        assertEquals(emptyList<UnmatchedPayment>(), book.unmatched)
    }

    @Test
    fun anUnminedPaymentForAnOlderOrderIsMatched() {
        val order = order(1, "7KQ2M9XD", midnight - 3 * 24 * 60 * 60)
        val ledger = CashierLedger(SHOP, 2, listOf(order))

        val book = CashierDay.book(ledger, listOf(paying(order, "tx1", midnight + 60, mined = null)), midnight + 120, almaty)

        assertEquals(OrderStatus.Paid, book.orders.single().status)
        assertEquals(emptyList<UnmatchedPayment>(), book.unmatched)
    }

    @Test
    fun yesterdaysSettledOrdersStayInYesterdaysBook() {
        val paidYesterday = order(1, "7KQ2M9XD", midnight - 10 * 60)
        val unpaidYesterday = order(2, "05VA0QHP", midnight - 60 * 60)
        val today = order(3, "N287TZHA", midnight + 60)
        val ledger = CashierLedger(SHOP, 4, listOf(paidYesterday, unpaidYesterday, today))
        val entries = listOf(paying(paidYesterday, "tx1", midnight - 8 * 60))

        val book = CashierDay.book(ledger, entries, midnight + 30 * 60, almaty)

        // paid yesterday, though its invoice ran past midnight; expired before midnight unpaid
        assertEquals(listOf(3), book.orders.map { it.order.number })
        assertEquals(emptyList<UnmatchedPayment>(), book.unmatched)
    }

    @Test
    fun aPaymentWithThisShopAndACodeNoOrderHasIsStillUnknown() {
        val order = order(1, "7KQ2M9XD", midnight + 60)
        val stranger = order(9, "05VA0QHP", midnight + 60)
        val ledger = CashierLedger(SHOP, 2, listOf(order))

        val book = CashierDay.book(ledger, listOf(paying(stranger, "tx9", midnight + 120)), midnight + 180, almaty)

        assertEquals(listOf(UnmatchedReason.UnknownOrder), book.unmatched.map { it.reason })
    }

    @Test
    fun withNoShopSetAFundDonationIsNotCalledAnotherShops() {
        val donation = MemoJournal.entry("tx1", 100, midnight + 60, BigDecimal("0.1"), listOf("AQ1|baspana-almaty|7KQ2M9XD|for the shelter"))
        val plain = MemoJournal.entry("tx2", 100, midnight + 60, BigDecimal("0.1"), listOf("thanks"))

        val book = CashierDay.book(CashierLedger(), listOf(donation, plain), midnight + 120, almaty)

        assertEquals(
            mapOf("tx1" to UnmatchedReason.ShopNotSet, "tx2" to UnmatchedReason.NoOrderMemo),
            book.unmatched.associate { it.txId to it.reason },
        )
        assertEquals("shop_not_set", CashierZReport.unmatchedRecord(book.unmatched.first { it.txId == "tx1" })[5])
    }

    @Test
    fun onceTheShopIsSetAnotherSlugIsAnotherShop() {
        val donation = MemoJournal.entry("tx1", 100, midnight + 60, BigDecimal("0.1"), listOf("AQ1|baspana-almaty|7KQ2M9XD|"))

        val book = CashierDay.book(CashierLedger(SHOP), listOf(donation), midnight + 120, almaty)

        assertEquals(listOf(UnmatchedReason.WrongShop), book.unmatched.map { it.reason })
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
    }
}
