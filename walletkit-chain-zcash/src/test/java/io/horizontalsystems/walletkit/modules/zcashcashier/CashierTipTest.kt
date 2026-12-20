package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId

class CashierTipTest {
    private val rate = BigDecimal("250000")
    private val ledger = CashierLedger(shop = "dukeni-almaty")

    private fun kzt(text: String) = BigDecimal(text)

    private fun issue(total: String, tip: String?) =
        ledger.issue(kzt(total), rate, "7KQ2M9XD", now = 1000, tipHeight = 100, tipKzt = tip?.let(::kzt))

    @Test
    fun fiveAndTenPercentAreAddedToThePriceToTheTiyn() {
        assertEquals(kzt("75.00"), CashierTip.of(kzt("1500"), 5))
        assertEquals(kzt("150.00"), CashierTip.of(kzt("1500"), 10))
        assertEquals(0, kzt("1575").compareTo(CashierTip.total(kzt("1500"), 5)))
        assertEquals(kzt("16.65"), CashierTip.of(kzt("333"), 5))
        assertEquals(kzt("0.01"), CashierTip.of(kzt("0.05"), 10))
    }

    @Test
    fun aHalfTiynIsRoundedUpAndATipBelowItIsNoTip() {
        // half a tiyn goes to the shop, as a cashier rounds by hand
        assertEquals(kzt("0.01"), CashierTip.of(kzt("0.10"), 5))
        assertEquals(kzt("0.62"), CashierTip.of(kzt("12.30"), 5))
        assertEquals(0, kzt("12.92").compareTo(CashierTip.total(kzt("12.30"), 5)))
        // under half a tiyn: no tip at all, and the total is the price
        assertNull(CashierTip.of(kzt("0.09"), 5))
        assertEquals(0, kzt("0.09").compareTo(CashierTip.total(kzt("0.09"), 5)))
    }

    @Test
    fun noTipOrAPercentNotOfferedAddsNothing() {
        assertNull(CashierTip.of(kzt("1500"), 0))
        assertEquals(0, kzt("1500").compareTo(CashierTip.total(kzt("1500"), 0)))
        for (percent in listOf(7, 15, -5, 100)) {
            assertNull("$percent", CashierTip.of(kzt("1500"), percent))
            assertNull("$percent", CashierTip.total(kzt("1500"), percent))
        }
        // too small to be a tiyn
        assertNull(CashierTip.of(kzt("0.04"), 10))
    }

    @Test
    fun everyTipOfferedFitsItsOwnTotalEvenRoundedUp() {
        // a tip rounded up to the tiyn may be a little over a tenth of the total: it must still be issued
        for (tiyn in 5..2_000) {
            val price = BigDecimal(tiyn).movePointLeft(2)
            for (percent in listOf(5, 10)) {
                val tip = CashierTip.of(price, percent) ?: continue
                assertTrue("$price $percent", CashierTip.fits(tip, CashierTip.total(price, percent)!!))
            }
        }
    }

    @Test
    fun aTotalAboveTheLargestInvoiceIsRefused() {
        assertNull(CashierTip.total(CashierAmount.MAX_KZT, 5))
        assertEquals(0, CashierAmount.MAX_KZT.compareTo(CashierTip.total(CashierAmount.MAX_KZT, 0)))
    }

    @Test
    fun theInvoiceAndItsMemoCarryTheTotalAndTheTipIsKeptApart() {
        val order = issue("1575", "75")!!.second
        assertEquals(kzt("1575"), order.amountKzt)
        assertEquals(kzt("75"), order.tipKzt)
        assertEquals("AQ1|dukeni-almaty|7KQ2M9XD|#1 1575 KZT", order.memo)
        assertEquals(CashierAmount.zecFor(kzt("1575"), rate), order.amountZec)
    }

    @Test
    fun aTipOfMoreThanATenthOfTheInvoiceIsNotIssued() {
        assertNull(issue("1575", "200"))
        assertNull(issue("1575", "0"))
        assertNull(issue("1575", "-1"))
        assertTrue(CashierTip.fits(kzt("0.01"), kzt("0.06")))
        assertFalse(CashierTip.fits(kzt("1575"), kzt("1575")))
    }

    @Test
    fun theTipIsSavedAndATipEditedInTheFileIsDropped() {
        val (saved, order) = issue("1575", "75")!!
        val json = CashierLedgerJson.encode(saved)
        assertEquals(kzt("75"), CashierLedgerJson.decode(json)!!.orders.single().tipKzt)
        val edited = json.replace("\"tipKzt\":\"75\"", "\"tipKzt\":\"1575\"")
        val read = CashierLedgerJson.decode(edited)!!.orders.single()
        assertNull(read.tipKzt)
        assertEquals(order.amountKzt, read.amountKzt)
        // a ledger saved before tips has none
        assertNull(CashierLedgerJson.decode(CashierLedgerJson.encode(issue("1500", null)!!.first))!!.orders.single().tipKzt)
    }

    @Test
    fun theZReportHasTheTipJustBeforeTheMinedColumn() {
        assertEquals("tip_kzt", CashierZReport.HEADER[CashierZReport.HEADER.size - 2])
        assertEquals("product", CashierZReport.HEADER[CashierZReport.HEADER.size - 3])
        val order = issue("1575", "75")!!.second
        val state = CashierMatch.state(order, emptyList(), 1000, tipHeight = 101)
        val row = CashierZReport.orderRecord(state)
        assertEquals(CashierZReport.HEADER.size, row.size)
        assertEquals("75", row[CashierZReport.HEADER.indexOf("tip_kzt")])
        assertEquals("1575", row[CashierZReport.HEADER.indexOf("amount_kzt")])
        assertEquals("", CashierZReport.orderRecord(CashierMatch.state(issue("1500", null)!!.second, emptyList(), 1000, tipHeight = 101))[CashierZReport.HEADER.indexOf("tip_kzt")])
    }

    @Test
    fun theVoiceAndTheReceiptTellTheTotalAndTheReceiptTheTip() {
        val order = issue("1575", "75")!!.second
        val payment = OrderPayment("a".repeat(64), order.shop, order.code, order.amountZec, true, 1_766_131_500L, 105L, false)
        val state = CashierMatch.state(order, listOf(payment), 1000, tipHeight = 105)
        assertTrue(state.settled)
        assertEquals(CashierVoice.sentence(kzt("1575"), VoiceLanguage.En), CashierVoice.forOrder(state, VoiceLanguage.En))
        val words = CashierReceipt.Words("Receipt", { "Order #$it" }, { "Paid: $it" }, { "Tx: $it" }, { "Mined: $it" }, tip = { "Tip: $it" })
        val receipt = CashierReceipt.text(state, words, { "${it.toPlainString()} ₸" }, { "$it ZEC" }, ZoneId.of("UTC"))!!.lines()
        assertEquals("1575 ₸ · ${order.amountZec} ZEC", receipt[2])
        assertEquals("Tip: 75 ₸", receipt[3])
    }
}
