package io.horizontalsystems.walletkit.core.utils

import io.horizontalsystems.walletkit.entities.AddressUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Base64

// Vectors from ZIP-321 (https://zips.z.cash/zip-0321) where possible
class ZcashPaymentUriTest {
    private val parser = AddressUriParser(null, null)
    private val sapling = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
    private val transparent = "tmEZhbWHTpdKMw5it8YDspUXSMGQyFwovpU"

    private fun parse(uri: String): AddressUri {
        val result = parser.parse(uri)
        assertTrue("$uri should parse", result is AddressUriResult.Uri)
        return (result as AddressUriResult.Uri).addressUri
    }

    private fun assertRejected(uri: String) {
        assertTrue("$uri should be rejected", parser.parse(uri) is AddressUriResult.WrongUri)
    }

    private fun encode(bytes: ByteArray) = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    @Test
    fun specExample_memoLabelMessage() {
        val uri = parse("zcash:$sapling?amount=1&memo=VGhpcyBpcyBhIHNpbXBsZSBtZW1vLg&message=Thank%20you%20for%20your%20purchase")

        assertEquals(sapling, uri.address)
        assertEquals(AddressUri.Amount.Decimals(BigDecimal("1")), uri.amount)
        assertEquals("This is a simple memo.", uri.memo)
        assertEquals("Thank you for your purchase", uri.message)
    }

    @Test
    fun specExample_unicodeMemo() {
        val uri = parse("zcash:$sapling?memo=VGhpcyBpcyBhIHVuaWNvZGUgbWVtbyDinKjwn6aE8J-PhvCfjok")

        assertEquals("This is a unicode memo ✨🦄🏆🎉", uri.memo)
    }

    @Test
    fun donationReferenceMemo() {
        val uri = parse("zcash:$sapling?amount=0.01&memo=QVExfGJhc3BhbmEtYWxtYXR5fFFNRzRLOFlIfGZvciB0aGUgc2hlbHRlcg&label=Ashyq%20Qor")

        assertEquals("AQ1|baspana-almaty|QMG4K8YH|for the shelter", uri.memo)
        assertEquals("Ashyq Qor", uri.label)
    }

    // README "Part of a pipeline": the Ashyq Qor fund's AI brief is paid by a ZIP-321 link whose
    // memo starts with `AQ1 BRF`; the wallet passes that memo through byte for byte
    @Test
    fun fundBriefPaymentLink_keepsItsMemoWhole() {
        val memo = "AQ1 BRF baspana-almaty Q7M4K2PD | brief 2026-12-19, ₸ ок"
        val uri = parse("zcash:$sapling?amount=0.001&memo=${encode(memo.toByteArray(Charsets.UTF_8))}&label=Ashyq%20Qor%20brief")

        assertEquals(sapling, uri.address)
        assertEquals(AddressUri.Amount.Decimals(BigDecimal("0.001")), uri.amount)
        assertEquals(memo, uri.memo)
        assertEquals("Ashyq Qor brief", uri.label)
    }

    @Test
    fun memoWithBidiOverrideOrHiddenCharacters_isRejected() {
        listOf("\u202E", "\u202A", "\u202D", "\u2066", "\u2067", "\u2068", "\u2069", "\u200B", "\u2060", "\uFEFF").forEach { control ->
            // "pay 1" that would show as "1 yap", or a code with a hidden character in it
            assertRejected("zcash:$sapling?amount=1&memo=${encode("AQ1|baspana-almaty|QMG4${control}K8YH|pay 1".toByteArray(Charsets.UTF_8))}")
        }
    }

