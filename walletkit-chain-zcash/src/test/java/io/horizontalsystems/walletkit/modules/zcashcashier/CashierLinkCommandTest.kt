package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.AddressUriParser
import io.horizontalsystems.walletkit.core.utils.AddressUriResult
import io.horizontalsystems.walletkit.entities.AddressUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.math.BigDecimal
import java.math.MathContext

/**
 * docs/LINK_CHECK.md: the payment links of cashierLinkExamples.tsv, read by the wallet's own
 * ZIP-321 parser and the cashier's link check, without an emulator. The orders are the live
 * orders #9 to #12 of docs/HOW_WE_TESTED.md; each link line says what the check must answer and,
 * for a link the wallet reads, its amount, memo and label.
 */
class CashierLinkCommandTest {
    private val rows = requireNotNull(javaClass.classLoader?.getResourceAsStream(FILE)) { "$FILE not found" }
        .bufferedReader(Charsets.UTF_8)
        .readLines()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .map { it.split('\t') }

    private val own = rows.single { it[0] == "own" }[1]
    private val orders = rows.filter { it[0] == "order" }.map(::order)
    private val remainders = rows.filter { it[0] == "remainder" }.associate { it[1].toInt() to BigDecimal(it[2]) }
    private val links = rows.filter { it[0] == "link" }.map(::example)

    private data class Example(val name: String, val verdict: String, val amount: String, val memo: String, val label: String, val uri: String)

    private fun order(row: List<String>): ShopOrder {
        val kzt = BigDecimal(row[3])
        val zec = BigDecimal(row[4])
        return ShopOrder(row[1].toInt(), SHOP, row[2], kzt, kzt.divide(zec, MathContext.DECIMAL64), zec, 0, EXPIRES)
    }

    private fun example(row: List<String>): Example {
        assertEquals(row.joinToString(" | "), LINK_COLUMNS, row.size)
        return Example(row[1], row[2], row[3], row[4], row[5], row[6])
    }

    private fun expected(verdict: String): CashierLinkCheck.Result {
        val number = verdict.substringAfter(' ', "").toIntOrNull()
        return when (verdict.substringBefore(' ')) {
            "Matches" -> CashierLinkCheck.Result.Matches(requireNotNull(number))
            "Remainder" -> CashierLinkCheck.Result.Remainder(requireNotNull(number))
            "Changed" -> CashierLinkCheck.Result.Changed(requireNotNull(number))
            "NoOrder" -> CashierLinkCheck.Result.NoOrder
            "OtherAddress" -> CashierLinkCheck.Result.OtherAddress
            "NotALink" -> CashierLinkCheck.Result.NotALink
            else -> error("unknown verdict $verdict")
        }
    }

    @Test
    fun everyLinkGetsTheVerdictTheFileSays() {
        links.forEach { link ->
            assertEquals(link.name, expected(link.verdict), CashierLinkCheck.check(link.uri, own, orders, remainders))
        }
    }

    @Test
    fun everyLinkTheWalletReadsHasTheAmountMemoAndLabelTheFileSays() {
        links.filter { it.verdict != "NotALink" }.forEach { link ->
            val parsed = AddressUriParser(null, null).parse(link.uri) as? AddressUriResult.Uri
            assertNotNull(link.name, parsed)
            val uri = requireNotNull(parsed).addressUri
            val amount = (uri.amount as AddressUri.Amount.Decimals).value
            assertEquals(link.name, 0, amount.compareTo(BigDecimal(link.amount)))
            assertEquals(link.name, link.memo, uri.memo)
            assertEquals(link.name, link.label, uri.label)
        }
    }

    @Test
    fun theOrderLinksAreTheLinksTheCashierBuilds() {
        orders.forEach { order ->
            val inFile = links.single { it.verdict == "Matches ${order.number}" }
            assertEquals(inFile.name, order.memo, inFile.memo)
            assertEquals(inFile.name, CashierInvoice.uri(own, order), inFile.uri)
        }
    }

    @Test
    fun theFileHoldsFourOrdersOneRemainderAndTenLinksTheWalletRefuses() {
        assertEquals(listOf(9, 10, 11, 12), orders.map { it.number })
        assertEquals(1, links.count { it.verdict.startsWith("Remainder") })
        assertEquals(10, links.count { it.verdict == "NotALink" })
        assertEquals(19, links.size)
    }

    private companion object {
        const val FILE = "cashierLinkExamples.tsv"
        const val SHOP = "dukeni-almaty"
        const val EXPIRES = 900_000L
        const val LINK_COLUMNS = 7
    }
}
