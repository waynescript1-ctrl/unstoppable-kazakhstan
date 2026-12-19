package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * "A screenshot is not a payment": an order turns Paid only from a note this wallet received
 * with the order's memo. Nothing the cashier is shown or types can do it: the book is built from
 * the wallet's own incoming transactions alone (the architecture rule
 * `CashierPaymentRulesTest` checks no other code makes an order's state).
 */
class CashierPaidOnlyByNotesTest {
    private val rate = BigDecimal("250000")
    private val order = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), rate, BigDecimal("0.02"), ISSUED, ISSUED + 900)

    private fun statusWith(vararg entries: io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry) =
        CashierMatch.book(listOf(order), entries.toList(), SHOP, ISSUED + 60, ISSUED).orders.single().status

    @Test
    fun anOrderIsPaidByAReceivedNoteWithItsMemo() {
        assertEquals(OrderStatus.Paid, statusWith(MemoJournal.entry("tx1", 100, ISSUED + 30, BigDecimal("0.02"), listOf(order.memo))))
    }

    @Test
    fun withoutAReceivedNoteForItTheOrderIsNeverPaid() {
        // nothing received: what a screenshot shows does not reach the book
        assertEquals(OrderStatus.Waiting, statusWith())
        // the same memo on a transaction this wallet sent, not received
        assertEquals(OrderStatus.Waiting, statusWith(MemoJournal.entry("tx1", 100, ISSUED + 30, BigDecimal("0.02"), listOf(order.memo), incoming = false)))
        // the right amount received, but with no memo or another order's code or shop
        val other = order.copy(code = "05VA0QHP")
        assertEquals(OrderStatus.Waiting, statusWith(MemoJournal.entry("tx1", 100, ISSUED + 30, BigDecimal("0.02"), emptyList())))
        assertEquals(OrderStatus.Waiting, statusWith(MemoJournal.entry("tx2", 100, ISSUED + 30, BigDecimal("0.02"), listOf(other.memo))))
        assertEquals(
            OrderStatus.Waiting,
            statusWith(MemoJournal.entry("tx3", 100, ISSUED + 30, BigDecimal("0.02"), listOf(order.copy(shop = "other-shop").memo))),
        )
    }

    @Test
    fun aNoteForLessIsUnderpaidAndAnUnminedOneIsNotSettled() {
        assertEquals(OrderStatus.Underpaid, statusWith(MemoJournal.entry("tx1", 100, ISSUED + 30, BigDecimal("0.01"), listOf(order.memo))))
        val unmined = CashierMatch.book(
            listOf(order), listOf(MemoJournal.entry("tx1", null, 0, BigDecimal("0.02"), listOf(order.memo))), SHOP, ISSUED + 60, ISSUED,
        ).orders.single()
        assertEquals(OrderStatus.Paid, unmined.status)
        assertFalse(unmined.settled)
        assertTrue(unmined.awaitingConfirmation)
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
    }
}
