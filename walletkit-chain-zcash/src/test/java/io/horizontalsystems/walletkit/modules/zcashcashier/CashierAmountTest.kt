package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun theToleranceIsHalfATengeRoundedUpAndOneZatoshiWithoutAUsableRate() {
        // 0.5 ₸ at 250 000 ₸/ZEC is exactly 0.000002 ZEC; at 243 517.89 it is rounded up to the zatoshi
        assertEquals(0, BigDecimal("0.000002").compareTo(CashierAmount.tolerance(BigDecimal("250000"))))
        assertEquals(0, BigDecimal("0.00000206").compareTo(CashierAmount.tolerance(BigDecimal("243517.89"))))
        // a rate of 0 or below (never issued with, but read from a damaged file) leaves no slack but one zatoshi
        assertEquals(CashierAmount.ZATOSHI, CashierAmount.tolerance(BigDecimal.ZERO))
        assertEquals(CashierAmount.ZATOSHI, CashierAmount.tolerance(BigDecimal("-1")))
    }

    @Test
    fun tengeOfZecAtTheRateOfIssue() {
        assertEquals(0, BigDecimal("1250.50").compareTo(CashierAmount.kztFor(BigDecimal("0.00513515"), BigDecimal("243517.89"))))
    }

    @Test
    fun theZecAmountIsRoundedUpSoTheShopIsNeverUnderpaid() {
        val rate = BigDecimal("243517.89")
        // 0.01 / 243517.89 = 0.0000000410...: half up gave 4 zatoshi, worth less than 0.01 ₸
        val zec = CashierAmount.zecFor(BigDecimal("0.01"), rate)!!
        assertEquals(BigDecimal("0.00000005"), zec)
        assertTrue(zec.multiply(rate) >= BigDecimal("0.01"))
        assertTrue(CashierAmount.roundedUp(BigDecimal("0.01"), rate, zec))
        // 1250.5 / 243517.89 = 0.005135149...: up to 0.00513515
        assertEquals(BigDecimal("0.00513515"), CashierAmount.zecFor(BigDecimal("1250.5"), rate))
        for (kzt in listOf("1", "7.77", "1250.5", "99999999.99")) {
            val z = CashierAmount.zecFor(BigDecimal(kzt), rate)!!
            assertTrue(kzt, z.multiply(rate) >= BigDecimal(kzt))
            assertTrue(kzt, (z - CashierAmount.ZATOSHI).multiply(rate) < BigDecimal(kzt))
        }
    }

    @Test
    fun anExactAmountIsNotCalledRoundedUp() {
        val zec = CashierAmount.zecFor(BigDecimal("5000"), BigDecimal("250000"))!!
        assertEquals(0, BigDecimal("0.02").compareTo(zec))
        assertFalse(CashierAmount.roundedUp(BigDecimal("5000"), BigDecimal("250000"), zec))
    }

    @Test
    fun anAmountWorthLessThanOneZatoshiIsRefusedNotRoundedUpToOne() {
        // one zatoshi is worth 0.1 ₸ at this rate
        val rate = BigDecimal("10000000")
        assertNull(CashierAmount.zecFor(BigDecimal("0.01"), rate))
        assertNull(CashierAmount.zecFor(BigDecimal("0.09"), rate))
        assertEquals(CashierAmount.ZATOSHI, CashierAmount.zecFor(BigDecimal("0.1"), rate))
        assertEquals(CashierAmount.Check.TooSmall, CashierAmount.check("0.09", rate))
        assertEquals(CashierAmount.Check.Ok, CashierAmount.check("0.1", rate))
    }

    @Test
    fun zeroOrAnAmountThatCannotBeReadIsInvalidAndEmptyIsNothing() {
        val rate = BigDecimal("250000")
        for (text in listOf("0", "0.00", "0,0", "-5", "1.001", "abc", "100000000.01")) {
            assertEquals(text, CashierAmount.Check.Invalid, CashierAmount.check(text, rate))
            assertEquals(text, CashierAmount.Check.Invalid, CashierAmount.check(text, null))
        }
        assertEquals(CashierAmount.Check.Empty, CashierAmount.check("", rate))
        assertEquals(CashierAmount.Check.Empty, CashierAmount.check("  ", rate))
        assertEquals(CashierAmount.Check.Ok, CashierAmount.check("1500", null))
        assertNull(CashierLedger(shop = "dukeni-almaty").issue(BigDecimal.ZERO, rate, "7KQ2M9XD", 1, 100))
    }

    @Test
    fun thePreviewTellsTheTotalItsZecAndWhetherItWasRoundedUp() {
        val rate = BigDecimal("243517.89")
        val tipped = CashierAmount.preview("1500", 10, rate)
        assertEquals(0, BigDecimal("1650").compareTo(tipped.totalKzt))
        assertEquals(CashierAmount.zecFor(BigDecimal("1650"), rate), tipped.zec)
        assertTrue(tipped.roundedUp)
        assertEquals(CashierAmount.Check.Ok, tipped.check)
        val exact = CashierAmount.preview("5000", 0, BigDecimal("250000"))
        assertFalse(exact.roundedUp)
        assertNull(exact.tipKzt)
        // a total past the largest invoice is not issued, with or without a rate
        assertEquals(CashierAmount.Check.Invalid, CashierAmount.preview("100000000", 5, rate).check)
        assertEquals(CashierAmount.Check.Invalid, CashierAmount.preview("100000000", 5, null).check)
        assertEquals(CashierAmount.Check.TooSmall, CashierAmount.preview("0.05", 0, BigDecimal("10000000")).check)
        assertNull(CashierAmount.preview("1500", 5, null).zec)
    }

    @Test
    fun belowTheShopsMinimumIsSaidBeforeTooSmallAndAnEmptyFieldIsJustEmpty() {
        // worth less than a zatoshi and under the minimum: the cashier is told the minimum, the rule they set
        val dear = BigDecimal("10000000")
        assertEquals(CashierAmount.Check.BelowMinimum, CashierAmount.preview("0.05", 0, dear, BigDecimal("100")).check)
        // nothing typed: no amount, no ZEC, and no complaint about the minimum
        val empty = CashierAmount.preview("", 10, dear, BigDecimal("100"))
        assertEquals(CashierAmount.Check.Empty, empty.check)
        assertNull(empty.totalKzt)
        assertNull(empty.zec)
    }
}
