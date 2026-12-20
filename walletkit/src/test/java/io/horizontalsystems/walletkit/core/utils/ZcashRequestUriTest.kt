package io.horizontalsystems.walletkit.core.utils

import io.horizontalsystems.walletkit.entities.AddressUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class ZcashRequestUriTest {
    private val parser = AddressUriParser(null, null)
    private val sapling = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
    private val transparent = "tmEZhbWHTpdKMw5it8YDspUXSMGQyFwovpU"

    private fun build(amount: String? = null, memo: String? = null, label: String? = null, address: String = sapling) =
        ZcashRequestUri.build(address, amount?.let(::BigDecimal), memo, label)

    private fun uri(result: ZcashRequestUri.Result) = (result as ZcashRequestUri.Result.Success).uri

    private fun parse(uri: String): AddressUri {
        val result = parser.parse(uri)
        assertTrue("$uri should parse", result is AddressUriResult.Uri)
        return (result as AddressUriResult.Uri).addressUri
    }

    @Test
    fun amountOnly() {
        val uri = uri(build(amount = "0.0500"))
        assertEquals("zcash:$sapling?amount=0.05", uri)
        assertEquals(AddressUri.Amount.Decimals(BigDecimal("0.05")), parse(uri).amount)
    }

    @Test
    fun amountIsPlainDecimalWithUpTo8Places() {
        assertEquals("zcash:$sapling?amount=0.00000001", uri(build(amount = "0.00000001")))
        assertEquals("zcash:$sapling?amount=100", uri(build(amount = "1E+2")))
        assertTrue(build(amount = "0.000000001") is ZcashRequestUri.Result.InvalidAmount)
    }

    @Test
    fun nothingSetGivesPlainAddress() {
        assertEquals(sapling, uri(build()))
        assertEquals(sapling, uri(build(amount = "0")))
    }

    @Test
    fun memoOnly_matchesSpecVector() {
        val uri = uri(build(memo = "This is a simple memo."))
        assertEquals("zcash:$sapling?memo=VGhpcyBpcyBhIHNpbXBsZSBtZW1vLg", uri)
        assertEquals("This is a simple memo.", parse(uri).memo)
    }

    @Test
    fun memoWithNonAscii_roundTrips() {
        val memo = "Привет, ашық қор ✨🦄"
        val uri = uri(build(amount = "1.5", memo = memo, label = "Ашық қор"))
        assertFalse(uri.contains("="  + "=="))
        val parsed = parse(uri)
        assertEquals(memo, parsed.memo)
        assertEquals("Ашық қор", parsed.label)
        assertEquals(AddressUri.Amount.Decimals(BigDecimal("1.5")), parsed.amount)
        assertEquals(sapling, parsed.address)
    }

    @Test
    fun memoOf512BytesAccepted() {
        val memo = "a".repeat(512)
        val parsed = parse(uri(build(memo = memo)))
        assertEquals(memo, parsed.memo)
        // 256 two-byte characters are also exactly 512 bytes
        val cyrillic = "я".repeat(256)
        assertEquals(512, ZcashRequestUri.memoBytes(cyrillic))
        assertEquals(cyrillic, parse(uri(build(memo = cyrillic))).memo)
    }

    @Test
    fun memoOf513BytesRejected() {
        assertTrue(build(memo = "a".repeat(513)) is ZcashRequestUri.Result.MemoTooLong)
        assertTrue(build(memo = "я".repeat(256) + "a") is ZcashRequestUri.Result.MemoTooLong)
    }

    @Test
    fun labelIsPercentEncoded() {
        val label = "Shop & Co: 50% off=yes?"
        val uri = uri(build(label = label))
        assertEquals("zcash:$sapling?label=Shop%20%26%20Co%3A%2050%25%20off%3Dyes%3F", uri)
        assertEquals(label, parse(uri).label)
    }

    @Test
    fun memoToTransparentAddressRejected() {
        assertTrue(build(memo = "hi", address = transparent) is ZcashRequestUri.Result.MemoOnTransparentAddress)
        assertEquals("zcash:$transparent?amount=1", uri(build(amount = "1", address = transparent)))
        assertNull(parse("zcash:$transparent?amount=1").memo)
    }

    @Test
    fun aMemoToATexAddressInCapitalsIsRejectedAsInLowerCase() {
        // the all-capitals form an alphanumeric QR code carries is the same transparent address
        for (tex in listOf("tex1s2rt77ggv6q989lr49rkgzmh5slsksa9khdgte", "textest10wur2u9clts5dcpu2vc6qg93uzyj7ccangyg53")) {
            assertTrue(tex, ZcashRequestUri.isTransparent(tex.uppercase()))
            assertTrue(tex, build(memo = "hi", address = tex.uppercase()) is ZcashRequestUri.Result.MemoOnTransparentAddress)
        }
        // a shielded address in capitals is still no transparent one
        assertFalse(ZcashRequestUri.isTransparent(sapling.uppercase()))
    }

    @Test
    fun theRequestIsTheSameWhateverThePhonesLanguage() {
        // the payer's wallet reads it: no decimal comma, no other digits, no dotless i in the escapes
        fun request() = uri(build(amount = "1234.56789", memo = "Қайырымдылық #1", label = "DUKENI Iİı", address = sapling))
        val expected = request()
        val default = Locale.getDefault()
        try {
            for (language in listOf("ru", "kk", "ar", "fa", "tr")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                assertEquals(language, expected, request())
            }
        } finally {
            Locale.setDefault(default)
        }
        assertTrue(expected, expected.contains("amount=1234.56789&"))
        assertEquals("DUKENI Iİı", parse(expected).label)
    }

    @Test
    fun unreservedCharactersOfTheLabelStayAsTheyAre() {
        // RFC 3986 unreserved: ALPHA / DIGIT / "-" / "." / "_" / "~"
        assertEquals("aZ09-._~", ZcashRequestUri.percentEncode("aZ09-._~"))
        assertEquals("zcash:$sapling?label=fund~1", uri(build(label = "fund~1")))
    }
}
