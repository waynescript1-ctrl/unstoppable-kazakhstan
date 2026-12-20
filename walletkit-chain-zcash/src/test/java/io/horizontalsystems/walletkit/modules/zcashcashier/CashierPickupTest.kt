package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashcashier.CashierPickup.Result
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId

class CashierPickupTest {
    private val order = ShopOrder(
        42, "dukeni-almaty", "7KQ2M9XD", BigDecimal("1500"), BigDecimal("250000"), BigDecimal("0.006"),
        issuedAt = 0, expiresAt = 900, issuedHeight = 100, item = "Шұбат 1 л",
    )
    private val other = ShopOrder(
        7, "dukeni-almaty", "AB12CD34", BigDecimal("2500"), BigDecimal("250000"), BigDecimal("0.01"),
        issuedAt = 0, expiresAt = 900, issuedHeight = 100,
    )
    private val txA = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90"
    private val txB = "ffeeddccbbaa99887766554433221100ffeeddccbbaa99887766554433221100"

    private fun payment(o: ShopOrder, amount: String, id: String = txA, mined: Boolean = true, shared: Boolean = false) =
        OrderPayment(id, o.shop, o.code, BigDecimal(amount), mined, if (mined) 1_766_131_500L else 0, if (mined) 105L else null, shared)

    private fun state(o: ShopOrder, vararg payments: OrderPayment) = CashierMatch.state(o, payments.toList(), 0, tipHeight = 110)

    private fun receipt(state: OrderState): String = CashierReceipt.text(
        state,
        CashierReceipt.Words("Чек", { "Тапсырыс #$it" }, { "Төленді: $it" }, { "Транзакция: $it" }, { "Блокқа түсті: $it" }),
        { "${it.toPlainString()} ₸" },
        { "${it.toPlainString()} ZEC" },
        ZoneId.of("Asia/Almaty"),
    )!!

    @Test
    fun readsTheOrderNumberTypedOrFromAReceipt() {
        assertEquals(42, CashierPickup.number("42"))
        assertEquals(42, CashierPickup.number(" #42 "))
        assertEquals(42, CashierPickup.number("Order #42 · Шұбат 1 л"))
        assertNull(CashierPickup.number("шұбат"))
        assertNull(CashierPickup.number("0"))
        // a bare number inside other words is not taken: the shop slug or an amount could hold digits
        assertNull(CashierPickup.number("1500 ₸"))
    }

    @Test
    fun emptyTextShowsNothing() {
        assertNull(CashierPickup.check("  ", emptyList()))
    }

    @Test
    fun aMinedFullPaymentIsHandedOver() {
        val paid = state(order, payment(order, "0.006"))
        assertEquals(Result.HandOver(42), CashierPickup.check("42", listOf(paid)))
    }

    @Test
    fun theReceiptThisPhoneGaveIsAccepted() {
        val paid = state(order, payment(order, "0.006"))
        assertEquals(Result.HandOver(42), CashierPickup.check(receipt(paid), listOf(paid)))
    }

    @Test
    fun aReceiptWhoseTransactionIsNotThisOrdersIsRefused() {
        val paid42 = state(order, payment(order, "0.006"))
        val paid7 = state(other, payment(other, "0.01", id = txB))
        // order 7's receipt with its number edited to 42
        val forged = receipt(paid7).replace("#7", "#42")
        assertEquals(Result.ReceiptMismatch(42), CashierPickup.check(forged, listOf(paid42, paid7)))
    }

    @Test
    fun twoPartsThatAddUpAreHandedOverAndTheReceiptListsBoth() {
        val parts = state(order, payment(order, "0.004"), payment(order, "0.002", id = txB))
        assertTrue(parts.paidInParts)
        assertEquals(Result.HandOver(42), CashierPickup.check(receipt(parts), listOf(parts)))
    }

    @Test
    fun aShortPaymentShowsWhatIsStillDueInZecAndTenge() {
        val short = state(order, payment(order, "0.004"))
        assertEquals(
            Result.Underpaid(42, BigDecimal("0.002"), CashierAmount.kztFor(BigDecimal("0.002"), BigDecimal("250000"))),
            CashierPickup.check("#42", listOf(short)),
        )
    }

    @Test
    fun aFullPaymentNotMinedYetWaits() {
        val unmined = state(order, payment(order, "0.006", mined = false))
        assertEquals(Result.NotMined(42), CashierPickup.check("42", listOf(unmined)))
    }

    @Test
    fun nothingReceivedIsNotPaid() {
        assertEquals(Result.NotPaid(42), CashierPickup.check("42", listOf(state(order))))
    }

    @Test
    fun aPaymentSharedWithOtherOrdersIsCheckedByHand() {
        val shared = state(order, payment(order, "0.006", shared = true))
        assertEquals(Result.CheckByHand(42), CashierPickup.check("42", listOf(shared)))
    }

    @Test
    fun anUnknownNumberOrTextIsNotAnOrder() {
        val paid = state(order, payment(order, "0.006"))
        assertEquals(Result.NoOrder(43), CashierPickup.check("43", listOf(paid)))
        assertEquals(Result.NotAnOrder, CashierPickup.check("hello", listOf(paid)))
    }

    @Test
    fun anOverpaidMinedOrderIsHandedOver() {
        val over = state(order, payment(order, "0.006"), payment(order, "0.006", id = txB))
        assertEquals(Result.HandOver(42), CashierPickup.check("42", listOf(over)))
    }
}
