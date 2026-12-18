package io.horizontalsystems.walletkit.core.utils

import io.horizontalsystems.walletkit.entities.AddressUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

// ZIP 321: a request with the same parameter twice is invalid and must be rejected.
class ZcashUriDuplicateParamsTest {
    private val parser = AddressUriParser(null, null)
    private val zcash = "zcash:t1Hsc1LR8yKnbbe3twRp88p6vFfC5t7DLbs"

    @Test
    fun duplicateAmount_isRejected() {
        assertEquals(AddressUriResult.WrongUri, parser.parse("$zcash?amount=1&amount=100"))
    }

    @Test
    fun duplicateLabel_isRejected() {
        assertEquals(AddressUriResult.WrongUri, parser.parse("$zcash?label=a&amount=1&label=b"))
    }

    // One of the invalid examples listed in ZIP 321 itself.
    @Test
    fun zip321DuplicateAmountExample_isRejected() {
        assertEquals(
            AddressUriResult.WrongUri,
            parser.parse("zcash:?amount=1.234&amount=2.345&address=tmEZhbWHTpdKMw5it8YDspUXSMGQyFwovpU")
        )
    }

    @Test
    fun distinctParameters_areKept() {
        val result = parser.parse("$zcash?amount=1&label=shop&message=thanks")
        assertTrue(result is AddressUriResult.Uri)
        assertEquals(
            AddressUri.Amount.Decimals(BigDecimal("1")),
            (result as AddressUriResult.Uri).addressUri.amount
        )
    }

    @Test
    fun otherSchemes_keepTheirRules() {
        val result = parser.parse("bitcoin:bc1qndm0dw0clq4ucr3gnrvpjdculf9xqje3g53gc7?amount=1&amount=2")
        assertTrue(result is AddressUriResult.Uri)
    }
}
