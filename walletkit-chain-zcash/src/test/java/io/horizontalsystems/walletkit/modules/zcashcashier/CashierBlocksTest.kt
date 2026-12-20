package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashcashier.CashierBlocks.Progress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CashierBlocksTest {
    private val issued = 3_000_000L
    private val order = ShopOrder(5, "dukeni-almaty", "7KQ2M9XD", BigDecimal("1500"), BigDecimal("250000"), BigDecimal("0.006"), 0, 900, issued)
    private val expiry = issued + CashierLedger.EXPIRY_BLOCKS

    private fun waiting(tip: Long?) = CashierBlocks.progress(CashierMatch.state(order, emptyList(), 60, tip), tip)

    private fun paid(mined: Long, tip: Long?) = CashierBlocks.progress(
        CashierMatch.state(order, listOf(OrderPayment("tx", order.shop, order.code, BigDecimal("0.006"), true, 10, mined)), 60, tip),
        tip,
    )

    @Test
    fun aWaitingInvoiceCountsTheBlocksItHasLeft() {
        assertEquals(Progress.Left(12, 15), waiting(issued))
        assertEquals(Progress.Left(1, 2), waiting(expiry - 1))
        // at the expiry height it is Expired: nothing left to count
        assertNull(waiting(expiry))
    }

    @Test
    fun afterAReorgBelowTheIssueHeightNoMoreThanTwelveBlocksAreShown() {
        assertEquals(Progress.Left(12, 15), waiting(issued - 3))
    }

    @Test
    fun aSettledOrderCountsItsConfirmations() {
        assertEquals(Progress.Confirmed(1, issued + 2), paid(issued + 2, issued + 2))
        assertEquals(Progress.Confirmed(10, issued + 2), paid(issued + 2, issued + 11))
        // a payment mined after expiry is late but still settled
        assertEquals(Progress.Confirmed(1, expiry + 1), paid(expiry + 1, expiry + 1))
    }

    @Test
    fun anOrderPaidInPartsCountsFromItsNewestPayment() {
        // the goods are handed over on the last part: its depth is what the row says
        val part = { id: String, mined: Long -> OrderPayment(id, order.shop, order.code, BigDecimal("0.003"), true, 10, mined) }
        val state = CashierMatch.state(order, listOf(part("a", issued + 2), part("b", issued + 5)), 60, issued + 6)
        assertEquals(Progress.Confirmed(2, issued + 5), CashierBlocks.progress(state, issued + 6))
    }

    @Test
    fun aSettledOrderWhosePaymentHasNoKnownBlockHasNoBlockLine() {
        // a payment read before blocks were kept: settled, but its depth is not known
        val state = CashierMatch.state(order, listOf(OrderPayment("tx", order.shop, order.code, BigDecimal("0.006"), true, 10)), 60, issued + 5)
        assertTrue(state.settled)
        assertNull(CashierBlocks.progress(state, issued + 5))
    }

    @Test
    fun nothingIsCountedWithoutATipOrWhenTheTipIsBelowThePaymentsBlock() {
        assertNull(waiting(null))
        assertNull(paid(issued + 2, null))
        // a reorg the wallet has not caught up with: the tip went below the payment's block
        assertNull(paid(issued + 2, issued + 1))
    }

    @Test
    fun anUnderpaidOrAnOrderWithoutHeightHasNoBlockLine() {
        val under = CashierMatch.state(order, listOf(OrderPayment("tx", order.shop, order.code, BigDecimal("0.003"), true, 10, issued + 2)), 60, issued + 5)
        assertNull(CashierBlocks.progress(under, issued + 5))
        val old = order.copy(issuedHeight = null)
        assertNull(CashierBlocks.progress(CashierMatch.state(old, emptyList(), 60, issued), issued))
    }

    @Test
    fun theOpenInvoiceSaysHowManyBlocksItStillHoldsItsRate() {
        val open = { tip: Long? -> CashierBlocks.holding(CashierMatch.state(order, emptyList(), 60, tip), tip) }
        // 12 at issue, 1 in the last block, none at the expiry height (0 left) or with no tip
        assertEquals(Progress.Left(12, 15), open(issued))
        assertEquals(Progress.Left(1, 2), open(expiry - 1))
        assertNull(open(expiry))
        assertNull(open(null))
        // a paid invoice holds nothing any more
        assertNull(CashierBlocks.holding(CashierMatch.state(order, listOf(OrderPayment("tx", order.shop, order.code, BigDecimal("0.006"), true, 10, issued + 2)), 60, issued + 3), issued + 3))
    }
}
