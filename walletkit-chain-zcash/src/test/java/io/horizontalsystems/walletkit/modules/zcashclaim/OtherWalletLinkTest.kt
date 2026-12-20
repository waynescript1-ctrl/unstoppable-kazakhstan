package io.horizontalsystems.walletkit.modules.zcashclaim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Prepaid links of other wallets: which texts are read, the https form handed to the SDK, the claim steps. */
class OtherWalletLinkTest {
    private val keyBytes = ByteArray(32) { (it * 7 + 3).toByte() }
    private val key = ClaimBech32.encode("zgift", keyBytes, bech32m = true)
    private val fragment = "v=1&key=$key&height=3100000"

    @Test
    fun bech32mReadsTheVectorsOfBip350AndRefusesBech32() {
        assertEquals("a", ClaimBech32.decode("A1LQFN3A", bech32m = true)?.first)
        assertNotNull(ClaimBech32.decode("abcdef1l7aum6echk45nj3s0wdvt2fg8x9yrzpqzd3ryx", bech32m = true))
        // the same string is not valid plain Bech32, and a Bech32 string is not valid Bech32m
        assertNull(ClaimBech32.decode("a1lqfn3a"))
        assertNull(ClaimBech32.decode("a12uel5l", bech32m = true))
        assertNotNull(ClaimBech32.decode("a12uel5l"))
    }

    @Test
    fun aZgiftKeyRoundTripsThroughBech32m() {
        val decoded = ClaimBech32.decode(key, bech32m = true)
        assertEquals("zgift", decoded?.first)
        assertTrue(keyBytes.contentEquals(decoded?.second))
        assertNull(ClaimBech32.decode(key))
    }

    @Test
    fun aZip324LinkOfAnyHostIsReadWithItsBirthday() {
        val text = "https://wallet.example/gift#$fragment&amount=0.5&desc=Happy%20birthday"
        val link = OtherWalletLink.parse(text)
        assertEquals(OtherWalletFormat.Zip324, link?.format)
        assertEquals(3_100_000L, link?.birthday)
        assertEquals(text, link?.sdkLink())
    }

    @Test
    fun aRootLinkKeepsItsSlash() {
        assertEquals("https://zodl.example/#$fragment", OtherWalletLink.parse("https://zodl.example/#$fragment")?.sdkLink())
        assertEquals("https://zodl.example/#$fragment", OtherWalletLink.parse("https://zodl.example#$fragment")?.sdkLink())
    }

    @Test
    fun anAppSchemeLinkGetsAnHttpsForm() {
        val link = OtherWalletLink.parse("unstoppable.money://prepaid#$fragment")
        assertEquals("https://unstoppable.money/prepaid#$fragment", link?.sdkLink())
    }

    @Test
    fun legacyPaymentLinksAreRead() {
        listOf("v1", "v2", "v3").forEach { version ->
            val text = "https://wallet.example/payment-links/open#$version=AbC123"
            val link = OtherWalletLink.parse(text)
            assertEquals(OtherWalletFormat.LegacyPaymentLink, link?.format)
            assertNull(link?.birthday)
            assertEquals(text, link?.sdkLink())
        }
        assertNull(OtherWalletLink.parse("https://wallet.example/payment-links/open#v4=AbC123"))
        assertNull(OtherWalletLink.parse("https://wallet.example/payment-links/open#v1="))
        assertNull(OtherWalletLink.parse("https://wallet.example/elsewhere#v1=AbC123"))
    }

    @Test
    fun aCodeBecomesALink() {
        val link = OtherWalletLink.parse("$key:3100000:Happy%20birthday")
        assertEquals(OtherWalletFormat.Code, link?.format)
        assertEquals("${OtherWalletLink.CODE_LINK_BASE}#v=1&key=$key&height=3100000&desc=Happy%20birthday", link?.sdkLink())
        assertEquals(3_100_000L, OtherWalletLink.parse("${key.uppercase()}:3100000")?.birthday)
    }

    @Test
    fun aKeyWithABadChecksumOrLengthIsRefused() {
        val typo = key.dropLast(1) + (if (key.last() == 'q') 'p' else 'q')
        assertNull(OtherWalletLink.parse("https://wallet.example/#v=1&key=$typo&height=1"))
        assertNull(OtherWalletLink.parse("$typo:1"))
        val short = ClaimBech32.encode("zgift", ByteArray(16), bech32m = true)
        assertNull(OtherWalletLink.parse("https://wallet.example/#v=1&key=$short&height=1"))
        // the old Bech32 checksum is not the Bech32m one
        val bech32 = ClaimBech32.encode("zgift", keyBytes)
        assertNull(OtherWalletLink.parse("https://wallet.example/#v=1&key=$bech32&height=1"))
    }

