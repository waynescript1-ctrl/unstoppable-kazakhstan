package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

/**
 * What the Z-report's money columns hold for an order: `paid_zec` every payment of it, mined or
 * not (as the screen's order row shows it); `mined_zec` only its mined payments, the money the
 * day's totals and the shift QR count. Summed over the order rows, `mined_zec` is the summary's
 * total, so the file and the QR the accountant keeps agree even with a payment still unmined.
 */
class CashierZReportMinedTest {
    private fun order(number: Int, code: String, zec: String, kzt: String) =
        ShopOrder(number, SHOP, code, BigDecimal(kzt), RATE, BigDecimal(zec), ISSUED + number, ISSUED + 900)

    private val a = order(1, "7KQ2M9XD", "0.02", "5000")
    private val b = order(2, "05VA0QHP", "0.01", "2500")
    private val c = order(3, "8ABCDEFG", "0.02", "5000")

    // order 1 paid and mined with an unmined extra; order 2 paid by an unmined payment; order 3 waiting
    private val book = CashierMatch.book(
        listOf(a, b, c),
        listOf(
            MemoJournal.entry("a", 100, ISSUED + 30, BigDecimal("0.02"), listOf(a.memo)),
            MemoJournal.entry("x", null, 0, BigDecimal("0.004"), listOf(a.memo)),
            MemoJournal.entry("b", null, 0, BigDecimal("0.01"), listOf(b.memo)),
        ),
        SHOP,
        ISSUED + 60,
        ISSUED,
    )

    private fun column(name: String): List<String> {
        val index = CashierZReport.HEADER.indexOf(name)
        return book.orders.sortedBy { it.order.number }.map { CashierZReport.orderRecord(it)[index] }
    }

    @Test
    fun paidZecHoldsEveryPaymentMinedOrNot() {
        assertEquals(listOf("0.024", "0.01", "0"), column("paid_zec"))
    }

    @Test
    fun minedZecHoldsTheMinedPaymentsAndAddsUpToTheDaysTotal() {
        assertEquals(listOf("0.02", "0", "0"), column("mined_zec"))
        val total = column("mined_zec").fold(BigDecimal.ZERO) { acc, zec -> acc + BigDecimal(zec) }
        assertEquals(0, CashierZReport.summary(book).paidZec.compareTo(total))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        val RATE = BigDecimal("250000")
    }
}
