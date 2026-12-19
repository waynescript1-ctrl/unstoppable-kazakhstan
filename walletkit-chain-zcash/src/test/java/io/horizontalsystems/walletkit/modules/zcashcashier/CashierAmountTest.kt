package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class CashierAmountTest {
    private fun kzt(text: String) = CashierAmount.parseKzt(text)?.stripTrailingZeros()?.toPlainString()

    @Test
    fun tengeAsTyped() {
        assertEquals("5000", kzt("5000"))
        assertEquals("5000", kzt("5 000"))
        assertEquals("1250.5", kzt("1250,5"))
        assertEquals("1250.5", kzt("1250.50"))
        assertEquals("12", kzt("12."))
        assertEquals("0.01", kzt("0.01"))
        assertEquals("100000000", kzt("100000000"))
    }

    @Test
    fun notTenge() {
        listOf("", "0", "0.00", "-5", "1.234", "1e3", "abc", "1.2.3", "100000000.01", "1 000 000 000").forEach {
            assertNull(it, CashierAmount.parseKzt(it))
        }
    }

    @Test
    fun tengeOfZecAtTheRateOfIssue() {
        assertEquals(0, BigDecimal("1250.50").compareTo(CashierAmount.kztFor(BigDecimal("0.00513515"), BigDecimal("243517.89"))))
    }
}
