package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneOffset

/**
 * Attempts to make the cashier take less than it asked, mark the wrong order paid, show a QR for
 * another address, lose an order, or crash on odd input. Each test names what was tried; those
 * that found a bug were written first and failed before the fix (see the commit).
 */
class CashierAdversarialTest {
    private val ours = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
    private val rate = BigDecimal("250000")
    private val ledger = CashierLedger(shop = SHOP)

    private fun issued(l: CashierLedger, kzt: String, code: String, now: Long = NOW, item: String? = null) =
        l.issue(BigDecimal(kzt), rate, code, now, HEIGHT, item)!!

    // --- found bugs: a damaged or edited ledger file ---

    @Test
    fun anOrderWithAZeroOrNegativeAmountInTheFileIsDroppedNotPaidByDust() {
        val (l, order) = issued(ledger, "5000", "7KQ2M9XD")
        val text = CashierLedgerJson.encode(l)
        assertTrue(AMOUNT_ZEC.containsMatchIn(text))
        for (bad in listOf("\"amountZec\":\"0\"", "\"amountZec\":\"-0.02\"", "\"amountZec\":\"0.00000000\"")) {
            val edited = CashierLedgerJson.decode(text.replace(AMOUNT_ZEC, bad))!!
            assertTrue(bad, edited.orders.isEmpty())
        }
        // an amount that is not the tenge at the rate (beyond a zatoshi's rounding) is not trusted either
        val cheap = CashierLedgerJson.decode(text.replace(AMOUNT_ZEC, "\"amountZec\":\"0.00001\""))!!
        assertTrue(cheap.orders.isEmpty())
        // a dust payment with the memo never settles a real order
        val dust = MemoJournal.entry("tx", 10, NOW + 30, BigDecimal("0.00000001"), listOf(order.memo))
        assertFalse(CashierMatch.book(l.orders, listOf(dust), SHOP, NOW + 60, NOW).orders.single().settled)
    }

    @Test
    fun anOrderWhoseShopCodeOrRateCannotMakeAMemoIsDroppedInsteadOfCrashingTheScreen() {
        val (l, _) = issued(ledger, "5000", "7KQ2M9XD")
        val text = CashierLedgerJson.encode(l)
        for ((from, to) in listOf(
            "\"code\":\"7KQ2M9XD\"" to "\"code\":\"bad code\"",
            "\"shop\":\"dukeni-almaty\",\"code\"" to "\"shop\":\"Not A Shop\",\"code\"",
            "\"rateKztPerZec\":\"250000\"" to "\"rateKztPerZec\":\"0\"",
            "\"number\":1," to "\"number\":0,",
        )) {
            val edited = CashierLedgerJson.decode(text.replace(from, to))
            assertNotNull(to, edited)
            // every order kept can build its memo and be matched
            edited!!.orders.forEach { it.memo }
            CashierMatch.book(edited.orders, emptyList(), SHOP, NOW, NOW)
            assertTrue(to, edited.orders.isEmpty())
        }
    }

    @Test
    fun aCounterEditedBelowTheOrdersNeverReusesAnOrderNumber() {
        var l = ledger
        repeat(3) { l = issued(l, "100", Aq1DonationMemo.newDonorCode()).first }
        for (bad in listOf("1", "0", "-7")) {
            val edited = CashierLedgerJson.decode(CashierLedgerJson.encode(l).replace("\"nextNumber\":4", "\"nextNumber\":$bad"))!!
            assertEquals(bad, 4, edited.nextNumber)
            val (_, next) = issued(edited, "100", "05VA0QHP")
            assertEquals(4, next.number)
        }
    }

