package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId

/**
 * Three edges: the amount to give back of an order paid in parts while a block is undone under
 * one part; the receipt's mined time on the other side of the date line between UTC and Almaty;
 * and an invoice memo typed in other letter case and with extra spaces.
 */
class CashierEdgeCasesTest {
    private val order = ShopOrder(42, SHOP, "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), ISSUED, ISSUED + 900, HEIGHT)

    private fun pay(id: String, zec: String, height: Long?, time: Long = ISSUED + 30) =
        OrderPayment(id, SHOP, order.code, BigDecimal(zec), height != null, if (height != null) time else 0, height)

    private fun state(vararg payments: OrderPayment) = CashierMatch.state(order, payments.toList(), ISSUED + 60, HEIGHT + 5)

    @Test
    fun theExtraOfAnOrderPaidInPartsWaitsWhileABlockUnderOnePartIsUndone() {
        val parts = arrayOf(pay("a", "0.015", HEIGHT + 1), pay("b", "0.008", HEIGHT + 2))
        assertEquals(0, BigDecimal("0.003").compareTo(CashierRefund.extra(state(*parts))))
        // the block of the second part is undone: still Overpaid on paper, but the mined part does not reach the invoice: nothing to give back
        val undone = state(parts[0], pay("b", "0.008", null))
        assertEquals(OrderStatus.Overpaid, undone.status)
        assertTrue(!undone.settled)
        assertNull(CashierRefund.extra(undone))
        assertNull(CashierRemainder.missing(undone))
        // the first part undone instead: the second alone does not reach the invoice either
        assertNull(CashierRefund.extra(state(pay("a", "0.015", null), parts[1])))
        // mined again, in a later block: the same extra
        assertEquals(0, BigDecimal("0.003").compareTo(CashierRefund.extra(state(parts[0], pay("b", "0.008", HEIGHT + 4)))))
    }

    @Test
    fun theReceiptSaysTheMinedTimeInTheShopsZoneAcrossTheDateLine() {
        // 23:30 UTC on 17 December is 04:30 on 18 December in Almaty (UTC+5)
        val paid = state(pay("a", "0.02", HEIGHT + 1, time = UTC_2330))
        fun mined(zone: ZoneId) =
            CashierReceipt.text(paid, WORDS, { it.toPlainString() }, { it.toPlainString() }, zone)!!.lines().last()
        // a fixed UTC+5, not "Asia/Almaty": a JDK with a tz database older than 2024a still puts Almaty at UTC+6
        assertEquals("Mined: 18.12.2025 04:30", mined(ZoneId.of("+05:00")))
        assertEquals("Mined: 17.12.2025 23:30", mined(ZoneId.of("UTC")))
    }

    @Test
    fun anInvoiceMemoInOtherCaseAndWithExtraSpacesStillPaysTheOrder() {
        val typed = listOf(
            "aq1|dukeni-almaty|7kq2m9xd|",
            "Aq1| Dukeni-Almaty | 7kq2-m9xd |#42 5000 KZT",
            "  AQ1|DUKENI-ALMATY|7KQ2 M9XD|  ",
        )
        typed.forEach { memo ->
            val entries = listOf(MemoJournal.entry("tx", HEIGHT + 1, ISSUED + 30, BigDecimal("0.02"), listOf(memo)))
            val book = CashierMatch.book(listOf(order), entries, SHOP, ISSUED + 60, ISSUED, tipHeight = HEIGHT + 5)
            assertTrue(memo, book.orders.single().settled)
            assertTrue(memo, book.unmatched.isEmpty())
        }
        // another code, even one letter off, pays nothing
        val other = listOf(MemoJournal.entry("tx", HEIGHT + 1, ISSUED + 30, BigDecimal("0.02"), listOf("AQ1|dukeni-almaty|7KQ2M9XE|")))
        assertEquals(OrderStatus.Waiting, CashierMatch.book(listOf(order), other, SHOP, ISSUED + 60, ISSUED, tipHeight = HEIGHT + 5).orders.single().status)
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        const val UTC_2330 = 1_766_014_200L
        val WORDS = CashierReceipt.Words(
            title = "Receipt",
            order = { "Order #$it" },
            paid = { "Paid: $it" },
            transaction = { "Transaction: $it" },
            mined = { "Mined: $it" },
        )
    }
}
