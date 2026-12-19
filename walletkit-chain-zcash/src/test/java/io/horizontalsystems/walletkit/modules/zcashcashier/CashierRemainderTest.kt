package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** An Underpaid order's remainder, its link, payments added up, and the customer display's two languages. */
class CashierRemainderTest {
    private val ours = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
    private val thief = "ztestsapling1jp3kakz5lq4s6uqnxpqdwlpxfl0n9ydf5wt5x3plgnxpdtz8yqvp9l7jx3a6xq4p0lwrq5nq0d9e"
    private val order = ShopOrder(42, "dukeni-almaty", "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), 0, 900, ISSUED_HEIGHT)

    private fun pay(id: String, zec: String, height: Long? = ISSUED_HEIGHT + 2, shared: Boolean = false) =
        OrderPayment(id, order.shop, order.code, BigDecimal(zec), height != null, if (height != null) 100 else 0, height, shared)

    private fun state(vararg payments: OrderPayment, tip: Long = ISSUED_HEIGHT + 3) = CashierMatch.state(order, payments.toList(), 0, tip)

    @Test
    fun twoPartialPaymentsAddUpToPaid() {
        val first = state(pay("a", "0.015"))
        assertEquals(OrderStatus.Underpaid, first.status)
        assertEquals(0, BigDecimal("0.005").compareTo(CashierRemainder.missing(first)))
        assertEquals(0, BigDecimal("1250").compareTo(CashierRemainder.missingKzt(first)))
        val both = state(pay("a", "0.015"), pay("b", "0.005", height = ISSUED_HEIGHT + 4), tip = ISSUED_HEIGHT + 5)
        assertEquals(OrderStatus.Paid, both.status)
        assertTrue(both.settled)
        assertTrue(both.paidInParts)
        assertFalse(both.paidTwice)
        assertFalse(both.late)
        assertNull(CashierRemainder.missing(both))
    }

    @Test
    fun aPartialPaymentStaysUnderpaidAfterTheInvoiceExpires() {
        val expired = state(pay("a", "0.015"), tip = ISSUED_HEIGHT + 100)
        assertEquals(OrderStatus.Underpaid, expired.status)
        assertEquals(0, BigDecimal("0.005").compareTo(CashierRemainder.missing(expired)))
        // the remainder paid after expiry still adds up, marked late (the rate of issue is old)
        val lateRest = state(pay("a", "0.015"), pay("b", "0.005", height = ISSUED_HEIGHT + 90), tip = ISSUED_HEIGHT + 100)
        assertEquals(OrderStatus.Paid, lateRest.status)
        assertTrue(lateRest.late)
    }

    @Test
    fun theRemainderLinkAsksExactlyTheMissingAmountWithTheOrdersMemo() {
        val short = state(pay("a", "0.015"))
        val link = CashierRemainder.uri(ours, short)!!
        val expected = (ZcashRequestUri.build(ours, BigDecimal("0.005"), order.memo, CashierInvoice.label(order)) as ZcashRequestUri.Result.Success).uri
        assertEquals(expected, link)
        val remainders = CashierRemainder.of(listOf(short))
        assertEquals(CashierLinkCheck.Result.Remainder(42), CashierLinkCheck.check(link, ours, listOf(order), remainders))
        // without the order being short, the same link is a changed invoice; the invoice itself still matches
        assertEquals(CashierLinkCheck.Result.Changed(42), CashierLinkCheck.check(link, ours, listOf(order)))
        assertEquals(CashierLinkCheck.Result.Matches(42), CashierLinkCheck.check(CashierInvoice.uri(ours, order)!!, ours, listOf(order), remainders))
    }

    @Test
    fun aRemainderLinkWithAnotherAmountMemoOrAddressIsRefused() {
        val remainders = CashierRemainder.of(listOf(state(pay("a", "0.015"))))
        fun link(address: String, zec: String, memo: String) =
            (ZcashRequestUri.build(address, BigDecimal(zec), memo, CashierInvoice.label(order)) as ZcashRequestUri.Result.Success).uri
        assertEquals(CashierLinkCheck.Result.Changed(42), CashierLinkCheck.check(link(ours, "0.004", order.memo), ours, listOf(order), remainders))
        assertEquals(CashierLinkCheck.Result.Changed(42), CashierLinkCheck.check(link(ours, "0.005", order.memo + "x"), ours, listOf(order), remainders))
        assertEquals(CashierLinkCheck.Result.OtherAddress, CashierLinkCheck.check(link(thief, "0.005", order.memo), ours, listOf(order), remainders))
    }

    @Test
    fun onlyAnUnderpaidOrderPaidByItsOwnPaymentsHasARemainder() {
        assertNull(CashierRemainder.missing(state()))
        assertNull(CashierRemainder.missing(state(pay("a", "0.02"))))
        assertNull(CashierRemainder.missing(state(pay("a", "0.03"))))
        // a payment shared with other orders: how it splits is a guess, so no remainder link
        assertNull(CashierRemainder.missing(state(pay("a", "0.015", shared = true))))
        assertNull(CashierRemainder.uri(ours, state(pay("a", "0.02"))))
        assertTrue(CashierRemainder.of(listOf(state(), state(pay("a", "0.02")))).isEmpty())
        // two payments that pay too much are still "paid twice"
        val twice = state(pay("a", "0.02"), pay("b", "0.02"))
        assertTrue(twice.paidTwice)
        assertFalse(twice.paidInParts)
    }

    @Test
    fun theCustomerDisplaySaysEachLineInKazakhThenRussianOnce() {
        val words = mapOf("kk" to "Төлеу үшін сканерлеңіз", "ru" to "Отсканируйте для оплаты")
        assertEquals(listOf("kk", "ru"), CashierCustomerDisplay.LANGUAGES)
        assertEquals(listOf("Төлеу үшін сканерлеңіз", "Отсканируйте для оплаты"), CashierCustomerDisplay.lines { words.getValue(it) })
        assertEquals(listOf("QR"), CashierCustomerDisplay.lines { "QR" })
    }

    private companion object {
        const val ISSUED_HEIGHT = 3_000_000L
    }
}
