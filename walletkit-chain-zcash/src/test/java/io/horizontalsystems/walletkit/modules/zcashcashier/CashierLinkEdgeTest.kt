package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.util.Base64

/**
 * docs/CASHIER.md#swapped-qr-codes-and-links, at the edges of what a link can be written as: the
 * same invoice written another way ZIP-321 allows still passes, and every other spelling of its
 * amount, memo or parameters is refused or named for what it is, never read as another order.
 */
class CashierLinkEdgeTest {
    private val ours = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
    private val order = ShopOrder(42, "dukeni-almaty", "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), 0, 900, 3_000_000)
    private val orders = listOf(order)
    private val memo = base64(order.memo.toByteArray(Charsets.UTF_8))
    private val matches = CashierLinkCheck.Result.Matches(42)
    private val changed = CashierLinkCheck.Result.Changed(42)
    private val notALink = CashierLinkCheck.Result.NotALink

    private fun base64(bytes: ByteArray) = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    private fun memoOf(text: String) = base64(text.toByteArray(Charsets.UTF_8))
    private fun check(text: String) = CashierLinkCheck.check(text, ours, orders)
    private fun link(query: String) = "zcash:$ours?$query"

    @Test
    fun anAmountWrittenWithLeadingOrTrailingZerosIsTheSameInvoice() {
        assertEquals(matches, check(link("amount=0.02000000&memo=$memo")))
        assertEquals(matches, check(link("amount=00.02&memo=$memo")))
        // a ninth decimal, even a zero, is more than ZEC has
        assertEquals(notALink, check(link("amount=0.020000000&memo=$memo")))
    }

    @Test
    fun anAmountTheWalletCannotReadIsNoLinkNeverAnotherAmount() {
        listOf(
            "", ".02", "0.", "0,02", "-0.02", "1e-2", "0x10", "\uFF10.02",
            "21000000.00000001", "99999999999999999999999999",
        ).forEach { assertEquals(it, notALink, check(link("amount=$it&memo=$memo"))) }
        // the largest amount ZIP-321 allows is read, and is not this order's
        assertEquals(changed, check(link("amount=21000000&memo=$memo")))
    }

    @Test
    fun theOrdersMemoPaddedWithNulsToTheWholeMemoFieldIsTheSameInvoice() {
        val bytes = order.memo.toByteArray(Charsets.UTF_8)
        assertEquals(matches, check(link("amount=0.02&memo=${base64(bytes.copyOf(512))}")))
        // one byte past the memo field: refused, not cut
        assertEquals(notALink, check(link("amount=0.02&memo=${base64(bytes.copyOf(513))}")))
        // a NUL in front is kept, as the fund's reference parser keeps it: no order's memo
        assertEquals(CashierLinkCheck.Result.NoOrder, check(link("amount=0.02&memo=${memoOf("\u0000" + order.memo)}")))
    }

    @Test
    fun aMemoNamingTheOrderInAnyOtherSpellingIsChangedNeverMatches() {
        listOf(
            order.memo + " ",
            " " + order.memo,
            "aq1|dukeni-almaty|7KQ2M9XD|#42 5000 KZT",
            "AQ1|DUKENI-ALMATY|7KQ2M9XD|#42 5000 KZT",
            "AQ1|dukeni-almaty|7KQ2M9XD|#42 5000 ₸ төлем",
            "AQ1|dukeni-almaty|7KQ2M9XD|#42 5000 KZT спасибо 🙏",
            "AQ1|dukeni-almaty|7KQ2M9XD",
        ).forEach { assertEquals(it, changed, check(link("amount=0.02&memo=${memoOf(it)}"))) }
    }

    @Test
    fun anEmptyBlankOrPlainMemoNamesNoOrder() {
        listOf(
            link("amount=0.02&memo="),
            link("amount=0.02&memo=${base64(ByteArray(512))}"),
            link("amount=0.02&memo=${memoOf("Рахмет!")}"),
            link("amount=0.02&memo=${memoOf("AQ1|dukeni-almaty")}"),
        ).forEach { assertEquals(it, CashierLinkCheck.Result.NoOrder, check(it)) }
    }

    @Test
    fun parameterNamesAreReadWithoutCaseButEachOnlyOnce() {
        assertEquals(matches, check(link("AMOUNT=0.02&Memo=$memo")))
        // a second memo in another case could make two wallets read two different orders
        val other = memoOf("AQ1|dukeni-almaty|05VA0QHP|#1 5000 KZT")
        assertEquals(notALink, check(link("amount=0.02&memo=$memo&MEMO=$other")))
    }

    @Test
    fun theAddressMayStandInItsParameterButNeverTwice() {
        assertEquals(matches, check("zcash:?address=$ours&amount=0.02&memo=$memo"))
        assertEquals(notALink, check(link("address=$ours&amount=0.02&memo=$memo")))
    }

    @Test
    fun labelMessageAndUnknownParametersDoNotChangeWhatIsPaid() {
        val message = "%D0%A0%D0%B0%D1%85%D0%BC%D0%B5%D1%82"
        assertEquals(matches, check(link("amount=0.02&memo=$memo&label=other-shop&message=$message")))
        assertEquals(matches, check(link("amount=0.02&memo=$memo&color=red&flag")))
        // a parameter the wallet reads needs its value
        assertEquals(notALink, check(link("amount&memo=$memo")))
    }

    @Test
    fun aLinkBrokenInsideIsNoLink() {
        val uri = link("amount=0.02&memo=$memo")
        // wrapped over two lines in a chat, or with a space where it was cut
        assertEquals(notALink, check(uri.replace("?", "\n?")))
        assertEquals(notALink, check(uri.replace("&", " &")))
        // a fragment is not part of a ZIP-321 link
        assertEquals(notALink, check("$uri#42"))
        assertEquals(notALink, check("zcash://$ours?amount=0.02&memo=$memo"))
    }
}
