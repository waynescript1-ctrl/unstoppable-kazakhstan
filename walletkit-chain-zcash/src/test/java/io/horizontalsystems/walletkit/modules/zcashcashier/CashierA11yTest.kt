package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Base64

class CashierA11yTest {
    private val order = ShopOrder(42, "dukeni-almaty", "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), 0, 900)
    private val words = CashierA11y.Words(
        order = { "Order $it" },
        status = { it.name },
        awaitingConfirmation = "waiting for confirmation",
        unconfirmed = "unconfirmed",
        late = "late",
        paidTwice = "paid twice",
        received = { "received $it" },
    )

    private fun label(state: OrderState) = CashierA11y.orderLabel(state, "5 000 ₸", "0.02 ZEC", "0.04 ZEC", words)

    private fun payment(id: String, confirmed: Boolean = true, time: Long = 10) =
        OrderPayment(id, order.shop, order.code, BigDecimal("0.02"), confirmed, time)

    @Test
    fun waiting() {
        assertEquals("Order 42, 5 000 ₸, 0.02 ZEC, Waiting", label(CashierMatch.state(order, emptyList(), 0)))
    }

    @Test
    fun paidButUnconfirmed() {
        // paid in full by a payment not mined yet: never read as "Paid"
        assertEquals("Order 42, 5 000 ₸, 0.02 ZEC, waiting for confirmation", label(CashierMatch.state(order, listOf(payment("a", confirmed = false)), 0)))
        assertEquals("Order 42, 5 000 ₸, 0.02 ZEC, Paid", label(CashierMatch.state(order, listOf(payment("a")), 0)))
    }

    @Test
    fun paidTwiceLateAndWhatCameIn() {
        // the payment that paid the invoice came after it expired (at 900): late
        val state = CashierMatch.state(order, listOf(payment("a", time = 950), payment("b", time = 1000)), 2000)
        assertEquals("Order 42, 5 000 ₸, 0.02 ZEC, Overpaid, late, paid twice, received 0.04 ZEC", label(state))
        // paid on time, the late second payment is only extra: not read as late
        val extraLate = CashierMatch.state(order, listOf(payment("a"), payment("b", time = 1000)), 2000)
        assertEquals("Order 42, 5 000 ₸, 0.02 ZEC, Overpaid, paid twice, received 0.04 ZEC", label(extraLate))
    }

    @Test
    fun aRemainderPaidAfterAShortFirstPaymentIsReadAsPaidInParts() {
        val inParts = CashierA11y.Words(
            order = words.order, status = words.status, awaitingConfirmation = words.awaitingConfirmation,
            unconfirmed = words.unconfirmed, late = words.late, paidTwice = words.paidTwice, received = words.received,
            paidInParts = "paid in parts",
        )
        val half = { id: String -> OrderPayment(id, order.shop, order.code, BigDecimal("0.01"), true, 10) }
        val state = CashierMatch.state(order, listOf(half("a"), half("b")), 0)
        assertEquals("Order 42, 5 000 ₸, 0.02 ZEC, Paid, paid in parts", CashierA11y.orderLabel(state, "5 000 ₸", "0.02 ZEC", "0.02 ZEC", inParts))
    }

    @Test
    fun theProductNameIsReadRightAfterTheOrderNumber() {
        val state = CashierMatch.state(order.copy(item = "Шұбат"), emptyList(), 0)
        assertEquals("Order 42, Шұбат, 5 000 ₸, 0.02 ZEC, Waiting", label(state))
    }

    @Test
    fun aShortPaymentNotMinedYetIsReadAsUnconfirmedWithWhatCameIn() {
        val short = OrderPayment("a", order.shop, order.code, BigDecimal("0.01"), false, 0)
        val state = CashierMatch.state(order, listOf(short), 0)
        val read = CashierA11y.orderLabel(state, "5 000 ₸", "0.02 ZEC", "0.01 ZEC", words)
        assertEquals("Order 42, 5 000 ₸, 0.02 ZEC, Underpaid, unconfirmed, received 0.01 ZEC", read)
    }

    @Test
    fun anOrderPaidTogetherWithOthersIsReadWithTheCheckByHandWarning() {
        val together = CashierA11y.Words(
            order = words.order, status = words.status, awaitingConfirmation = words.awaitingConfirmation,
            unconfirmed = words.unconfirmed, late = words.late, paidTwice = words.paidTwice, received = words.received,
            paidTogether = "paid together, check by hand",
        )
        val shared = OrderPayment("a", order.shop, order.code, BigDecimal("0.02"), true, 10, shared = true)
        val state = CashierMatch.state(order, listOf(shared), 0)
        assertEquals("Order 42, 5 000 ₸, 0.02 ZEC, Paid, paid together, check by hand", CashierA11y.orderLabel(state, "5 000 ₸", "0.02 ZEC", "0.02 ZEC", together))
    }

    @Test
    fun theInvoiceLinkCarriesAmountMemoAndLabel() {
        val address = "u1testaddress"
        val uri = CashierInvoice.uri(address, order)!!
        val memo = Base64.getUrlEncoder().withoutPadding().encodeToString(order.memo.toByteArray())
        assertEquals("zcash:$address?amount=0.02&memo=$memo&label=dukeni-almaty%20%2342", uri)
    }

    @Test
    fun noLinkOnATransparentAddress() {
        assertNull(CashierInvoice.uri("t1abc", order))
    }
}
