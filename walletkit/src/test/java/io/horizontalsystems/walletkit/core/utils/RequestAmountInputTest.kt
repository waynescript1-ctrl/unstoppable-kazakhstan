package io.horizontalsystems.walletkit.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class RequestAmountInputTest {
    private fun zec(text: String) = RequestAmountInput.accept(text, maxDecimals = 8)

    @Test
    fun emptyStaysEmpty() {
        assertEquals("", zec(""))
        assertEquals("", zec("  "))
    }

    @Test
    fun digitsAndOneSeparator() {
        assertEquals("1", zec("1"))
        assertEquals("12.", zec("12."))
        assertEquals("12.5", zec("12.5"))
        assertEquals("0.05", zec("0.05"))
    }

    @Test
    fun commaIsReadAsADot() {
        assertEquals("1.25", zec("1,25"))
        assertEquals("0.", zec(","))
    }

    @Test
    fun leadingSeparatorGetsAZero() {
        assertEquals("0.5", zec(".5"))
        assertEquals("0.", zec("."))
    }

    @Test
    fun leadingZerosCollapse() {
        assertEquals("0", zec("0"))
        assertEquals("0", zec("00"))
        assertEquals("5", zec("05"))
        assertEquals("0.0", zec("00.0"))
    }

    @Test
    fun aSecondSeparatorIsRefused() {
        assertNull(zec("1.2.3"))
        assertNull(zec("1.2,3"))
        assertNull(zec("1,,"))
    }

    @Test
    fun anythingButDigitsIsRefused() {
        listOf("-1", "+1", "1e5", "1 000", "abc", "1_000", "0x10", "١٢", "１２", "NaN", "∞").forEach {
            assertNull(it, zec(it))
        }
    }

    @Test
    fun atMostEightDecimalsForZcash() {
        assertEquals("0.00000001", zec("0.00000001"))
        assertNull(zec("0.000000001"))
        assertEquals("1.12345678", zec("1,12345678"))
    }

    @Test
    fun otherCoinsKeepTheirOwnPrecision() {
        assertEquals("0.000000000000000001", RequestAmountInput.accept("0.000000000000000001", maxDecimals = 18))
        assertEquals("0.123456789012", RequestAmountInput.accept("0.123456789012", maxDecimals = null))
    }

    @Test
    fun everyAcceptedTextIsANumberOrEmpty() {
        listOf("1", "12.", ".5", "0,25", "007", "0.00000001", ",").forEach {
            val shown = zec(it)!!
            BigDecimal(if (shown.endsWith(".")) shown + "0" else shown)
            assertEquals(shown, zec(shown))
        }
    }

    @Test
    fun acceptedAmountsPassTheRequestRules() {
        listOf("21000000", "0.00000001", "1.5").forEach {
            assertEquals(true, ZcashRequestUri.isValidAmountText(zec(it)!!))
        }
    }
}