    @Test
    fun memoWithTagCharactersFillersSeparatorsOrInvisibleOperators_isRejected() {
        val hidden = listOf(
            "\uDB40\uDC41\uDB40\uDC51", // tag characters U+E0041, U+E0051: invisible ASCII copies
            "\u2061", "\u2062", "\u2063", "\u2064", "\u180E", "\u3164", "\u115F", "\uFFA0",
            "\u2028", "\u2029", "\u00AD",
        )
        hidden.forEach { control ->
            assertRejected("zcash:$sapling?amount=1&memo=${encode("AQ1|baspana-almaty|QMG4${control}K8YH|pay 1".toByteArray(Charsets.UTF_8))}")
            assertTrue(control, AddressUriParser.hasHiddenControl("tea$control"))
        }
        // a character outside the 16-bit range that is no format character is plain text
        assertEquals(false, AddressUriParser.hasHiddenControl("chai \uD83C\uDF75 \u061Cسلام"))
    }

    @Test
    fun memoWithPersianJoinersOrEmojiSequences_isKept() {
        // U+200C in a Persian word, U+200D in an emoji family, U+200F in right-to-left text
        val memo = "صورت\u200Cحساب 👨\u200D👩\u200D👧 \u200Fسلام"
        assertEquals(memo, parse("zcash:$sapling?memo=${encode(memo.toByteArray(Charsets.UTF_8))}").memo)
    }

    @Test
    fun addressInQuery_isUsed() {
        val uri = parse("zcash:?address=$sapling&amount=0.5")

        assertEquals(sapling, uri.address)
        assertEquals(AddressUri.Amount.Decimals(BigDecimal("0.5")), uri.amount)
    }

    @Test
    fun noMemo_givesNull() {
        assertNull(parse("zcash:$sapling?amount=1").memo)
    }

    @Test
    fun memoOfMaxSize_isKept() {
        val text = "a".repeat(512)
        assertEquals(text, parse("zcash:$sapling?memo=${encode(text.toByteArray())}").memo)
    }

    @Test
    fun memoOverMaxSize_isRejected() {
        assertRejected("zcash:$sapling?memo=${encode("a".repeat(513).toByteArray())}")
    }

    @Test
    fun paddedOrStandardBase64Memo_isRejected() {
        assertRejected("zcash:$sapling?memo=YQ==")
        assertRejected("zcash:$sapling?memo=${encode(byteArrayOf(-5, -1)).replace('-', '+').replace('_', '/')}")
    }

    @Test
    fun malformedBase64Memo_isRejected() {
        assertRejected("zcash:$sapling?memo=Y")
    }

    @Test
    fun nonUtf8Memo_isRejected() {
        assertRejected("zcash:$sapling?memo=${encode(byteArrayOf(0xFF.toByte(), 0xFE.toByte()))}")
    }

    @Test
    fun memoToTransparentAddress_isRejected() {
        assertRejected("zcash:$transparent?amount=1&memo=VGhpcyBpcyBhIHNpbXBsZSBtZW1vLg")
    }

    @Test
    fun unknownRequiredParameter_isRejected() {
        assertRejected("zcash:$sapling?amount=1&req-futureparam=1")
    }

    @Test
    fun unknownOptionalParameter_isIgnored() {
        assertEquals(sapling, parse("zcash:$sapling?amount=1&futureparam=1").address)
    }

    @Test
    fun multiplePayments_areRejected() {
        assertRejected("zcash:?address=$transparent&amount=123.456&address.1=$sapling&amount.1=0.789&memo.1=VGhpcyBpcyBhIHVuaWNvZGUgbWVtbyDinKjwn6aE8J-PhvCfjok")
    }

    @Test
    fun addressInPathAndQuery_isRejected() {
        assertRejected("zcash:$sapling?address=$sapling")
    }

    @Test
    fun otherSchemes_doNotReadMemo() {
        assertNull(parse("bitcoin:bc1qndm0dw0clq4ucr3gnrvpjdculf9xqje3g53gc7?memo=VGhpcyBpcyBhIHNpbXBsZSBtZW1vLg").memo)
        assertTrue(parse("bitcoin:bc1qndm0dw0clq4ucr3gnrvpjdculf9xqje3g53gc7?req-futureparam=1").address.isNotEmpty())
    }
}
