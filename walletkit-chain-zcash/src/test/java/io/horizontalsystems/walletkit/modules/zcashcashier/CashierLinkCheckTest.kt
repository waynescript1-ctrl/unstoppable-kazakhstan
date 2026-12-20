package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

/**
 * docs/CASHIER.md#swapped-qr-codes-and-links: a link passes only when it pays this wallet's address
 * the exact amount and memo of an order; anything else is a warning, and the invoice's own link is
 * never shown unless it reads back as its order.
 */
class CashierLinkCheckTest {
    private val ours = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
    private val thief = "ztestsapling1jp3kakz5lq4s6uqnxpqdwlpxfl0n9ydf5wt5x3plgnxpdtz8yqvp9l7jx3a6xq4p0lwrq5nq0d9e"
    private val order = ShopOrder(42, "dukeni-almaty", "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), 0, 900, 3_000_000)
    private val orders = listOf(order)

    private fun link(address: String, amount: String = "0.02", memo: String = order.memo) =
        (ZcashRequestUri.build(address, BigDecimal(amount), memo, CashierInvoice.label(order)) as ZcashRequestUri.Result.Success).uri

    @Test
    fun theInvoiceLinkReadsBackAsItsOrder() {
        val uri = CashierInvoice.uri(ours, order)!!
        assertEquals(CashierLinkCheck.Result.Matches(42), CashierLinkCheck.check(uri, ours, orders))
        assertTrue(CashierInvoice.verified(uri, ours, order))
        // pasted with spaces or a line break around it
        assertEquals(CashierLinkCheck.Result.Matches(42), CashierLinkCheck.check(" $uri\n", ours, orders))
    }

    @Test
    fun theInvoiceLinkIsTheSameWhateverThePhonesLanguage() {
        // its amount, memo and label are read by the buyer's wallet: no decimal comma, no other digits
        val odd = order.copy(number = 1234, amountKzt = BigDecimal("1250.5"), amountZec = BigDecimal("0.005002"))
        val expected = CashierInvoice.uri(ours, odd)!!
        val default = Locale.getDefault()
        try {
            for (language in listOf("ru", "kk", "ar", "fa", "tr")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                assertEquals(language, expected, CashierInvoice.uri(ours, odd))
                assertEquals(language, CashierLinkCheck.Result.Matches(1234), CashierLinkCheck.check(expected, ours, listOf(odd)))
            }
        } finally {
            Locale.setDefault(default)
        }
        assertTrue(expected, expected.contains("amount=0.005002&"))
        assertEquals("AQ1|dukeni-almaty|7KQ2M9XD|#1234 1250.5 KZT", odd.memo)
    }

    @Test
    fun anAddressCarryingLinkParametersGivesNoInvoiceLinkAndSaysSo() {
        // an address that smuggles in another amount or a second recipient is built but never shown
        for (address in listOf("$ours?amount=5", "$ours&address.1=$thief", " $ours", "$ours x")) {
            val shown = CashierInvoice.shown(address, order)
            assertNull(address, shown.uri)
            assertTrue(address, shown.failed)
        }
        // the shop's own address: shown, nothing failed
        assertEquals(CashierInvoice.Shown(CashierInvoice.uri(ours, order), failed = false), CashierInvoice.shown(ours, order))
    }

    @Test
    fun anUppercaseSchemeAndAnAllCapitalsAddressAreTheSameInvoice() {
        val uri = CashierInvoice.uri(ours, order)!!
        val capitals = uri.replace("zcash:$ours", "ZCASH:${ours.uppercase()}")
        assertEquals(CashierLinkCheck.Result.Matches(42), CashierLinkCheck.check(capitals, ours, orders))
        assertEquals(CashierLinkCheck.Result.Matches(42), CashierLinkCheck.check(uri.replace("zcash:", "Zcash:"), ours, orders))
        // bech32 never mixes case: half capitals is no address at all, so the wallet refuses the link
        val mixed = ours.take(20).uppercase() + ours.drop(20)
        assertEquals(CashierLinkCheck.Result.NotALink, CashierLinkCheck.check(uri.replace(ours, mixed), ours, orders))
        assertEquals(CashierLinkCheck.Result.OtherAddress, CashierLinkCheck.check(link(thief).replace(thief, thief.uppercase()), ours, orders))
    }

    @Test
    fun everyShieldedAddressFormMatchesItsAllCapitalsQrForm() {
        // an alphanumeric QR carries the address in capitals: Unified and Sapling, main and test net
        listOf("u1qpzry9x8gf2tvdw0s3jn54khce6mua7l", "utest1qpzry9x8gf2tvdw0s3jn54khce6mua7l", "zs1qpzry9x8gf2tvdw0s3jn54khce6mua7l", ours).forEach { own ->
            assertTrue(own, CashierLinkCheck.sameAddress(own.uppercase(), own))
            assertFalse(own, CashierLinkCheck.sameAddress(thief.uppercase(), own))
        }
    }

    @Test
    fun aTransparentAddressIsNeverMatchedInAnotherCase() {
        val t = "tmXPAhqqGqUAU3yVTiE5dUQPKMbGXJ57B6C"
        assertTrue(CashierLinkCheck.sameAddress(t, t))
        assertFalse(CashierLinkCheck.sameAddress(t.uppercase(), t))
        assertFalse(CashierLinkCheck.sameAddress(t.lowercase(), t))
    }

    @Test
    fun aLinkToAnotherAddressIsRefusedEvenWithTheOrdersAmountAndMemo() {
        val swapped = link(thief)
        assertEquals(CashierLinkCheck.Result.OtherAddress, CashierLinkCheck.check(swapped, ours, orders))
        assertFalse(CashierInvoice.verified(swapped, ours, order))
    }

    @Test
    fun aLinkWithTheOrdersMemoButAnotherAmountIsChanged() {
        assertEquals(CashierLinkCheck.Result.Changed(42), CashierLinkCheck.check(link(ours, amount = "0.002"), ours, orders))
        assertFalse(CashierInvoice.verified(link(ours, amount = "0.002"), ours, order))
    }

    @Test
    fun aLinkWithTheOrdersMemoButNoAmountIsChanged() {
        // the payer would type any amount: that is not the invoice
        val noAmount = (ZcashRequestUri.build(ours, null, order.memo, CashierInvoice.label(order)) as ZcashRequestUri.Result.Success).uri
        assertEquals(CashierLinkCheck.Result.Changed(42), CashierLinkCheck.check(noAmount, ours, orders))
        assertFalse(CashierInvoice.verified(noAmount, ours, order))
    }

    @Test
    fun theSameAmountWrittenWithTrailingZerosIsTheSameInvoice() {
        // another wallet's link generator may write 0.0200: the amount is compared, not its text
        val uri = CashierInvoice.uri(ours, order)!!
        assertEquals(CashierLinkCheck.Result.Matches(42), CashierLinkCheck.check(uri.replace("amount=0.02", "amount=0.0200"), ours, orders))
    }

    @Test
    fun aLinkWithTheOrdersCodeButAnotherNoteIsChanged() {
        val edited = link(ours, memo = "AQ1|dukeni-almaty|7KQ2M9XD|#42 50 KZT")
        assertEquals(CashierLinkCheck.Result.Changed(42), CashierLinkCheck.check(edited, ours, orders))
        val lowerCase = link(ours, memo = "AQ1|dukeni-almaty|7kq2-m9xd|#42 5000 KZT")
        assertEquals(CashierLinkCheck.Result.Changed(42), CashierLinkCheck.check(lowerCase, ours, orders))
    }

    @Test
    fun aLinkToThisCashierNamingNoOrderIsNoOrder() {
        assertEquals(CashierLinkCheck.Result.NoOrder, CashierLinkCheck.check(link(ours, memo = "AQ1|dukeni-almaty|05VA0QHP|#1 5000 KZT"), ours, orders))
        assertEquals(CashierLinkCheck.Result.NoOrder, CashierLinkCheck.check(link(ours, memo = "AQ1|other-shop|7KQ2M9XD|#42 5000 KZT"), ours, orders))
        assertEquals(CashierLinkCheck.Result.NoOrder, CashierLinkCheck.check("zcash:$ours?amount=0.02", ours, orders))
    }

    @Test
    fun whatIsNotAnAcceptedZcashLinkIsNotALink() {
        listOf(
            "",
            "   ",
            "hello",
            ours,
            "bitcoin:bc1qar0srrr7xfkvy5l643lydnw9re59gtzzwf5mdq?amount=1",
            // refused by the wallet's ZIP-321 rules: a repeated amount
            "zcash:$ours?amount=0.02&amount=0.0002",
        ).forEach { assertEquals(it, CashierLinkCheck.Result.NotALink, CashierLinkCheck.check(it, ours, orders)) }
    }

    @Test
    fun withoutAnAddressOfItsOwnTheCashierPassesNoLink() {
        val uri = CashierInvoice.uri(ours, order)!!
        // still refused, but said as what it is: this wallet's address is not known yet
        assertEquals(CashierLinkCheck.Result.AddressNotReady, CashierLinkCheck.check(uri, "", orders))
        assertFalse(CashierInvoice.verified(uri, "", order))
        assertEquals(CashierLinkCheck.Result.AddressNotReady, CashierLinkCheck.check(link(thief), "", orders))
        // what is no link at all is still said to be no link
        assertEquals(CashierLinkCheck.Result.NotALink, CashierLinkCheck.check("hello", "", orders))
    }
}
