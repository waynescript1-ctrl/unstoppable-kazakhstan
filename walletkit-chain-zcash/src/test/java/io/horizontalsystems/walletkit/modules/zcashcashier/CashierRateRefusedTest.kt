package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

/**
 * A ZEC price in tenge of zero or below is no rate: it never reaches the issue form, and an
 * invoice is never issued, typed or tapped at it. (A price that is no number cannot arrive: the
 * wallet holds prices as decimals; the tenge rate's broken answers are refused where it is
 * loaded, `FallbackRateAbsurdTest`.)
 */
class CashierRateRefusedTest {
    private val ledger = CashierLedger(shop = "dukeni-almaty")

    @Test
    fun aPriceOfZeroOrBelowIsNoRate() {
        for (value in listOf("0", "0.00", "-0.01", "-250000")) {
            assertNull(value, CashierRate.usable(BigDecimal(value), NOW, NOW, tengeRateUsable = true))
        }
        assertEquals(0, BigDecimal("250000").compareTo(CashierRate.usable(BigDecimal("250000"), NOW, NOW, true)))
        // a good price is no rate either while the tenge rate it was converted with is not usable
        assertNull(CashierRate.usable(BigDecimal("250000"), NOW, NOW, tengeRateUsable = false))
    }

    @Test
    fun noInvoiceIsIssuedTypedOrTappedAtARateOfZeroOrBelow() {
        for (value in listOf("0", "-250000")) {
            val rate = BigDecimal(value)
            assertNull(value, CashierAmount.zecFor(BigDecimal("5000"), rate))
            assertNull(value, ledger.issue(BigDecimal("5000"), rate, "7KQ2M9XD", NOW, HEIGHT))
            assertNull(value, CashierAmount.preview("5000", 0, rate).zec)
            assertFalse(value, CashierAmount.sellable(BigDecimal("5000"), 0, null, rate))
        }
        // without a rate the form shows the tenge it was given and no ZEC amount
        val withoutRate = CashierAmount.preview("5000", 0, null)
        assertNull(withoutRate.zec)
        assertEquals(0, BigDecimal("5000").compareTo(withoutRate.totalKzt))
    }

    private companion object {
        const val NOW = 1_766_000_000L
        const val HEIGHT = 3_000_000L
    }
}
