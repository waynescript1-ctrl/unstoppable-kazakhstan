package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CashierCustomerDisplayTest {
    private val address = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
    private val order = ShopOrder(
        7, "dukeni-almaty", "7KQ2M9XD", BigDecimal("1500"), BigDecimal("250000"), BigDecimal("0.006"),
        0, 900, issuedHeight = 100, item = "Шұбат",
    )
    private val other = order.copy(number = 6, code = "05VA0QHP", amountKzt = BigDecimal("99999"))
    private val uri = CashierInvoice.shown(address, order).uri!!

    private fun payment(confirmed: Boolean, amount: String = "0.006") =
        OrderPayment("tx", order.shop, order.code, BigDecimal(amount), confirmed, if (confirmed) 10 else 0, if (confirmed) 105L else null)

    @Test
    fun aWaitingOrderShowsItsAmountsNumberAndQrOnly() {
        val book = CashierMatch.book(listOf(other, order), emptyList(), order.shop, 60, 0, tipHeight = 101)
        val display = CashierCustomerDisplay.of(book.orders.single { it.order.number == 7 }, uri)!!
        assertEquals(CashierCustomerDisplay.Display(7, "Шұбат", BigDecimal("1500"), BigDecimal("0.006"), uri, paid = false), display)
        // nothing of another order, the day or the wallet travels with it
        assertFalse(display.toString().contains("99999"))
        assertFalse(display.toString().contains(other.code))
    }

    @Test
    fun aSettledOrderShowsPaidWithoutAQr() {
        val state = CashierMatch.state(order, listOf(payment(confirmed = true)), 60, tipHeight = 105)
        val display = CashierCustomerDisplay.of(state, uri)!!
        assertTrue(display.paid)
        assertNull(display.uri)
    }

    @Test
    fun aSettledOrderIsShownAsPaidEvenWithoutAVerifiedLink() {
        // the link is for paying; once paid, the customer still sees Paid if the address was lost meanwhile
        val state = CashierMatch.state(order, listOf(payment(confirmed = true)), 60, tipHeight = 105)
        assertEquals(CashierCustomerDisplay.Display(7, "Шұбат", BigDecimal("1500"), BigDecimal("0.006"), null, paid = true), CashierCustomerDisplay.of(state, null))
    }

    @Test
    fun anOverpaidOrderIsShownAsPaidToo() {
        // the customer paid at least the invoice: the extra is the cashier's to settle, not the screen's
        val state = CashierMatch.state(order, listOf(payment(confirmed = true, amount = "0.009")), 60, tipHeight = 105)
        assertEquals(OrderStatus.Overpaid, state.status)
        assertTrue(CashierCustomerDisplay.of(state, uri)!!.paid)
    }

    @Test
    fun anOrderPaidTogetherWithOthersIsNotShownAsPaid() {
        // one payment named several orders and its split is not known: the cashier checks by hand first
        val together = OrderPayment("tx", order.shop, order.code, BigDecimal("0.006"), true, 10, 105L, shared = true)
        val state = CashierMatch.state(order, listOf(together), 60, tipHeight = 105)
        assertTrue(state.settled)
        assertNull(CashierCustomerDisplay.of(state, uri))
    }

    @Test
    fun nothingIsShownWithoutAnOrderALinkOrAWaitingOrSettledState() {
        assertNull(CashierCustomerDisplay.of(null, uri))
        // the link did not pass its check, or the height is unknown: no QR to the customer
        assertNull(CashierCustomerDisplay.of(CashierMatch.state(order, emptyList(), 60, tipHeight = 101), null))
        // expired, underpaid, or paid but not mined yet
        assertNull(CashierCustomerDisplay.of(CashierMatch.state(order, emptyList(), 60, tipHeight = 112), uri))
        assertNull(CashierCustomerDisplay.of(CashierMatch.state(order, listOf(payment(true, "0.003")), 60, tipHeight = 105), uri))
        assertNull(CashierCustomerDisplay.of(CashierMatch.state(order, listOf(payment(false)), 60, tipHeight = 101), uri))
    }
}
