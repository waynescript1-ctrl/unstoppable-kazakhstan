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

    private fun requested(state: OrderState, amount: String, book: CashierRefundBook = CashierRefundBook()) =
        (book.request(state, BUYER, BigDecimal(amount), 1_000, SHOP_ADDRESS) as CashierRefundBook.Result.Ok).book

    private fun confirmed(book: CashierRefundBook) = book.copy(
        refunds = book.refunds.map { it.copy(stage = RefundStage.Confirmed, sentTxId = TX_SENT, minedHeight = 120, minedAt = 2_000) },
    )

    @Test
    fun anExtraWhoseRefundIsRequestedIsNotOfferedAgainAndNotShownRefunded() {
        val overpaid = state(payment("a", "0.01"))
        assertNull(CashierRefund.shown(overpaid, CashierRefundBook()))
        assertEquals(BigDecimal("0.004"), CashierRefund.extra(overpaid, CashierRefundBook()))
        val book = requested(overpaid, "0.004")
        // asked for, not sent yet: "Refund requested", never "Refunded", and no extra left to offer
        assertEquals(CashierRefund.Shown.Requested, CashierRefund.shown(overpaid, book))
        assertNull(CashierRefund.extra(overpaid, book))
        val sent = book.markSent(book.refunds.single().id, TX_SENT)!!
        assertEquals(CashierRefund.Shown.Requested, CashierRefund.shown(overpaid, sent))
    }

    @Test
    fun onlyAConfirmedRefundIsShownRefunded() {
        val overpaid = state(payment("a", "0.01"))
        assertEquals(CashierRefund.Shown.Refunded, CashierRefund.shown(overpaid, confirmed(requested(overpaid, "0.004"))))
        // one part confirmed, the rest only asked for: still requested
        val first = confirmed(requested(overpaid, "0.001"))
        assertEquals(CashierRefund.Shown.Requested, CashierRefund.shown(overpaid, requested(overpaid, "0.003", first)))
    }

    @Test
    fun aPartRefundedLeavesTheRestOfTheExtra() {
        val overpaid = state(payment("a", "0.01"))
        val book = requested(overpaid, "0.001")
        assertNull(CashierRefund.shown(overpaid, book))
        assertEquals(BigDecimal("0.003"), CashierRefund.extra(overpaid, book))
    }

    @Test
    fun anotherOrdersRefundDoesNotCount() {
        val overpaid = state(payment("a", "0.01"))
        val other = order.copy(number = 4, code = "9ZZZ2M9X")
        val otherState = CashierMatch.state(other, listOf(OrderPayment("b", other.shop, other.code, BigDecimal("0.01"), true, 10, 105L)), 60, tipHeight = 105)
        val book = requested(otherState, "0.004")
        assertNull(CashierRefund.shown(overpaid, book))
        assertEquals(BigDecimal("0.004"), CashierRefund.extra(overpaid, book))
    }

    @Test
    fun recordingARefundSavesTheBookAndGivesItsRequest() {
        val overpaid = state(payment("a", "0.01"))
        var saved: CashierRefundBook? = null
        val recorded = CashierRefund.record(overpaid, CashierRefundBook(), BUYER, SHOP_ADDRESS) { saved = it; true }
        recorded as CashierRefund.Recorded.Ok
        assertTrue(recorded.uri.startsWith("zcash:$BUYER?"))
        assertEquals(recorded.book, saved)
        assertEquals(BigDecimal("0.004"), recorded.book.refunded(order))
    }

    @Test
    fun aBadAddressIsSaidAsSuchAndNothingIsSaved() {
        val overpaid = state(payment("a", "0.01"))
        val recorded = CashierRefund.record(overpaid, CashierRefundBook(), "not an address", SHOP_ADDRESS) { error("not saved") }
        assertEquals(CashierRefund.Recorded.BadAddress, recorded)
    }

    @Test
    fun aBookThatCouldNotBeSavedIsAFailureNotABadAddress() {
        val overpaid = state(payment("a", "0.01"))
        assertEquals(CashierRefund.Recorded.Failed, CashierRefund.record(overpaid, CashierRefundBook(), BUYER, SHOP_ADDRESS) { false })
    }

    @Test
    fun nothingLeftToRefundIsAFailureAndNothingIsSaved() {
        val overpaid = state(payment("a", "0.01"))
        val book = requested(overpaid, "0.004")
        assertEquals(CashierRefund.Recorded.Failed, CashierRefund.record(overpaid, book, BUYER, SHOP_ADDRESS) { error("not saved") })
    }

    private companion object {
        const val SHOP_ADDRESS = "u1shopshopshopshopshopshopshopshop"
        const val BUYER = "u1qpzry9x8gf2tvdw0s3jn54khce6mua7lqpzry9x8gf2tvdw0s3jn54khce6mua7l"
        const val TX_SENT = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
    }
}
