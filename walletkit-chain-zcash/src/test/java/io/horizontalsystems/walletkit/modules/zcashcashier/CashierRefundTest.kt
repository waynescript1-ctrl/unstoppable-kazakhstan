package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CashierRefundTest {
    private val order = ShopOrder(3, "dukeni-almaty", "7KQ2M9XD", BigDecimal("1500"), BigDecimal("250000"), BigDecimal("0.006"), 0, 900, 100)

    private fun payment(id: String, amount: String, confirmed: Boolean = true, shared: Boolean = false) =
        OrderPayment(id, order.shop, order.code, BigDecimal(amount), confirmed, if (confirmed) 10 else 0, if (confirmed) 105L else null, shared)

    private fun state(vararg payments: OrderPayment) = CashierMatch.state(order, payments.toList(), 60, tipHeight = 105)

    @Test
    fun theExtraIsWhatCameInAboveTheInvoice() {
        assertEquals(BigDecimal("0.004"), CashierRefund.extra(state(payment("a", "0.01"))))
        // paid twice: the whole second payment is extra
        assertEquals(BigDecimal("0.006"), CashierRefund.extra(state(payment("a", "0.006"), payment("b", "0.006"))))
    }

    @Test
    fun noRefundAmountUnlessOverpaidAndMined() {
        assertNull(CashierRefund.extra(state()))
        assertNull(CashierRefund.extra(state(payment("a", "0.006"))))
        assertNull(CashierRefund.extra(state(payment("a", "0.003"))))
        assertNull(CashierRefund.extra(state(payment("a", "0.01", confirmed = false))))
        assertNull(CashierRefund.extra(state(payment("a", "0.01", shared = true))))
    }

    @Test
    fun anOverpaymentThatCameLateIsStillRefundedInFull() {
        // mined after the invoice's expiry height: marked late, but the extra is still the buyer's
        val late = OrderPayment("a", order.shop, order.code, BigDecimal("0.01"), true, 10, order.expiryHeight!! + 5)
        val state = CashierMatch.state(order, listOf(late), 60, tipHeight = order.expiryHeight!! + 6)
        assertTrue(state.late)
        assertEquals(BigDecimal("0.004"), CashierRefund.extra(state))
    }

    @Test
    fun anExtraRecordedAsRefundedIsNotOfferedAgain() {
        val overpaid = state(payment("a", "0.01"))
        assertFalse(CashierRefund.refunded(overpaid, CashierRefundBook()))
        assertEquals(BigDecimal("0.004"), CashierRefund.extra(overpaid, CashierRefundBook()))
        val book = (CashierRefundBook().request(overpaid, BUYER, BigDecimal("0.004"), 1_000, SHOP_ADDRESS) as CashierRefundBook.Result.Ok).book
        // the screen shows it refunded, not overpaid, and has no extra left to offer
        assertTrue(CashierRefund.refunded(overpaid, book))
        assertNull(CashierRefund.extra(overpaid, book))
    }

    @Test
    fun aPartRefundedLeavesTheRestOfTheExtra() {
        val overpaid = state(payment("a", "0.01"))
        val book = (CashierRefundBook().request(overpaid, BUYER, BigDecimal("0.001"), 1_000, SHOP_ADDRESS) as CashierRefundBook.Result.Ok).book
        assertFalse(CashierRefund.refunded(overpaid, book))
        assertEquals(BigDecimal("0.003"), CashierRefund.extra(overpaid, book))
    }

    @Test
    fun anotherOrdersRefundDoesNotCount() {
        val overpaid = state(payment("a", "0.01"))
        val other = order.copy(number = 4, code = "9ZZZ2M9X")
        val otherState = CashierMatch.state(other, listOf(OrderPayment("b", other.shop, other.code, BigDecimal("0.01"), true, 10, 105L)), 60, tipHeight = 105)
        val book = (CashierRefundBook().request(otherState, BUYER, BigDecimal("0.004"), 1_000, SHOP_ADDRESS) as CashierRefundBook.Result.Ok).book
        assertFalse(CashierRefund.refunded(overpaid, book))
        assertEquals(BigDecimal("0.004"), CashierRefund.extra(overpaid, book))
    }

    private companion object {
        const val SHOP_ADDRESS = "u1shopshopshopshopshopshopshopshop"
        const val BUYER = "u1qpzry9x8gf2tvdw0s3jn54khce6mua7lqpzry9x8gf2tvdw0s3jn54khce6mua7l"
    }
}
