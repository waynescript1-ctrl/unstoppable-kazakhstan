package io.horizontalsystems.walletkit.modules.zcashclaim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.math.BigDecimal
import java.security.SecureRandom

/** The gift-link screens' logic: the create form, what an opened link becomes, what a scan found. */
class GiftLinkTest {
    private val key = ClaimKey.random(SecureRandom.getInstance("SHA1PRNG").apply { setSeed(7L) })

    @Test
    fun theFormAcceptsAnAmountWithAPointOrAComma() {
        assertEquals(BigDecimal("0.5"), GiftForm("0.5").amount)
        assertEquals(BigDecimal("0.5"), GiftForm("0,5").amount)
        assertTrue(GiftForm("0,5").canCreate)
    }

    @Test
    fun theFormRefusesBadAmounts() {
        assertEquals(GiftAmountError.NotANumber, GiftForm("1.2.3").amountError)
        assertEquals(GiftAmountError.NotANumber, GiftForm("-1").amountError)
        assertEquals(GiftAmountError.TooManyDecimals, GiftForm("0.000000001").amountError)
        assertEquals(GiftAmountError.Zero, GiftForm("0").amountError)
        assertEquals(GiftAmountError.TooLarge, GiftForm("21000000").amountError)
        assertNull(GiftForm("").amountError)
        assertFalse(GiftForm("").canCreate)
    }

    @Test
    fun theAmountWithBothFeesMustFitTheBalance() {
        // 0.0998 + 0.0001 (claim) + 0.0001 (funding) = 0.1
        assertNull(GiftForm("0.0998", spendable = BigDecimal("0.1")).amountError)
        assertEquals(GiftAmountError.MoreThanBalance, GiftForm("0.0999", spendable = BigDecimal("0.1")).amountError)
    }

    @Test
    fun theMessageIsOptionalAndBounded() {
        assertNull(GiftForm("1", "   ").message)
        assertEquals("Той құтты болсын", GiftForm("1", " Той құтты болсын ").message)
        assertEquals(GiftMessageError.TooLong, GiftForm("1", "ж".repeat(257)).messageError)
        assertEquals(GiftMessageError.ControlCharacter, GiftForm("1", "a\nb").messageError)
        assertFalse(GiftForm("1", "a\nb").canCreate)
    }

    @Test
    fun aCreatedLinkReadsBackWithItsAmountMessageAndKey() {
        val link = requireNotNull(GiftForm("0.25", "Туған күнің құтты болсын!").create(ClaimNetwork.Testnet, key))
        val read = requireNotNull(ClaimLink.parse(link.uri))
        assertEquals(BigDecimal("0.25"), read.amount)
        assertEquals("Туған күнің құтты болсын!", read.desc)
        assertEquals(key, read.key)
        assertEquals(0, BigDecimal("0.2501").compareTo(link.fundedAmount))
        assertTrue(link.uri.startsWith("https://pay.testzcash.com:65536/v1#amount=0.25&desc="))
        assertNull(GiftForm("0").create(ClaimNetwork.Testnet, key))
    }

    @Test
    fun anOpenedTextBecomesTheRightStep() {
        val link = ClaimLink.create(ClaimNetwork.Testnet, BigDecimal("1"), "hi", key)
        val none = ClaimedLinks()
        assertEquals(GiftClaimStep.NoLink, GiftClaimFlow.open("  ", ClaimNetwork.Testnet, none))
        assertEquals(GiftClaimStep.NotALink, GiftClaimFlow.open("zcash:utest1abc?amount=1", ClaimNetwork.Testnet, none))
        assertEquals(link.uri, (GiftClaimFlow.open(" ${link.uri} ", ClaimNetwork.Testnet, none) as GiftClaimStep.Opened).link.uri)
        assertEquals(link.uri, (GiftClaimFlow.open(link.uri, ClaimNetwork.Mainnet, none) as GiftClaimStep.OtherNetwork).link.uri)
        val taken = ClaimedLinks().apply { markClaimed(link) }
        assertEquals(link.uri, (GiftClaimFlow.open(link.uri, ClaimNetwork.Testnet, taken) as GiftClaimStep.AlreadyClaimed).link.uri)
    }

