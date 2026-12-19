package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * docs/CASHIER.md#amounts-and-the-rate: the edges of a tenge amount, typed or as a product's price:
 * 0.01 to 100 000 000 ₸, two decimals, `,` or `.`, ASCII digits only.
 */
class CashierAmountBoundaryTest {
    private val rate = BigDecimal("250000")

    private fun kzt(text: String) = CashierAmount.parseKzt(text)

    @Test
    fun theSmallestAndLargestAmountsAreTakenAndOneStepPastThemIsNot() {
        assertEquals(0, BigDecimal("0.01").compareTo(kzt("0.01")))
        assertEquals(0, BigDecimal("0.01").compareTo(kzt("0,01")))
        assertNull(kzt("0.009"))
        assertEquals(0, CashierAmount.MAX_KZT.compareTo(kzt("100000000")))
        assertEquals(0, CashierAmount.MAX_KZT.compareTo(kzt("100000000.00")))
        assertNull(kzt("100000000.01"))
        // nine digits above the limit, ten digits, a billion written as a power
        assertNull(kzt("999999999"))
        assertNull(kzt("1000000000"))
        assertNull(kzt("1e9"))
    }

    @Test
    fun noSignAndNoZeroWhateverItsSpelling() {
        listOf("-0", "-0.0", "+5", "\u22125", "0", "0.00", "0,0", "00").forEach { assertNull(it, kzt(it)) }
    }

    @Test
    fun aCommaAndAPointAreTheSameDecimalSeparator() {
        // the kk and ru keyboards give a comma, the en one a point
        assertEquals(kzt("1.5"), kzt("1,5"))
        assertEquals(0, BigDecimal("1.5").compareTo(kzt("1,5")))
        assertEquals(0, BigDecimal("1500.5").compareTo(kzt("1 500,50")))
        // a separator with nothing after it is dropped; one with nothing before it is refused
        assertEquals(0, BigDecimal("5").compareTo(kzt("5,")))
        assertNull(kzt(",5"))
        assertNull(kzt(".5"))
        // a comma as thousands separator would be three decimals: refused, never read as 1.000
        assertNull(kzt("1,500"))
    }

    @Test
    fun onlyAsciiDigitsAndOnlyTheSpacesNumbersAreGroupedWith() {
        // Arabic-Indic, Persian and Devanagari digits, the Arabic decimal separator: refused, not read
        listOf("١٢٣", "۱۵۰۰", "१५००", "1٫5").forEach { assertNull(it, kzt(it)) }
        // the plain, no-break and narrow no-break spaces group thousands; a thin space or a tab does not
        assertEquals(0, BigDecimal("1500").compareTo(kzt("1 500")))
        assertEquals(0, BigDecimal("1500").compareTo(kzt("1\u00A0500")))
        assertEquals(0, BigDecimal("1500").compareTo(kzt("1\u202F500")))
        assertNull(kzt("1\u2009500"))
        assertNull(kzt("\t5"))
        assertNull(kzt("5\n"))
        // leading zeros count toward the nine digits but do not change the amount
        assertEquals(0, BigDecimal("1500").compareTo(kzt("001500")))
    }

    @Test
    fun aProductTakesThePricesATypedAmountTakes() {
        assertNotNull(CashierProducts.add(emptyList(), "Шай", "0.01"))
        assertNotNull(CashierProducts.add(emptyList(), "Шай", "100 000 000"))
        assertNotNull(CashierProducts.add(emptyList(), "Шай", "1,5"))
        listOf("0.009", "100000000.01", "-1", "١٢٣", "1e3").forEach { assertNull(it, CashierProducts.add(emptyList(), "Шай", it)) }
    }

    @Test
    fun aProductWorthLessThanOneZatoshiCannotBeTappedAsATypedAmountCannotBeIssued() {
        // at 2 000 000 ₸ a ZEC one zatoshi is 0.02 ₸: 0.01 ₸ is too small, typed or tapped
        val dear = BigDecimal("2000000")
        assertEquals(CashierAmount.Check.TooSmall, CashierAmount.preview("0.01", 0, dear).check)
        assertFalse(CashierAmount.sellable(BigDecimal("0.01"), 0, null, dear))
        // a 5 % tip on 0.01 ₸ rounds to nothing, so the total stays too small
        assertFalse(CashierAmount.sellable(BigDecimal("0.01"), 5, null, dear))
        assertEquals(CashierAmount.Check.Ok, CashierAmount.preview("0.02", 0, dear).check)
        assertTrue(CashierAmount.sellable(BigDecimal("0.02"), 0, null, dear))
        // without a rate the screen sells nothing anyway; the price alone decides here
        assertTrue(CashierAmount.sellable(BigDecimal("0.01"), 0, null))
    }

    @Test
    fun theLargestPriceCannotTakeATip() {
        assertTrue(CashierAmount.sellable(CashierAmount.MAX_KZT, 0, null))
        assertFalse(CashierAmount.sellable(CashierAmount.MAX_KZT, 5, null))
        assertFalse(CashierAmount.sellable(CashierAmount.MAX_KZT, 10, null))
        assertEquals(CashierAmount.Check.Ok, CashierAmount.preview("100000000", 0, rate).check)
        assertEquals(CashierAmount.Check.Invalid, CashierAmount.preview("100000000", 5, rate).check)
    }
}