    @Test
    fun aLinkWithoutBirthdayOrWithARepeatedFieldIsRefused() {
        assertNull(OtherWalletLink.parse("https://wallet.example/#v=1&key=$key"))
        assertNull(OtherWalletLink.parse("https://wallet.example/#v=1&key=$key&height=abc"))
        assertNull(OtherWalletLink.parse("https://wallet.example/#$fragment&height=5"))
        assertNull(OtherWalletLink.parse("https://wallet.example/#$fragment&key=$key"))
    }

    @Test
    fun otherTextsAreNotLinks() {
        assertNull(OtherWalletLink.parse("http://wallet.example/#$fragment"))
        assertNull(OtherWalletLink.parse("zcash:u1abc?amount=1"))
        assertNull(OtherWalletLink.parse("wc:abc@2?relay-protocol=irn&symKey=00"))
        assertNull(OtherWalletLink.parse("https://wallet.example/gift"))
        assertNull(OtherWalletLink.parse("not a link"))
        assertNull(OtherWalletLink.parse(""))
        assertNull(OtherWalletLink.find("   "))
    }

    @Test
    fun thisForksOwnLinksAreNotOtherWalletLinks() {
        val own = ClaimLink.create(ClaimNetwork.Mainnet, BigDecimal("0.01"), null, ClaimKey.of(keyBytes)!!)
        assertNull(OtherWalletLink.parse(own.uri))
        assertNull(OtherWalletLink.find(own.uri))
    }

    @Test
    fun aLinkInAMessageIsFound() {
        val text = "https://wallet.example/gift#$fragment"
        assertEquals(text, OtherWalletLink.find("Here is your gift:\n$text enjoy")?.sdkLink())
        assertEquals(text, OtherWalletLink.find("($text).")?.sdkLink())
        assertEquals(OtherWalletFormat.Code, OtherWalletLink.find("Your code: $key:3100000.")?.format)
    }

    @Test
    fun theKeyIsNeverPrinted() {
        val link = OtherWalletLink.parse("https://wallet.example/gift#$fragment")!!
        assertFalse(link.toString().contains(key))
        assertFalse(link.redacted.contains(key))
        assertEquals("https://wallet.example/gift#…", link.redacted)
        assertEquals(16, link.fingerprint.length)
        assertFalse(link.fingerprint.contains(key))
    }

    @Test
    fun theClaimScreenOpensAnOtherWalletLink() {
        val step = GiftClaimFlow.open("https://wallet.example/gift#$fragment", ClaimNetwork.Mainnet, ClaimedLinks(mutableSetOf()))
        assertTrue(step is GiftClaimStep.OtherWallet)
        assertEquals(OtherWalletPhase.Opened, (step as GiftClaimStep.OtherWallet).phase)
        assertEquals(GiftClaimStep.NotALink, GiftClaimFlow.open("hello", ClaimNetwork.Mainnet, ClaimedLinks(mutableSetOf())))
    }

    @Test
    fun theSdkCheckBecomesAPhase() {
        assertEquals(OtherWalletPhase.Ready(BigDecimal("0.4999"), BigDecimal("0.0001")), GiftClaimFlow.otherChecked(49_990_000, 10_000, null))
        assertEquals(OtherWalletPhase.Pending(BigDecimal("0.5")), GiftClaimFlow.otherChecked(null, 0, 50_000_000))
        assertEquals(OtherWalletPhase.Empty, GiftClaimFlow.otherChecked(0, 10_000, 0))
        assertEquals(OtherWalletPhase.Empty, GiftClaimFlow.otherChecked(null, 0, null))
    }

    @Test
    fun aLateResultForAnotherLinkIsDropped() {
        val first = OtherWalletLink.parse("https://wallet.example/a#$fragment")!!
        val second = OtherWalletLink.parse("https://wallet.example/b#$fragment")!!
        val showing = GiftClaimStep.OtherWallet(second, OtherWalletPhase.Checking)
        assertEquals(showing, GiftClaimFlow.afterOther(showing, first, OtherWalletPhase.Empty))
        assertEquals(
            GiftClaimStep.OtherWallet(second, OtherWalletPhase.Empty),
            GiftClaimFlow.afterOther(showing, second, OtherWalletPhase.Empty),
        )
        assertEquals(GiftClaimStep.NoLink, GiftClaimFlow.afterOther(GiftClaimStep.NoLink, first, OtherWalletPhase.Empty))
    }
}
