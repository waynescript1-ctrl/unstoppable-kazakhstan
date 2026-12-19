package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The fee hint under the invoice QR: the app has no ZIP-317 fee constant of its own (the fee comes
 * from the SDK's proposal in the payer's wallet), so the hint names no number, in every language.
 * The invoice amount itself is what arrives: the payer's wallet adds the fee on top.
 */
class CashierFeeHintTest {
    private val res = File("../walletkit/src/main/res")
    private val locales = listOf("values", "values-ru", "values-kk", "values-de", "values-es", "values-fr", "values-pt-rBR", "values-tr", "values-fa", "values-zh", "values-ko")

    private fun hint(dir: String): String? =
        Regex("<string name=\"Zcash_Cashier_FeeHint\">([^<]*)</string>").find(File(res, "$dir/strings.xml").readText())?.groupValues?.get(1)

    @Test
    fun theFeeHintIsInEveryLanguageAndNamesNoAmount() {
        assertEquals(11, locales.size)
        locales.forEach { dir ->
            val text = hint(dir)
            assertTrue(dir, !text.isNullOrBlank())
            assertFalse("$dir: $text", text!!.any { Character.isDigit(it) })
        }
    }

    @Test
    fun theFeeDoesNotChangeTheInvoiceAmountOrLabel() {
        val order = ShopOrder(1, "dukeni-almaty", "7KQ2M9XD", java.math.BigDecimal("1500"), java.math.BigDecimal("250000"), java.math.BigDecimal("0.006"), 0, 900, 100)
        assertEquals("dukeni-almaty #1", CashierInvoice.label(order))
        val uri = CashierInvoice.uri("ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez", order)!!
        assertTrue(uri.contains("amount=0.006&"))
    }
}