    @Test
    fun aScanGivesWhatIsLeftAfterTheClaimFee() {
        val link = ClaimLink.create(ClaimNetwork.Testnet, BigDecimal("1"), null, key)
        val ready = GiftClaimFlow.scanned(link, 100_010_000L) as GiftClaimStep.Ready
        assertEquals(BigDecimal("1"), ready.receivable)
        assertFalse(ready.differs)
        assertTrue((GiftClaimFlow.scanned(link, 50_000_000L) as GiftClaimStep.Ready).differs)
        assertEquals(GiftClaimStep.Empty(link), GiftClaimFlow.scanned(link, 10_000L))
        assertEquals(GiftClaimStep.Empty(link), GiftClaimFlow.scanned(link, 0L))
    }

    @Test
    fun theInboxHandsALinkOverOnce() {
        GiftLinkInbox.put("https://pay.testzcash.com:65536/v1#amount=1&key=x")
        assertNotNull(GiftLinkInbox.pending.value)
        assertEquals("https://pay.testzcash.com:65536/v1#amount=1&key=x", GiftLinkInbox.take())
        assertNull(GiftLinkInbox.take())
        assertNull(GiftLinkInbox.pending.value)
    }

    @Test
    fun stepsPrintTheLinkWithoutItsKey() {
        val link = ClaimLink.create(ClaimNetwork.Testnet, BigDecimal("1"), null, key)
        val keyText = link.uri.substringAfter("key=")
        listOf(GiftClaimStep.Opened(link), GiftClaimFlow.scanned(link, 200_000_000L), GiftClaimStep.Claimed(link, "ab"))
            .forEach { assertFalse(it.toString(), it.toString().contains(keyText)) }
    }

    @Test
    fun theGiftWalletAndPagesKeepNoKeyInSavedStateOrLogs() {
        val dir = File("src/main/java/io/horizontalsystems/walletkit/modules/zcashclaim")
        val pages = listOf("ZcashGiftCreatePage.kt", "ZcashGiftClaimPage.kt").map { File(dir, it).readText() }
        // a page's Input is saved by Android: it carries the wallet, never a link or key
        pages.forEach { assertTrue(Regex("data class Input\\(val wallet: Wallet\\??\\)").containsMatchIn(it)) }
        val wallet = File(dir, "ZcashGiftWallet.kt").readText()
        // the wallet's database is named by the fingerprint, not the key
        assertTrue(wallet.contains("+ key.fingerprint"))
    }

    @Test
    fun aScanThatEndsAfterAnotherLinkWasPastedLeavesTheNewLinkOnScreen() {
        val old = ClaimLink.create(ClaimNetwork.Mainnet, BigDecimal("0.5"), null, key)
        val other = ClaimLink.create(ClaimNetwork.Mainnet, BigDecimal("0.2"), null, ClaimKey.random())
        val opened = GiftClaimStep.Opened(other)
        val ready = GiftClaimFlow.scanned(old, 50_010_000L)
        assertEquals(opened, GiftClaimFlow.afterScan(opened, old, ready))
        assertEquals(ready, GiftClaimFlow.afterScan(GiftClaimStep.Checking(old, 40), old, ready))
        val checkingOther = GiftClaimStep.Checking(other, null)
        assertEquals(checkingOther, GiftClaimFlow.afterScan(checkingOther, old, ready))
    }

    @Test
    fun progressOfAnOldScanLeavesTheCheckOfTheNewLinkOnScreen() {
        val old = ClaimLink.create(ClaimNetwork.Mainnet, BigDecimal("0.5"), null, key)
        val other = ClaimLink.create(ClaimNetwork.Mainnet, BigDecimal("0.2"), null, ClaimKey.random())
        val checkingOther = GiftClaimStep.Checking(other, null)
        assertEquals(checkingOther, GiftClaimFlow.afterProgress(checkingOther, old, 40))
        val checkingOld = GiftClaimStep.Checking(old, 10)
        assertEquals(GiftClaimStep.Checking(old, 40), GiftClaimFlow.afterProgress(checkingOld, old, 40))
    }

    @Test
    fun theGiftScreensCannotBeCapturedInAScreenshot() {
        assertFalse(ZcashGiftClaimPage(ZcashGiftClaimPage.Input(null)).screenshotEnabled)
        val dir = File("src/main/java/io/horizontalsystems/walletkit/modules/zcashclaim")
        val create = File(dir, "ZcashGiftCreatePage.kt").readText()
        assertTrue(create.contains("ZcashGiftCreatePage(val input: Input) : HSPage(screenshotEnabled = false)"))
    }
}
