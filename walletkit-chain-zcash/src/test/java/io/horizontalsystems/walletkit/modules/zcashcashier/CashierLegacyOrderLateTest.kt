package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * docs/CASHIER.md#amounts-and-the-rate: an order saved before heights were kept (no
 * `issuedHeight` in the file) keeps the old clock rule. Its payment is late when its block's time
 * is after the order's `expiresAt`, never by heights; an unmined payment has no time yet, so it is
 * not called late (`CashierMatch.isLate`).
 */
class CashierLegacyOrderLateTest {
    private val order = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), ISSUED, EXPIRES, issuedHeight = null)

    private fun state(mined: Long?, time: Long, tip: Long? = HEIGHT + 100): OrderState {
        val entry = MemoJournal.entry("a", mined, time, BigDecimal("0.02"), listOf(order.memo))
        return CashierMatch.book(listOf(order), listOf(entry), SHOP, now = EXPIRES + 3_600, since = ISSUED, tipHeight = tip).orders.single()
    }

    @Test
    fun aPaymentMinedUpToTheOrdersClockTimeIsOnTimeAndOneSecondLaterIsLate() {
        val onTime = state(mined = HEIGHT + 1, time = EXPIRES)
        assertEquals(OrderStatus.Paid, onTime.status)
        assertFalse(onTime.late)
        val late = state(mined = HEIGHT + 1, time = EXPIRES + 1)
        assertEquals(OrderStatus.Paid, late.status)
        assertTrue(late.late)
    }

    @Test
    fun heightsDoNotDecideForAnOrderWithoutOne() {
        // a block far past any 12-block window, with a time inside the order's 15 minutes
        assertFalse(state(mined = HEIGHT + 1_000, time = ISSUED + 10, tip = HEIGHT + 1_000).late)
    }

    @Test
    fun anUnminedPaymentHasNoTimeYetSoItIsNotCalledLate() {
        // the wallet dates an unmined transaction with the phone's clock; the cashier ignores it
        listOf(HEIGHT + 100, null).forEach { tip ->
            val s = state(mined = null, time = EXPIRES + 86_400, tip = tip)
            assertEquals(OrderStatus.Paid, s.status)
            assertFalse(s.settled)
            assertFalse(s.late)
        }
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val EXPIRES = ISSUED + 900
        const val HEIGHT = 3_000_000L
    }
}
