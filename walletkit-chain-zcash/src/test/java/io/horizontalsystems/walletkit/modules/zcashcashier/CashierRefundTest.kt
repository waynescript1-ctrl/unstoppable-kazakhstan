package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
