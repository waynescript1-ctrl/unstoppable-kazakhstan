package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * The smallest order: 0 ₸ and an amount worth less than one zatoshi at the rate are refused with
 * the reason the line under the amount gives (*Enter an amount from 0.01…*, *Too small: worth
 * less than 1 zatoshi*), and never issued, typed or tapped as a product. An amount worth exactly
 * one zatoshi, 0.00000001 ZEC, is the smallest invoice and is issued with a link.
 */
class CashierSmallestOrderTest {
    // at this rate one tiyn (0.01 ₸) is exactly one zatoshi; at twice it, half a zatoshi
    private val oneZatoshiRate = BigDecimal("1000000")
    private val halfZatoshiRate = BigDecimal("2000000")
    private val ledger = CashierLedger(shop = "dukeni-almaty")

    private fun issue(kzt: String, rate: BigDecimal) = ledger.issue(BigDecimal(kzt), rate, "7KQ2M9XD", NOW, HEIGHT)

    @Test
    fun zeroTengeIsRefusedAsNoAmountAndNeverIssued() {
        for (typed in listOf("0", "0.00", "0,0", "-0.01")) {
            assertEquals(typed, CashierAmount.Check.Invalid, CashierAmount.check(typed, oneZatoshiRate))
            assertEquals(typed, CashierAmount.Check.Invalid, CashierAmount.preview(typed, 0, oneZatoshiRate).check)
        }
        assertNull(issue("0", oneZatoshiRate))
        assertNull(issue("-0.01", oneZatoshiRate))
        assertNull(CashierAmount.zecFor(BigDecimal.ZERO, oneZatoshiRate))
    }

    @Test
    fun anAmountWorthLessThanOneZatoshiIsTooSmallAndNeverIssued() {
        assertEquals(CashierAmount.Check.TooSmall, CashierAmount.check("0.01", halfZatoshiRate))
        assertEquals(CashierAmount.Check.TooSmall, CashierAmount.preview("0.01", 0, halfZatoshiRate).check)
        assertNull(CashierAmount.zecFor(BigDecimal("0.01"), halfZatoshiRate))
        assertNull(issue("0.01", halfZatoshiRate))
        // nor as a product: it cannot be tapped
        assertFalse(CashierAmount.sellable(BigDecimal("0.01"), 0, null, halfZatoshiRate))
    }

    @Test
    fun exactlyOneZatoshiIsTheSmallestInvoiceAndIsIssuedWithItsLink() {
        assertEquals(CashierAmount.Check.Ok, CashierAmount.check("0.01", oneZatoshiRate))
        assertTrue(CashierAmount.sellable(BigDecimal("0.01"), 0, null, oneZatoshiRate))
        val (_, order) = issue("0.01", oneZatoshiRate)!!
        assertEquals(0, CashierAmount.ZATOSHI.compareTo(order.amountZec))
        assertNotNull(CashierInvoice.shown(ADDRESS, order).uri)
        // two tiyn at the half-zatoshi rate is one zatoshi again
        assertEquals(0, CashierAmount.ZATOSHI.compareTo(issue("0.02", halfZatoshiRate)!!.second.amountZec))
    }

    @Test
    fun theShopsMinimumRefusesBelowItWithItsOwnReason() {
        val shop = ledger.withMinimum("100")!!
        assertEquals(CashierAmount.Check.BelowMinimum, CashierAmount.preview("99.99", 0, oneZatoshiRate, shop.minKzt).check)
        assertNull(shop.issue(BigDecimal("99.99"), oneZatoshiRate, "7KQ2M9XD", NOW, HEIGHT))
        assertNotNull(shop.issue(BigDecimal("100"), oneZatoshiRate, "7KQ2M9XD", NOW, HEIGHT))
    }

    private companion object {
        const val NOW = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        const val ADDRESS = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
    }
}
