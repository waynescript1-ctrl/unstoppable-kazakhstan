package io.horizontalsystems.walletkit.core.utils

import io.horizontalsystems.walletkit.entities.AddressUri
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

/**
 * A `&` or `=` written percent-encoded inside a value is part of that value. Upstream split the
 * query after decoding it, so `message=Thanks%26amount%3D100` became a second `amount` parameter
 * that replaced the amount the link showed.
 */
class UriEncodedSeparatorTest {
    private val parser = AddressUriParser(null, null)
    private val sapling = "zs1z7rejlpsa98s2rrrfkwmaxu53e4ue0ulcrw0h4x5g8jl04tak0d3mm47vdtahatqrlkngh9sly"

    private fun parse(uri: String): AddressUri = (parser.parse(uri) as AddressUriResult.Uri).addressUri

    @Test
    fun zcash_encodedAmountInMessage_doesNotReplaceAmount() {
        val uri = parse("zcash:$sapling?amount=1&message=Thanks%26amount%3D100")

        assertEquals(AddressUri.Amount.Decimals(BigDecimal("1")), uri.amount)
        assertEquals("Thanks&amount=100", uri.message)
    }

    @Test
    fun bitcoin_encodedAmountInLabel_doesNotReplaceAmount() {
        val uri = parse("bitcoin:bc1qndm0dw0clq4ucr3gnrvpjdculf9xqje3g53gc7?amount=1&label=Shop%26amount%3D100")

        assertEquals(AddressUri.Amount.Decimals(BigDecimal("1")), uri.amount)
    }
}
