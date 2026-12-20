package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CashierVoiceTest {
    private val order = ShopOrder(42, "dukeni-almaty", "7KQ2M9XD", BigDecimal("1500"), BigDecimal("250000"), BigDecimal("0.006"), 0, 900)

    private fun paid(zec: String = "0.006", time: Long = 10, confirmed: Boolean = true) =
        CashierMatch.state(order, listOf(OrderPayment("ab12cd34ef", order.shop, order.code, BigDecimal(zec), confirmed, time)), 100)

    private fun voice(language: String, network: Boolean = false, installed: Boolean = true) = VoiceOption(language, network, installed)

    @Test
    fun theSentencesOfTheExamples() {
        assertEquals("Төлем қабылданды. Бір мың бес жүз теңге.", CashierVoice.forOrder(paid(), VoiceLanguage.Kk))
        assertEquals("Оплата получена. Тысяча пятьсот тенге.", CashierVoice.forOrder(paid(), VoiceLanguage.Ru))
        assertEquals("Payment received. One thousand five hundred tenge.", CashierVoice.forOrder(paid(), VoiceLanguage.En))
    }

    @Test
    fun theAmountIsRoundedToTheWholeTenge() {
        assertEquals("Payment received. One thousand two hundred fifty-one tenge.", CashierVoice.sentence(BigDecimal("1250.50"), VoiceLanguage.En))
        assertEquals("Payment received. One thousand two hundred fifty tenge.", CashierVoice.sentence(BigDecimal("1250.49"), VoiceLanguage.En))
        assertEquals("Оплата получена. Сто миллионов тенге.", CashierVoice.sentence(BigDecimal("100000000"), VoiceLanguage.Ru))
        assertNull(CashierVoice.sentence(BigDecimal("1000000000"), VoiceLanguage.En))
    }

    @Test
    fun anOverpaidOrderWhosePaymentIsMinedIsSaidWithTheInvoiceAmount() {
        val over = paid(zec = "0.008")
        assertEquals(OrderStatus.Overpaid, over.status)
        assertEquals("Payment received. One thousand five hundred tenge.", CashierVoice.forOrder(over, VoiceLanguage.En))
        VoiceLanguage.entries.forEach { assertNull(CashierVoice.forOrder(paid(zec = "0.008", confirmed = false), it)) }
        VoiceLanguage.entries.forEach { assertNull(CashierVoice.forOrder(paid(zec = "0.004"), it)) }
    }

    @Test
    fun anUnminedPaymentIsNeverSaidToBePaid() {
        val unmined = paid(confirmed = false)
        assertEquals(OrderStatus.Paid, unmined.status)
        assertTrue(unmined.awaitingConfirmation)
        VoiceLanguage.entries.forEach { assertNull(CashierVoice.forOrder(unmined, it)) }
    }

    @Test
    fun theInvoiceAmountIsSaidNotTheZecReceivedTurnedBackIntoTenge() {
        // 1 500.40 ₸ invoiced; 1 500.60 ₸ worth came in, within half a tenge: Paid
        val invoice = ShopOrder(7, "dukeni-almaty", "8ABCDEFG", BigDecimal("1500.40"), BigDecimal("250000"), BigDecimal("0.0060016"), 0, 900)
        val state = CashierMatch.state(invoice, listOf(OrderPayment("tx", invoice.shop, invoice.code, BigDecimal("0.0060024"), true, 10)), 100)
        assertEquals(OrderStatus.Paid, state.status)
        assertEquals(0, BigDecimal("1501").compareTo(state.paidKzt.setScale(0, java.math.RoundingMode.HALF_UP)))
        assertEquals("Payment received. One thousand five hundred tenge.", CashierVoice.forOrder(state, VoiceLanguage.En))
    }

    @Test
    fun zeroTengeIsNeverSaid() {
        assertNull(CashierVoice.sentence(BigDecimal.ZERO, VoiceLanguage.Kk))
        assertNull(CashierVoice.sentence(BigDecimal("0.49"), VoiceLanguage.Ru))
        assertEquals("Payment received. One tenge.", CashierVoice.sentence(BigDecimal("0.5"), VoiceLanguage.En))
        val tiny = ShopOrder(8, "dukeni-almaty", "9ABCDEFG", BigDecimal("0.40"), BigDecimal("250000"), BigDecimal("0.0000016"), 0, 900)
        val state = CashierMatch.state(tiny, listOf(OrderPayment("tx", tiny.shop, tiny.code, BigDecimal("0.0000016"), true, 10)), 100)
        assertEquals(OrderStatus.Paid, state.status)
        VoiceLanguage.entries.forEach { assertNull(CashierVoice.forOrder(state, it)) }
    }

    @Test
    fun onlyAPaidOrderIsSpoken() {
        assertNull(CashierVoice.forOrder(CashierMatch.state(order, emptyList(), 0), VoiceLanguage.En))
        assertNull(CashierVoice.forOrder(paid(zec = "0.003"), VoiceLanguage.En))
        // overpaid and mined counts as paid (it used to stay silent): the invoice amount is said
        assertEquals("Payment received. One thousand five hundred tenge.", CashierVoice.forOrder(paid(zec = "0.012"), VoiceLanguage.En))
        // paid after the invoice expired is still Paid
        val late = paid(time = 1000)
        assertTrue(late.late)
        assertEquals("Payment received. One thousand five hundred tenge.", CashierVoice.forOrder(late, VoiceLanguage.En))
    }

    @Test
    fun theVoiceSaysNothingButPaymentReceivedAndTheTengeAmount() {
        val state = paid()
        val address = "u1shopaddressexample"
        val memo = state.order.memo
        VoiceLanguage.entries.forEach { language ->
            val text = CashierVoice.forOrder(state, language)!!
            val secrets = listOf(
                address, memo, state.order.code, Aq1DonationMemo.displayCode(state.order.code), state.order.shop, "ab12cd34ef",
                state.order.number.toString(), "ZEC", "AQ1",
            )
            secrets.forEach { assertTrue("$language says $it", !text.contains(it, ignoreCase = true)) }
            assertTrue("$language: $text", text.none { it.isDigit() })
            val expected = language.sentence(1500)
            assertEquals(expected, text)
        }
    }

    @Test
    fun whatTheBuyerWroteTheProductAndTheTipAreNeverSaid() {
        // a sale with a product and a tip, paid by a transaction that also carries the buyer's own note
        val sale = ShopOrder(
            7, "dukeni-almaty", "05VA0QHP", BigDecimal("1650"), BigDecimal("250000"), BigDecimal("0.0066"),
            0, 900, 100, item = "Бауырсақ", tipKzt = BigDecimal("150"),
        )
        val note = "call me back zs1buyeraddress"
        val entry = MemoJournal.entry("ffee00112233", 105, 60, BigDecimal("0.0066"), listOf(sale.memo, note))
        val state = CashierMatch.book(listOf(sale), listOf(entry), sale.shop, 120, 0, tipHeight = 106).orders.single()
        assertTrue(state.settled)
        VoiceLanguage.entries.forEach { language ->
            val text = CashierVoice.forOrder(state, language)!!
            assertEquals(language.sentence(1650), text)
            listOf("call", "zs1", "buyer", "Бауырсақ", "ffee00", "05VA").forEach { assertTrue("$language says $it", !text.contains(it, ignoreCase = true)) }
        }
    }

    @Test
    fun theAppLanguageWinsWhenItHasAVoice() {
        val all = listOf(voice("en"), voice("ru"), voice("kk"))
        assertEquals(VoiceLanguage.Ru, CashierVoice.pick("ru", all))
        assertEquals(VoiceLanguage.En, CashierVoice.pick("en", all))
        assertEquals(VoiceLanguage.Kk, CashierVoice.pick("kk", all))
    }

    @Test
    fun languageTagsAreComparedWithoutCase() {
        // an engine may list its voice as "RU", a language may be passed as "Kk": the same language
        assertEquals(VoiceLanguage.Ru, CashierVoice.pick("Ru", listOf(voice("kk"), voice("RU"))))
        assertEquals(VoiceLanguage.Kk, CashierVoice.pick("KK", listOf(voice("en"), voice("Kk"))))
    }

    @Test
    fun otherwiseKazakhThenRussianThenEnglish() {
        assertEquals(VoiceLanguage.Kk, CashierVoice.pick("de", listOf(voice("en"), voice("ru"), voice("kk"))))
        assertEquals(VoiceLanguage.Ru, CashierVoice.pick("de", listOf(voice("en"), voice("ru"))))
        assertEquals(VoiceLanguage.En, CashierVoice.pick("de", listOf(voice("en"), voice("de"))))
        // the app in English, but no English voice: Kazakh first
        assertEquals(VoiceLanguage.Kk, CashierVoice.pick("en", listOf(voice("ru"), voice("kk"))))
    }

    @Test
    fun aVoiceThatNeedsTheNetworkOrIsNotInstalledDoesNotCount() {
        assertEquals(VoiceLanguage.En, CashierVoice.pick("kk", listOf(voice("kk", network = true), voice("en"))))
        assertEquals(VoiceLanguage.Ru, CashierVoice.pick("kk", listOf(voice("kk", installed = false), voice("ru"))))
        assertNull(CashierVoice.pick("kk", listOf(voice("kk", network = true), voice("de"))))
        assertNull(CashierVoice.pick("en", emptyList()))
    }
}