    @Test
    fun theOrderCounterStopsAtItsLastNumberInsteadOfOverflowing() {
        val full = ledger.copy(nextNumber = CashierLedger.MAX_NUMBER)
        val (afterLast, last) = issued(full, "100", "7KQ2M9XD")
        assertEquals(CashierLedger.MAX_NUMBER, last.number)
        assertNotNull(OrderMemo.parse(last.memo)?.number)
        assertNull(afterLast.issue(BigDecimal("100"), rate, "05VA0QHP", NOW, HEIGHT))
        val edited = CashierLedgerJson.decode(CashierLedgerJson.encode(ledger).replace("\"nextNumber\":1", "\"nextNumber\":${Int.MAX_VALUE}"))!!
        assertNull(edited.issue(BigDecimal("100"), rate, "05VA0QHP", NOW, HEIGHT))
    }

    // --- found bug: a clock set back after an invoice was issued ---

    @Test
    fun anOrderIssuedWhileTheClockWasAheadStaysOnTodaysBookAndItsPaymentIsSeen() {
        // the phone's clock was a day ahead when order #1 was issued, then set right
        val (l, order) = issued(ledger, "5000", "7KQ2M9XD", now = NOW + DAY)
        val zone = ZoneOffset.UTC
        val open = CashierDay.book(l, emptyList(), NOW, zone, tipHeight = HEIGHT + 2)
        assertEquals(listOf(order.number), open.orders.map { it.order.number })
        val paid = MemoJournal.entry("tx", HEIGHT + 3, NOW + 60, BigDecimal("0.02"), listOf(order.memo))
        val book = CashierDay.book(l, listOf(paid), NOW + 120, zone, tipHeight = HEIGHT + 4)
        assertEquals(OrderStatus.Paid, book.orders.single().status)
        // a future-dated order no longer open and never paid is not today's business
        assertTrue(CashierDay.book(l, emptyList(), NOW, zone, tipHeight = HEIGHT + 100).orders.isEmpty())
    }

    // --- tried, already safe ---

    @Test
    fun oddTypedAmountsAreRefusedNeverReadAsSomethingElse() {
        for (bad in listOf("-5", "0", "0,00", "1e5", "1,000", "1.000", "12.345", "NaN", "Infinity", "１２３", "١٢٣", "100000000.01", "9999999999", "", " ", ",", "5 000 000 000")) {
            assertNull(bad, CashierAmount.parseKzt(bad))
        }
        assertEquals(0, BigDecimal("1500.5").compareTo(CashierAmount.parseKzt(" 1 500,5 ")))
        assertEquals(0, CashierAmount.MAX_KZT.compareTo(CashierAmount.parseKzt("100 000 000")))
        // the largest invoice at an absurdly low rate is no ZIP-321 amount: refused, not capped
        assertNull(CashierAmount.zecFor(CashierAmount.MAX_KZT, BigDecimal("0.01")))
        assertNull(CashierAmount.zecFor(BigDecimal("100"), BigDecimal.ZERO))
        assertNull(CashierAmount.zecFor(BigDecimal("100"), BigDecimal("-1")))
    }

    @Test
    fun lessThanTheInvoiceBeyondHalfATengeIsNeverPaid() {
        val (_, order) = issued(ledger, "5000", "7KQ2M9XD")
        val tolerance = CashierAmount.tolerance(rate)
        fun status(zec: BigDecimal) = CashierMatch.book(
            listOf(order), listOf(MemoJournal.entry("tx", 10, NOW + 30, zec, listOf(order.memo))), SHOP, NOW + 60, NOW,
        ).orders.single().status
        assertEquals(OrderStatus.Paid, status(order.amountZec - tolerance))
        assertEquals(OrderStatus.Underpaid, status(order.amountZec - tolerance - CashierAmount.ZATOSHI))
        assertTrue(CashierAmount.kztFor(tolerance, rate) <= BigDecimal("0.5"))
    }

