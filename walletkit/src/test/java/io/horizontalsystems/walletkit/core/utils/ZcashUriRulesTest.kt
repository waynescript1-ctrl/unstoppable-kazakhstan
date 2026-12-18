package io.horizontalsystems.walletkit.core.utils

import io.horizontalsystems.walletkit.entities.AddressUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ZcashUriRulesTest {
    private val parser = AddressUriParser(null, null)
    private val sapling = "zcash:zs1z7rejlpsa98s2rrrfkwmaxu53e4ue0ulcrw0h4x5g8jl04tak0d3mm47vdtahatqrlkngh9sly"

    @Test
    fun duplicateKeyWrittenWithPercentEncoding_isRejected() {
        assertEquals(AddressUriResult.WrongUri, parser.parse("$sapling?amount=1&%61mount=2"))
    }

    @Test
    fun reqParameter_isRejected() {
        assertEquals(AddressUriResult.WrongUri, parser.parse("$sapling?amount=1&req-foo=bar"))
    }

    @Test
    fun paddedMemo_isRejected() {
        assertEquals(AddressUriResult.WrongUri, parser.parse("$sapling?memo=YQ=="))
    }

    @Test
    fun unpaddedMemo_isDecoded() {
        val result = parser.parse("$sapling?memo=YQ") as AddressUriResult.Uri
        assertEquals("a", result.addressUri.parameters[AddressUri.Field.Memo])
    }

    @Test
    fun memoOnEveryTransparentForm_isRejected() {
        for (t in listOf("t1Hsc1LR8yKnbbe3twRp88p6vFfC5t7DLbs", "t3Vz22vK5z2LcKEdg16Yv4FFneEL1zg9ojd", "tex1s2rt77ggv6q989lr49rkgzmh5slsksa9khdgte", "tmEZhbWHTpdKMw5it8YDspUXSMGQyFwovpU")) {
            assertEquals(t, AddressUriResult.WrongUri, parser.parse("zcash:$t?memo=YQ"))
        }
    }

    @Test
    fun isTransparent_knowsShieldedPrefixes() {
        assertTrue(ZcashRequestUri.isTransparent("t1abc"))
        assertTrue(ZcashRequestUri.isTransparent("tex1abc"))
        assertFalse(ZcashRequestUri.isTransparent("zs1abc"))
        assertFalse(ZcashRequestUri.isTransparent("u1abc"))
        assertFalse(ZcashRequestUri.isTransparent("tabc"))
    }

    // percent-decoding is for zcash only; other schemes keep values as written
    @Test
    fun otherSchemes_valuesAreNotPercentDecoded() {
        val result = parser.parse("bitcoin:bc1qndm0dw0clq4ucr3gnrvpjdculf9xqje3g53gc7?label=a%20b") as AddressUriResult.Uri
        assertEquals("a%20b", result.addressUri.parameters[AddressUri.Field.Label])
    }

    @Test
    fun zcashLabel_isPercentDecoded() {
        val result = parser.parse("$sapling?label=a%20b") as AddressUriResult.Uri
        assertEquals("a b", result.addressUri.parameters[AddressUri.Field.Label])
    }

    @Test
    fun buildRejectsAmountAboveSupply() {
        assertEquals(
            ZcashRequestUri.Result.InvalidAmount,
            ZcashRequestUri.build("zs1abc", BigDecimal("21000000.00000001"), null, null)
        )
        assertTrue(ZcashRequestUri.build("zs1abc", BigDecimal("21000000"), null, null) is ZcashRequestUri.Result.Success)
    }

    @Test
    fun validAmount_rules() {
        assertTrue(ZcashRequestUri.isValidAmount(BigDecimal("0.12345678")))
        assertFalse(ZcashRequestUri.isValidAmount(BigDecimal("0.123456789")))
        assertFalse(ZcashRequestUri.isValidAmount(BigDecimal("-1")))
    }
}
