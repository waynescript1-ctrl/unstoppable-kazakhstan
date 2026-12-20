package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * The whole sentences the cashier's voice says in Kazakh and Russian for amounts from one tenge
 * to 99 999 999: the right words, never a digit read out, never "null" or an empty amount; zero
 * tenge is not said at all. An invoice priced to the zatoshi (8 decimals of ZEC) is said by its
 * tenge only, never by its ZEC amount.
 */
class CashierSpokenAmountsTest {
    private fun said(kzt: String, language: VoiceLanguage) = CashierVoice.sentence(BigDecimal(kzt), language)

    @Test
    fun kazakhSentences() = check(
        VoiceLanguage.Kk,
        "1" to "Төлем қабылданды. Бір теңге.",
        "11" to "Төлем қабылданды. Он бір теңге.",
        "21" to "Төлем қабылданды. Жиырма бір теңге.",
        "100" to "Төлем қабылданды. Жүз теңге.",
        "1000" to "Төлем қабылданды. Бір мың теңге.",
        "21500" to "Төлем қабылданды. Жиырма бір мың бес жүз теңге.",
        "1000000" to "Төлем қабылданды. Бір миллион теңге.",
        "99999999" to "Төлем қабылданды. Тоқсан тоғыз миллион тоғыз жүз тоқсан тоғыз мың тоғыз жүз тоқсан тоғыз теңге.",
    )

    @Test
    fun russianSentences() = check(
        VoiceLanguage.Ru,
        "1" to "Оплата получена. Один тенге.",
        "11" to "Оплата получена. Одиннадцать тенге.",
        "21" to "Оплата получена. Двадцать один тенге.",
        "100" to "Оплата получена. Сто тенге.",
        "1000" to "Оплата получена. Тысяча тенге.",
        "21500" to "Оплата получена. Двадцать одна тысяча пятьсот тенге.",
        "1000000" to "Оплата получена. Миллион тенге.",
        "99999999" to "Оплата получена. Девяносто девять миллионов девятьсот девяносто девять тысяч девятьсот девяносто девять тенге.",
    )

    @Test
    fun zeroTengeIsNotSaidInEitherLanguage() {
        listOf(VoiceLanguage.Kk, VoiceLanguage.Ru).forEach { language ->
            assertNull(said("0", language))
            assertNull(said("0.49", language))
        }
    }

    @Test
    fun anInvoicePricedToTheZatoshiIsSaidByItsTengeOnly() {
        // 30 864.20 ₸ at 250 000 ₸/ZEC is 0.1234568 ZEC; an invoice of 0.0025 ₸ is 1 zatoshi
        val order = ShopOrder(7, "dukeni-almaty", "7KQ2M9XD", BigDecimal("30864.20"), BigDecimal("250000"), BigDecimal("0.12345680"), 0, 900)
        val state = CashierMatch.state(order, listOf(OrderPayment("tx", order.shop, order.code, BigDecimal("0.12345680"), true, 10)), 100)
        assertEquals("Төлем қабылданды. Отыз мың сегіз жүз алпыс төрт теңге.", CashierVoice.forOrder(state, VoiceLanguage.Kk))
        assertEquals("Оплата получена. Тридцать тысяч восемьсот шестьдесят четыре тенге.", CashierVoice.forOrder(state, VoiceLanguage.Ru))
        val tiny = order.copy(amountKzt = BigDecimal("0.0025"), amountZec = BigDecimal("0.00000001"))
        val tinyPaid = CashierMatch.state(tiny, listOf(OrderPayment("tx", tiny.shop, tiny.code, BigDecimal("0.00000001"), true, 10)), 100)
        assertTrue(tinyPaid.settled)
        listOf(VoiceLanguage.Kk, VoiceLanguage.Ru).forEach { assertNull(CashierVoice.forOrder(tinyPaid, it)) }
    }

    private fun check(language: VoiceLanguage, vararg expected: Pair<String, String>) {
        expected.forEach { (kzt, sentence) ->
            val text = said(kzt, language)
            assertEquals("$language $kzt", sentence, text)
            assertTrue("$language $kzt: $text", text!!.none { it.isDigit() })
            listOf("null", "ZEC", "  ", " .").forEach { assertTrue("$language $kzt: $text", !text.contains(it)) }
        }
    }
}
