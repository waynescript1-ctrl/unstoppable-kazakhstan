package io.horizontalsystems.walletkit.core.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Set Amount dialog of a zcash request may only confirm an amount the link can carry:
 * otherwise [ZcashRequestUri.build] fails and the QR silently falls back to the plain address
 * while the screen still lists the amount, memo and label.
 */
class ZcashRequestAmountTest {

    @Test
    fun emptyOrZeroMeansNoAmount() {
        assertTrue(ZcashRequestUri.isRequestAmountText(""))
        assertTrue(ZcashRequestUri.isRequestAmountText("0"))
        assertTrue(ZcashRequestUri.isRequestAmountText("0."))
    }

    @Test
    fun ordinaryAmounts() {
        assertTrue(ZcashRequestUri.isRequestAmountText("0.05"))
        assertTrue(ZcashRequestUri.isRequestAmountText("0.00000001"))
        assertTrue(ZcashRequestUri.isRequestAmountText("21000000"))
    }

    @Test
    fun aboveTheSupplyCapCannotBeRequested() {
        assertFalse(ZcashRequestUri.isRequestAmountText("21000000.00000001"))
        assertFalse(ZcashRequestUri.isRequestAmountText("30000000"))
    }

    @Test
    fun everyAcceptedAmountBuildsALink() {
        val address = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
        listOf("0.05", "1", "21000000", "0.12345678").forEach { text ->
            assertTrue(ZcashRequestUri.isRequestAmountText(text))
            assertTrue(ZcashRequestUri.build(address, text.toBigDecimal(), "memo", null) is ZcashRequestUri.Result.Success)
        }
    }

    @Test
    fun textThatIsNotANumberIsRefused() {
        assertFalse(ZcashRequestUri.isRequestAmountText("."))
        assertFalse(ZcashRequestUri.isRequestAmountText("abc"))
    }
}