    @Test
    fun aMemoOfAnotherShopOrOrderNeverPaysThisOne() {
        val (l1, a) = issued(ledger, "5000", "7KQ2M9XD")
        val (l2, b) = issued(l1, "100", "05VA0QHP")
        val otherShop = OrderMemo.build("other-shop", a.code, a.number, a.amountKzt)
        // a lower-case or dashed code pays the order it names, and only that one
        val book = CashierMatch.book(
            l2.orders,
            listOf(
                MemoJournal.entry("t1", 10, NOW + 30, BigDecimal("0.02"), listOf(otherShop)),
                MemoJournal.entry("t2", 10, NOW + 30, BigDecimal("0.02"), listOf("AQ1|$SHOP|05va-0qhp|#1 5000 KZT")),
            ),
            SHOP, NOW + 60, NOW,
        )
        assertEquals(OrderStatus.Waiting, book.orders.single { it.order.number == a.number }.status)
        // the note's number and amount are for people: the code decides, so b is the one paid (overpaid)
        assertEquals(OrderStatus.Overpaid, book.orders.single { it.order.number == b.number }.status)
    }

    @Test
    fun emojiAndRightToLeftTextStayInTheLabelAndHiddenControlsAreRefused() {
        val name = CashierProducts.name("Шұбат 🍵 1 л")!!
        val (_, order) = issued(ledger, "1500", "7KQ2M9XD", item = name)
        val uri = CashierInvoice.uri(ours, order)!!
        assertTrue(CashierInvoice.verified(uri, ours, order))
        assertNotNull(CashierProducts.name("چای سبز"))
        assertNull(CashierProducts.name("tea\u202Egnp.exe"))
        assertNull(CashierProducts.name("tea\u200Bx"))
        assertNull(CashierProducts.name("a".repeat(CashierProducts.MAX_NAME + 1)))
        // a shop name in Cyrillic or Arabic is no memo campaign: no invoice is issued, nothing is guessed
        for (shop in listOf("Дүкен", "دکان", "shop 1", "")) {
            assertFalse(shop, Aq1DonationMemo.isCampaign(Aq1DonationMemo.normalizeCampaign(shop)))
            assertNull(shop, CashierLedger(shop = Aq1DonationMemo.normalizeCampaign(shop)).issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT))
        }
    }

    @Test
    fun tenThousandOrdersAreKeptReadAndMatchedQuickly() {
        val orders = (1..10_000).map { n ->
            ShopOrder(n, SHOP, Aq1DonationMemo.newDonorCode(), BigDecimal("100"), rate, BigDecimal("0.0004"), NOW - n, NOW - n + 900, HEIGHT)
        }.distinctBy { it.code }
        val big = ledger.copy(nextNumber = 10_001, orders = orders)
        val started = System.nanoTime()
        val read = CashierLedgerJson.decode(CashierLedgerJson.encode(big))!!
        val entries = orders.take(500).map { MemoJournal.entry("tx${it.number}", 10, NOW, BigDecimal("0.0004"), listOf(it.memo)) }
        val book = CashierDay.book(read, entries, NOW, ZoneOffset.UTC, HEIGHT + 2)
        val seconds = (System.nanoTime() - started) / 1e9
        assertEquals(orders.size, read.orders.size)
        assertEquals(500, CashierZReport.summary(book).paidOrders)
        assertTrue("took $seconds s", seconds < 10)
    }

    @Test
    fun aLinkForAnotherAddressOrAnEditedLinkIsNeverShown() {
        val (_, order) = issued(ledger, "5000", "7KQ2M9XD")
        assertFalse(CashierInvoice.shown("", order).uri != null)
        val tampered = CashierInvoice.uri(ours, order)!!.replace("amount=0.02", "amount=0.002")
        assertFalse(CashierInvoice.verified(tampered, ours, order))
        assertEquals(CashierLinkCheck.Result.NotALink, CashierLinkCheck.check("x".repeat(100_000), ours, listOf(order)))
    }

    @Test
    fun aDamagedFileIsNotReadAndGarbageNeverCrashes() {
        for (text in listOf("", "{", "null", "[]", "{\"version\":1}", "{\"version\":2,\"shop\":\"a\"}", "{\"version\":\"x\"}", "\u0000\u0001")) {
            assertNull(text, CashierLedgerJson.decode(text))
        }
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        val AMOUNT_ZEC = Regex("\"amountZec\":\"[^\"]*\"")
        const val NOW = 1_766_000_000L
        const val DAY = 86_400L
        const val HEIGHT = 3_000_000L
    }
}
