package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

/** The shop's minimum invoice, the shop's own link and the shift report's QR code. */
class CashierShareTest {
    private val ours = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
    private val thief = "ztestsapling1jp3kakz5lq4s6uqnxpqdwlpxfl0n9ydf5wt5x3plgnxpdtz8yqvp9l7jx3a6xq4p0lwrq5nq0d9e"
    private val shop = "dukeni-almaty"
    private val rate = BigDecimal("250000")
    private val ledger = CashierLedger(shop = shop)

    private fun kzt(text: String) = BigDecimal(text)

    @Test
    fun noInvoiceBelowTheShopsMinimumIsIssued() {
        val withMin = ledger.withMinimum("100")!!
        assertEquals(kzt("100"), withMin.minKzt)
        assertNull(withMin.issue(kzt("99.99"), rate, "7KQ2M9XD", 1, 100))
        assertEquals(kzt("100"), withMin.issue(kzt("100"), rate, "7KQ2M9XD", 1, 100)!!.second.amountKzt)
        // the tip counts: 95 ₸ + 10 % = 104.50 ₸ is an invoice of 104.50
        assertEquals(CashierAmount.Check.BelowMinimum, CashierAmount.preview("95", 0, rate, kzt("100")).check)
        assertEquals(CashierAmount.Check.Ok, CashierAmount.preview("95", 10, rate, kzt("100")).check)
        assertEquals(CashierAmount.Check.BelowMinimum, CashierAmount.preview("95", 0, null, kzt("100")).check)
        assertFalse(CashierAmount.sellable(kzt("95"), 0, kzt("100")))
        assertTrue(CashierAmount.sellable(kzt("95"), 10, kzt("100")))
        assertTrue(CashierAmount.sellable(kzt("1"), 0, null))
    }

    @Test
    fun theMinimumIsOffByDefaultTurnedOffWhenBlankAndKeptInTheLedgerFile() {
        assertNull(ledger.minKzt)
        assertTrue(ledger.meetsMinimum(kzt("0.01")))
        val withMin = ledger.withMinimum("1 500,5")!!
        val read = CashierLedgerJson.decode(CashierLedgerJson.encode(withMin))!!
        assertEquals(0, kzt("1500.5").compareTo(read.minKzt))
        assertNull(withMin.withMinimum("  ")!!.minKzt)
        for (bad in listOf("0", "-1", "abc", "1.001")) assertNull(bad, ledger.withMinimum(bad))
        // a minimum edited in the file to something that is no amount is dropped, never the ledger
        val edited = CashierLedgerJson.encode(withMin).replace("\"minKzt\":\"1500.5\"", "\"minKzt\":\"-5\"")
        assertNull(CashierLedgerJson.decode(edited)!!.minKzt)
        assertNull(CashierLedgerJson.decode(CashierLedgerJson.encode(ledger))!!.minKzt)
    }

    @Test
    fun theShopLinkCarriesTheAddressAndTheNameOnly() {
        val link = CashierShopLink.uri(ours, shop)!!
        assertEquals("zcash:$ours?label=$shop", link)
        assertTrue(CashierShopLink.verified(link, ours, shop))
        assertFalse(link.contains("amount") || link.contains("memo"))
    }

    @Test
    fun aShopLinkPastedWithSpacesOrANewlineStillReadsBack() {
        // a link copied from a chat or a note often carries a trailing newline
        val link = CashierShopLink.uri(ours, shop)!!
        assertTrue(CashierShopLink.verified("  $link\n", ours, shop))
    }

    @Test
    fun aBareAddressLinkWithoutTheShopsNameIsNotTheShopLink() {
        // the label is what the payer's wallet shows: a link without it is not the one built here
        assertFalse(CashierShopLink.verified("zcash:$ours", ours, shop))
    }

    @Test
    fun aShopLinkWithAnotherAddressAnAmountOrAMemoIsNotTheShopLink() {
        fun build(address: String, amount: String?, memo: String?) =
            (ZcashRequestUri.build(address, amount?.let(::BigDecimal), memo, shop) as ZcashRequestUri.Result.Success).uri
        assertFalse(CashierShopLink.verified(build(thief, null, null), ours, shop))
        assertFalse(CashierShopLink.verified(build(ours, "1", null), ours, shop))
        assertFalse(CashierShopLink.verified(build(ours, null, "hi"), ours, shop))
        assertFalse(CashierShopLink.verified("zcash:$ours?label=other-shop", ours, shop))
        assertFalse(CashierShopLink.verified("zcash:$ours?label=$shop&message=x", ours, shop))
        assertFalse(CashierShopLink.verified("not a link", ours, shop))
        assertNull(CashierShopLink.uri(ours, "Not A Shop!"))
        assertNull(CashierShopLink.uri("", shop))
    }

    @Test
    fun aShopLinkAskingForZeroOrAnEmptyMemoIsNotTheShopLink() {
        // the payer must type the amount: even zero is an amount their wallet would fill in
        assertFalse(CashierShopLink.verified("zcash:$ours?amount=0&label=$shop", ours, shop))
        assertFalse(CashierShopLink.verified("zcash:$ours?amount=0.00000000&label=$shop", ours, shop))
        // a memo field present but empty is still a memo the payer's wallet would prefill
        assertFalse(CashierShopLink.verified("zcash:$ours?memo=&label=$shop", ours, shop))
    }

    @Test
    fun theShiftQrHasTheDaysFiguresAndTheReportsHashButNoAddressMemoCodeOrTxid() {
        val paid = ShopOrder(1, shop, "7KQ2M9XD", kzt("5000"), rate, kzt("0.02"), ISSUED, ISSUED + 900)
        val waiting = ShopOrder(2, shop, "05VA0QHP", kzt("100"), rate, kzt("0.0004"), ISSUED + 10, ISSUED + 910)
        val txId = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90"
        val entries = listOf(
            MemoJournal.entry(txId, 100, ISSUED + 30, kzt("0.02"), listOf(paid.memo)),
            MemoJournal.entry("b".repeat(64), null, 0, kzt("0.5"), listOf("pay to $ours")),
        )
        val book = CashierMatch.book(listOf(paid, waiting), entries, shop, ISSUED + 60, ISSUED)
        val date = LocalDate.of(2025, 12, 17)
        val payload = CashierShiftQr.of(shop, date, book)
        val sha256 = MemoJournalExport.sha256(MemoJournalExport.bytes(CashierZReport.build(book)))
        assertEquals(
            listOf(
                "Z-report", "shop: dukeni-almaty", "date: 2025-12-17", "orders: 2", "paid: 1",
                "total_kzt: 5000", "total_zec: 0.02", "csv_sha256: $sha256",
            ).joinToString("\n"),
            payload,
        )
        for (secret in listOf(ours, "zcash:", "AQ1", paid.code, waiting.code, paid.memo, txId, "b".repeat(64), "pay to")) {
            assertFalse(secret, payload.contains(secret))
        }
    }

    private companion object {
        const val ISSUED = 1_766_000_000L
    }
}
