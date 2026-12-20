package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.math.BigDecimal

/** One transaction whose outputs carry the same invoice memo more than once. */
class CashierSameMemoTwiceTest {
    private val order = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), ISSUED, ISSUED + 900)

    @Test
    fun twoOutputsWithTheSameMemoAreOnePaymentOfTheWholeAmount() {
        // a wallet that splits the amount into two notes, each with the order's memo
        val entry = MemoJournal.entry("ab", 100, ISSUED + 30, BigDecimal("0.02"), listOf(order.memo, order.memo))
        val state = CashierMatch.book(listOf(order), listOf(entry), SHOP, ISSUED + 60, since = ISSUED).orders.single()
        assertEquals(OrderStatus.Paid, state.status)
        assertEquals(1, state.payments.size)
        assertFalse(state.paidInParts || state.paidTogether)
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
    }
}
