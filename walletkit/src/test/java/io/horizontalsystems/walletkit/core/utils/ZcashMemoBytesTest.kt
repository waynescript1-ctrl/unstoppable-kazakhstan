package io.horizontalsystems.walletkit.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The 512-byte memo limit of a Zcash payment request counts UTF-8 bytes, not characters: the
 * Receive screen's counter and the request builder both use [ZcashRequestUri.memoBytes].
 */
class ZcashMemoBytesTest {
    private val sapling = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
    private val kazakhLetters = "әғқңөұүһіӘҒҚҢӨҰҮҺІ"

    private fun build(memo: String) = ZcashRequestUri.build(sapling, null, memo, null)

    @Test
    fun everyKazakhLetterIsTwoBytes() {
        kazakhLetters.forEach { letter ->
            assertEquals("$letter", 2, ZcashRequestUri.memoBytes(letter.toString()))
        }
        assertEquals(kazakhLetters.length * 2, ZcashRequestUri.memoBytes(kazakhLetters))
    }

    @Test
    fun asciiIsOneByteAndCyrillicTwo() {
        assertEquals(0, ZcashRequestUri.memoBytes(""))
        assertEquals(5, ZcashRequestUri.memoBytes("AQ1|a"))
        assertEquals(16, ZcashRequestUri.memoBytes("Ашық қор"[0].toString().repeat(8)))
        // "Ашық қор": seven two-byte letters and one space
        assertEquals(15, ZcashRequestUri.memoBytes("Ашық қор"))
    }

    @Test
    fun emojiIsFourBytesThoughTwoChars() {
        val dog = "\uD83D\uDC15"
        assertEquals(2, dog.length)
        assertEquals(4, ZcashRequestUri.memoBytes(dog))
        assertEquals(4, ZcashRequestUri.memoBytes("\uD83C\uDDF0"))
    }

    @Test
    fun emojiSequencesCountEveryCodePoint() {
        // the flag of Kazakhstan: two regional indicators
        assertEquals(8, ZcashRequestUri.memoBytes("\uD83C\uDDF0\uD83C\uDDFF"))
        // heart with variation selector: 3 + 3 bytes
        assertEquals(6, ZcashRequestUri.memoBytes("\u2764\uFE0F"))
        // family: three people joined by two zero-width joiners (4 + 3 + 4 + 3 + 4)
        assertEquals(18, ZcashRequestUri.memoBytes("\uD83D\uDC69\u200D\uD83D\uDC69\u200D\uD83D\uDC67"))
    }

    @Test
    fun kazakhMemoOfExactly512BytesIsAccepted() {
        val memo = "қ".repeat(256)
        assertEquals(256, memo.length)
        assertEquals(512, ZcashRequestUri.memoBytes(memo))
        assertTrue(build(memo) is ZcashRequestUri.Result.Success)
    }

    @Test
    fun kazakhMemoOneByteOverIsRejected() {
        assertTrue(build("қ".repeat(256) + ".") is ZcashRequestUri.Result.MemoTooLong)
        assertTrue(build("ә".repeat(255) + "ң") is ZcashRequestUri.Result.Success)
        assertTrue(build("ә".repeat(256) + "ң") is ZcashRequestUri.Result.MemoTooLong)
    }

    @Test
    fun emojiMemoOfExactly512BytesIsAccepted() {
        val memo = "\uD83D\uDC15".repeat(128)
        assertEquals(256, memo.length)
        assertEquals(512, ZcashRequestUri.memoBytes(memo))
        assertTrue(build(memo) is ZcashRequestUri.Result.Success)
        assertTrue(build(memo + "a") is ZcashRequestUri.Result.MemoTooLong)
    }

    @Test
    fun mixedMemoAtTheLimitRoundTrips() {
        // 500 ASCII bytes + 2 Kazakh letters (4) + 2 emoji (8) = 512
        val memo = "a".repeat(500) + "өү" + "\uD83D\uDC15\uD83D\uDC08"
        assertEquals(512, ZcashRequestUri.memoBytes(memo))
        val uri = (build(memo) as ZcashRequestUri.Result.Success).uri
        val parsed = AddressUriParser(null, null).parse(uri) as AddressUriResult.Uri
        assertEquals(memo, parsed.addressUri.memo)
    }
}
