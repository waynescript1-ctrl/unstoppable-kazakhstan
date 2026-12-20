package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

/**
 * The day's totals in tenge and ZEC, on the screen and in the shift QR, are the money mined for
 * the day's orders: a payment still unmined may drop out, so it is not in a total the accountant
 * signs, as it is not in the paid count or the reconciliation.
 */
class CashierShiftTotalsTest {
    private fun order(number: Int, code: String, zec: String, kzt: String) =
        ShopOrder(number, SHOP, code, BigDecimal(kzt), RATE, BigDecimal(zec), ISSUED + number, ISSUED + 900)

    private val a = order(1, "7KQ2M9XD", "0.02", "5000")
    private val b = order(2, "05VA0QHP", "0.01", "2500")
    private val c = order(3, "8ABCDEFG", "0.02", "5000")

    private fun pay(id: String, order: ShopOrder, zec: String, mined: Boolean = true) =
        MemoJournal.entry(id, if (mined) 100 else null, if (mined) ISSUED + 30 else 0, BigDecimal(zec), listOf(order.memo))

    private fun book(vararg entries: io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry) =
        CashierMatch.book(listOf(a, b, c), entries.toList(), SHOP, ISSUED + 60, ISSUED)

    @Test
    fun anUnminedPaymentIsNotInTheTotals() {
        // order 1 paid and mined; order 2 paid by a payment not mined yet
        val summary = CashierZReport.summary(book(pay("a", a, "0.02"), pay("b", b, "0.01", mined = false)))
        assertEquals(1, summary.paidOrders)
        assertEquals(0, BigDecimal("0.02").compareTo(summary.paidZec))
        assertEquals(0, BigDecimal("5000").compareTo(summary.paidKzt))
    }

    @Test
    fun aMinedPartOfAnUnderpaidOrderIsInTheTotalsAndAnUnminedExtraIsNot() {
        // order 1 paid and mined with an unmined extra on top; order 3 short by half, mined
        val summary = CashierZReport.summary(
            book(pay("a", a, "0.02"), pay("x", a, "0.004", mined = false), pay("c", c, "0.01")),
        )
        assertEquals(1, summary.paidOrders)
        assertEquals(0, BigDecimal("0.03").compareTo(summary.paidZec))
        assertEquals(0, BigDecimal("7500").compareTo(summary.paidKzt))
    }

    @Test
    fun theShiftQrCarriesTheMinedTotals() {
        val payload = CashierShiftQr.of(SHOP, LocalDate.of(2025, 12, 17), book(pay("a", a, "0.02"), pay("b", b, "0.01", mined = false)))
        assertTrue(payload, payload.lines().contains("total_kzt: ${OrderMemo.plainKzt(BigDecimal("5000"))}"))
        assertTrue(payload, payload.lines().contains("total_zec: 0.02"))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        val RATE = BigDecimal("250000")
    }
}
