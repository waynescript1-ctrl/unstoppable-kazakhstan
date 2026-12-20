package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

/**
 * docs/CASHIER.md#shift-reconciliation: the day's paid orders against the day's incoming
 * payments the viewing key sees. Counts and amounts only: no address, memo or txid.
 */
class CashierReconcileTest {
    private val rate = BigDecimal("250000")
    private val first = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), rate, BigDecimal("0.02"), ISSUED, ISSUED + 900)
    private val second = ShopOrder(2, SHOP, "05VA0QHP", BigDecimal("2500"), rate, BigDecimal("0.01"), ISSUED + 10, ISSUED + 910)
    private val ledger = CashierLedger(SHOP, 3, listOf(first, second))

    private fun paidBy(txId: String, order: ShopOrder, amount: String, height: Long = 100, time: Long = ISSUED + 30) =
        MemoJournal.entry(txId, height, time, BigDecimal(amount), listOf(order.memo))

    private fun note(txId: String, amount: String, height: Long? = 100, time: Long = ISSUED + 40) =
        MemoJournal.entry(txId, height, if (height == null) 0 else time, BigDecimal(amount), listOf("thanks"))

    private fun reconcile(entries: List<MemoJournalEntry>): CashierReconciliation =
        CashierReconcile.of(CashierDay.book(ledger, entries, ISSUED + 600, ALMATY), entries, DAY, ALMATY)

    @Test
    fun everyPaymentOfTheDayIsAPaidOrder() {
        val result = reconcile(listOf(paidBy("tx1", first, "0.02"), paidBy("tx2", second, "0.01")))
        assertEquals(CashierReconciliation(orders = 2, ordersZec = BigDecimal("0.03"), other = 0, otherZec = BigDecimal.ZERO, missing = 0), result)
    }

    @Test
    fun aPaymentWithoutAnOrderIsCountedApartByItsAmount() {
        val result = reconcile(listOf(paidBy("tx1", first, "0.02"), note("gift", "0.5")))
        assertEquals(1, result.orders)
        assertEquals(0, result.ordersZec.compareTo(BigDecimal("0.02")))
        assertEquals(1, result.other)
        assertEquals(0, result.otherZec.compareTo(BigDecimal("0.5")))
        assertEquals(0, result.missing)
    }

    @Test
    fun aMinedPaymentWithoutBlockTimeCountsAsInTheDaysTotals() {
        val entries = listOf(paidBy("tx1", first, "0.02", time = 0))
        val book = CashierDay.book(ledger, entries, ISSUED + 600, ALMATY)
        val result = CashierReconcile.of(book, entries, DAY, ALMATY)
        assertEquals(0, CashierZReport.summary(book).paidZec.compareTo(BigDecimal("0.02")))
        assertEquals(1, result.orders)
        assertEquals(0, result.ordersZec.compareTo(BigDecimal("0.02")))
        assertEquals(0, result.other)
    }

    @Test
    fun aPaymentListedTwiceCountsOnce() {
        val result = reconcile(
            listOf(paidBy("tx1", first, "0.02"), paidBy("tx1", first, "0.02", height = 101), note("gift", "0.5"), note("gift", "0.5", height = 101)),
        )
        assertEquals(1, result.orders)
        assertEquals(0, result.ordersZec.compareTo(BigDecimal("0.02")))
        assertEquals(1, result.other)
        assertEquals(0, result.otherZec.compareTo(BigDecimal("0.5")))
    }

    @Test
    fun anUnderpaidOrderPaidUpByItsRemainderIsOnePaidOrder() {
        val result = reconcile(listOf(paidBy("half", first, "0.01"), paidBy("rest", first, "0.01", height = 103, time = ISSUED + 90)))
        assertEquals(1, result.orders)
        assertEquals(0, result.ordersZec.compareTo(BigDecimal("0.02")))
        assertEquals(0, result.other)
        assertEquals(0, result.missing)
    }

    @Test
    fun aPaymentOfAnotherDayOrNotMinedYetIsLeftOut() {
        val yesterday = note("old", "0.7", height = 50, time = ISSUED - 3_600)
        val unmined = note("pending", "0.3", height = null)
        val result = reconcile(listOf(paidBy("tx1", first, "0.02"), yesterday, unmined))
        assertEquals(1, result.orders)
        assertEquals(0, result.other)
        assertEquals(0, result.otherZec.signum())
    }

    @Test
    fun aWaitingOrUnderpaidOrderIsNotAPaidOrderAndItsPaymentIsNotAnOrdersStranger() {
        val result = reconcile(listOf(paidBy("half", first, "0.01")))
        assertEquals(0, result.orders)
        assertEquals(0, result.ordersZec.signum())
        assertEquals(0, result.other)
    }

    @Test
    fun aPaidOrderWhosePaymentTheWalletNoLongerSeesIsMissing() {
        val gone = OrderPayment("gone", SHOP, first.code, BigDecimal("0.02"), true, ISSUED + 30, 100)
        val book = CashierBook(listOf(CashierMatch.state(first, listOf(gone), ISSUED + 600)), emptyList())
        val result = CashierReconcile.of(book, emptyList(), DAY, ALMATY)
        assertEquals(1, result.missing)
        assertEquals(0, result.orders)
        assertEquals(0, result.ordersZec.signum())
    }

    @Test
    fun whatTheShopSentOutThatDayIsNotCounted() {
        // a refund or a transfer to the owner's spending wallet is no money received
        val sent = MemoJournal.entry("out", 100, ISSUED + 50, BigDecimal("0.4"), listOf("refund"), incoming = false)
        val result = reconcile(listOf(paidBy("tx1", first, "0.02"), sent))
        assertEquals(1, result.orders)
        assertEquals(0, result.other)
        assertEquals(0, result.otherZec.signum())
    }

    @Test
    fun aGiftListedOnceMinedAndOnceUnminedIsNotCountedYet() {
        // the wallet's two listings disagree: until every copy is mined it is not the day's money
        val result = reconcile(listOf(paidBy("tx1", first, "0.02"), note("gift", "0.5"), note("gift", "0.5", height = null)))
        assertEquals(1, result.orders)
        assertEquals(0, result.other)
        assertEquals(0, result.otherZec.signum())
    }

    @Test
    fun aPaymentMinedAtLocalMidnightIsTheNewDaysAndOneSecondBeforeIsNot() {
        val midnight = CashierDay.start(DAY, ALMATY)
        val result = reconcile(listOf(note("at", "0.5", time = midnight), note("before", "0.7", time = midnight - 1)))
        assertEquals(1, result.other)
        assertEquals(0, result.otherZec.compareTo(BigDecimal("0.5")))
        // and the next midnight already belongs to the next day
        val next = reconcile(listOf(note("next", "0.3", time = CashierDay.end(DAY, ALMATY))))
        assertEquals(0, next.other)
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        // 00:33 on 18 Dec 2025 in Almaty (UTC+5)
        const val ISSUED = 1_766_000_000L
        // Almaty as a fixed UTC+5: Kazakhstan moved to it in March 2024, and a JDK with an older tz database still says UTC+6
        val ALMATY: ZoneId = ZoneId.of("+05:00")
        val DAY: LocalDate = LocalDate.of(2025, 12, 18)
    }
}
