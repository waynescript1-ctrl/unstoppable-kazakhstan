package io.horizontalsystems.walletkit.core.utils

import io.horizontalsystems.walletkit.entities.AddressUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

// ZIP 321: amount = 1*DIGIT [ "." 1*8DIGIT ], at most 21 000 000 ZEC; an invalid amount
// makes the whole URI invalid.
class ZcashUriAmountTest {
    private val parser = AddressUriParser(null, null)
    private val zcash = "zcash:t1Hsc1LR8yKnbbe3twRp88p6vFfC5t7DLbs"

    private fun amount(uri: String): AddressUri.Amount? {
        val result = parser.parse(uri)
        assertTrue("$uri should parse", result is AddressUriResult.Uri)
        return (result as AddressUriResult.Uri).addressUri.amount
    }

    private fun assertRejected(uri: String) {
        assertEquals("$uri should be rejected", AddressUriResult.WrongUri, parser.parse(uri))
    }

    @Test
    fun eightDecimals_isKept() {
        assertEquals(AddressUri.Amount.Decimals(BigDecimal("0.12345678")), amount("$zcash?amount=0.12345678"))
    }

    @Test
    fun wholeAmount_isKept() {
        assertEquals(AddressUri.Amount.Decimals(BigDecimal("1")), amount("$zcash?amount=1"))
    }

    @Test
    fun fullSupply_isKept() {
        assertEquals(AddressUri.Amount.Decimals(BigDecimal("21000000")), amount("$zcash?amount=21000000"))
    }

    @Test
    fun nineDecimals_isRejected() {
        assertRejected("$zcash?amount=0.123456789")
    }

    @Test
    fun exponent_isRejected() {
        assertRejected("$zcash?amount=1e3")
    }

    @Test
    fun signOrBareDot_isRejected() {
        assertRejected("$zcash?amount=+1")
        assertRejected("$zcash?amount=.5")
        assertRejected("$zcash?amount=5.")
    }

    // BigDecimal reads any Unicode digit, so Arabic-Indic "١" would otherwise become 1 ZEC.
    @Test
    fun nonAsciiDigitsOrEmpty_isRejected() {
        assertRejected("$zcash?amount=١")
        assertRejected("$zcash?amount=")
        assertRejected("$zcash?amount=1,5")
    }

    @Test
    fun aboveSupply_isRejected() {
        assertRejected("$zcash?amount=21000000.00000001")
    }

    @Test
    fun otherSchemes_keepTheirRules() {
        val result = parser.parse("bitcoin:bc1qndm0dw0clq4ucr3gnrvpjdculf9xqje3g53gc7?amount=0.123456789")
        assertTrue(result is AddressUriResult.Uri)
    }

    @Test
    fun zeroAmount_isKept() {
        // ZIP 321 allows a zero amount: the grammar is 1*DIGIT [ "." 1*8DIGIT ], not negative
        assertEquals(AddressUri.Amount.Decimals(BigDecimal("0")), amount("$zcash?amount=0"))
        assertTrue(ZcashRequestUri.isValidAmount(BigDecimal.ZERO))
    }
}
