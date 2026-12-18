package io.horizontalsystems.walletkit.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom

class Aq1DonationMemoTest {

    @Test
    fun donorCodeIsEightCrockfordCharacters() {
        repeat(200) {
            val code = Aq1DonationMemo.newDonorCode()
            assertEquals(8, code.length)
            assertTrue(code, code.all { it in Aq1DonationMemo.ALPHABET })
            assertTrue(Aq1DonationMemo.isDonorCode(code))
        }
    }

    @Test
    fun donorCodesUseTheWholeAlphabetAndDoNotRepeat() {
        val codes = (1..2000).map { Aq1DonationMemo.newDonorCode() }
        assertEquals(codes.size, codes.toSet().size)
        assertEquals(Aq1DonationMemo.ALPHABET.toSet(), codes.joinToString("").toSet())
    }

    @Test
    fun alphabetLeavesOutConfusableLetters() {
        assertEquals(32, Aq1DonationMemo.ALPHABET.length)
        "ILOU".forEach { assertFalse(it in Aq1DonationMemo.ALPHABET) }
    }

    @Test
    fun seededSourceGivesTheSameCode() {
        val a = SecureRandom.getInstance("SHA1PRNG").apply { setSeed(42L) }
        val b = SecureRandom.getInstance("SHA1PRNG").apply { setSeed(42L) }
        assertEquals(Aq1DonationMemo.newDonorCode(a), Aq1DonationMemo.newDonorCode(b))
    }

    @Test
    fun checkSymbolMatchesTheReferenceImplementation() {
        // core/memo.py check_symbol: 7KQ2M9XD -> F (also the FundMemo test vector)
        assertEquals('F', Aq1DonationMemo.checkSymbol("7KQ2M9XD"))
        assertEquals('0', Aq1DonationMemo.checkSymbol("00000000"))
        // 32^8 - 1 = 1099511627775, and 1099511627775 mod 37 = 15, the symbol F
        assertEquals('F', Aq1DonationMemo.checkSymbol("ZZZZZZZZ"))
        assertEquals("7KQ2-M9XD-F", Aq1DonationMemo.displayCode("7KQ2M9XD"))
    }

    @Test
    fun campaigns() {
        listOf("a", "baspana-almaty", "auyl-mektep", "2025", "a".repeat(48)).forEach {
            assertTrue(it, Aq1DonationMemo.isCampaign(it))
        }
        listOf("", "-a", "a-", "Baspana", "baspana almaty", "a".repeat(49), "қор", "a_b").forEach {
            assertFalse(it, Aq1DonationMemo.isCampaign(it))
        }
        assertEquals("baspana-almaty", Aq1DonationMemo.normalizeCampaign("  Baspana-Almaty "))
    }

    @Test
    fun buildWithAndWithoutNote() {
        assertEquals("AQ1|baspana-almaty|7KQ2M9XD", Aq1DonationMemo.build("baspana-almaty", "7KQ2M9XD"))
        assertEquals("AQ1|baspana-almaty|7KQ2M9XD", Aq1DonationMemo.build("baspana-almaty", "7KQ2M9XD", "   "))
        assertEquals(
            "AQ1|baspana-almaty|7KQ2M9XD|мысықтарға сәлем",
            Aq1DonationMemo.build("baspana-almaty", "7KQ2M9XD", " мысықтарға сәлем ")
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun buildRefusesAnInvalidCampaign() {
        Aq1DonationMemo.build("Bad Slug", "7KQ2M9XD")
    }

    @Test(expected = IllegalArgumentException::class)
    fun buildRefusesAnInvalidCode() {
        Aq1DonationMemo.build("a", "7KQ2M9XI")
    }

    @Test
    fun parseReadsWhatBuildWrote() {
        val code = Aq1DonationMemo.newDonorCode()
        assertEquals(
            Aq1DonationMemo.Parts("auyl-mektep", code, "x | y"),
            Aq1DonationMemo.parse(Aq1DonationMemo.build("auyl-mektep", code, "x | y"))
        )
        assertEquals(Aq1DonationMemo.Parts("a", "7KQ2M9XD", ""), Aq1DonationMemo.parse("AQ1|a|7KQ2M9XD"))
    }

    @Test
    fun parseRefusesOtherText() {
        listOf("", "hello", "AQ1|a", "AQ1|a|OUT|receipt", "aq1|a|7KQ2M9XD", "AQ1|Bad|7KQ2M9XD", "AQ1|a|7kq2m9xd").forEach {
            assertNull(it, Aq1DonationMemo.parse(it))
        }
    }

    @Test
    fun memoWithLongestCampaignStaysFarBelowTheLimit() {
        val memo = Aq1DonationMemo.build("a".repeat(48), "7KQ2M9XD")
        assertEquals(61, ZcashRequestUri.memoBytes(memo))
    }

    @Test
    fun requestMemoWithoutCampaignIsTheTextAsTyped() {
        assertEquals(" thanks ", Aq1DonationMemo.requestMemo("", "7KQ2M9XD", " thanks "))
        assertEquals("", Aq1DonationMemo.requestMemo("   ", "7KQ2M9XD", ""))
    }

    @Test
    fun requestMemoWithCampaignIsTheDonationMemo() {
        assertEquals("AQ1|baspana-almaty|7KQ2M9XD", Aq1DonationMemo.requestMemo(" Baspana-Almaty", "7KQ2M9XD", ""))
        assertEquals("AQ1|baspana-almaty|7KQ2M9XD|for the shelter", Aq1DonationMemo.requestMemo("baspana-almaty", "7KQ2M9XD", "for the shelter"))
    }

    @Test
    fun requestMemoWithInvalidCampaignIsNull() {
        assertNull(Aq1DonationMemo.requestMemo("baspana almaty", "7KQ2M9XD", "x"))
        assertNull(Aq1DonationMemo.requestMemo("қор", "7KQ2M9XD", "x"))
    }
}
