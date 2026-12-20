package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.AddressUriParser
import io.horizontalsystems.walletkit.core.utils.AddressUriResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** docs/CASHIER.md#products: pick a product, its price fixes the order, its name goes into the label only. */
class CashierProductTest {
    private val address = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
    private val rate = BigDecimal("250000")
    private val shop = CashierLedger().withShop("dukeni-almaty")

    @Test
    fun aProductNameIsTrimmedAndKeptShortAndPlain() {
        assertEquals("Шұбат 1 л", CashierProducts.name("  Шұбат   1 л "))
        assertEquals("a".repeat(40), CashierProducts.name("a".repeat(40)))
        assertNull(CashierProducts.name("a".repeat(41)))
        assertNull(CashierProducts.name("   "))
        listOf("tea\u0000", "tea\u0007", "tea\u202Eaet", "te\u200Ba", "\u2066tea").forEach { assertNull(it, CashierProducts.name(it)) }
        // tag characters (outside the 16-bit range), fillers, separators, invisible operators
        listOf("tea\uDB40\uDC41", "te\u3164a", "te\u2028a", "te\u2062a", "tea\u180E").forEach { assertNull(it, CashierProducts.name(it)) }
    }

    @Test
    fun aLineBreakOrATabPastedInsideANameBecomesOneSpace() {
        // a name pasted from a note may carry a line break: one line on the button, not a refusal
        assertEquals("Шұбат 1 л", CashierProducts.name("Шұбат\n1 л"))
        assertEquals("Шұбат 1 л", CashierProducts.name("Шұбат\r\n\t1 л"))
    }

    @Test
    fun productsAreAddedWithAValidPriceAndADistinctName() {
        val one = CashierProducts.add(emptyList(), "Шұбат", "1 500")!!
        assertEquals(listOf(CashierProduct("Шұбат", BigDecimal("1500"))), one)
        assertNull(CashierProducts.add(one, "шұбат", "900"))
        assertNull(CashierProducts.add(one, "Бауырсақ", "0"))
        assertNull(CashierProducts.add(one, "Бауырсақ", "100000000.01"))
        assertNull(CashierProducts.add(one, "Бауырсақ", "abc"))
        val full = (1..CashierProducts.MAX).map { CashierProduct("p$it", BigDecimal.ONE) }
        assertNull(CashierProducts.add(full, "one more", "1"))
    }

    @Test
    fun aNameTakenInKazakhCapitalsOrWithMoreSpacesIsTheSameProduct() {
        // two buttons that read the same would sell at two prices
        val one = CashierProducts.add(emptyList(), "Шұбат 1 л", "1500")!!
        listOf("ШҰБАТ 1 Л", "  шұбат   1 л ", "Шұбат\n1 л").forEach { assertNull(it, CashierProducts.add(one, it, "900")) }
        assertEquals(2, CashierProducts.add(one, "Шұбат 2 л", "2900")!!.size)
    }

    @Test
    fun aTappedProductIssuesAnOrderAtItsPriceWithItsNameInTheLabelNotTheMemo() {
        val ledger = shop.withProduct("Шұбат 1 л", "1500")!!
        val product = ledger.products.single()
        val (_, order) = ledger.issue(product.priceKzt, rate, "7KQ2M9XD", NOW, HEIGHT, product.name)!!
        assertEquals(0, BigDecimal("1500").compareTo(order.amountKzt))
        assertEquals("Шұбат 1 л", order.item)
        assertEquals("AQ1|dukeni-almaty|7KQ2M9XD|#1 1500 KZT", order.memo)
        val uri = CashierInvoice.uri(address, order)!!
        val parsed = (AddressUriParser(null, null).parse(uri) as AddressUriResult.Uri).addressUri
        assertEquals("dukeni-almaty #1 · Шұбат 1 л", parsed.label)
        assertEquals(order.memo, parsed.memo)
        assertFalse(parsed.memo!!.contains("Шұбат"))
        // the invoice check reads it back as that order
        assertTrue(CashierInvoice.verified(uri, address, order))
    }

    @Test
    fun anOrderWithAnItemThatIsNoValidProductNameIsNotIssued() {
        assertNull(shop.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT, "tea\u202E"))
        assertNull(shop.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT, " tea"))
    }

    @Test
    fun productsAndItemsAreSavedWithTheLedgerAndRemoved() {
        val ledger = shop.withProduct("Шұбат", "1500")!!.withProduct("Бауырсақ", "300.5")!!
        val (issued, _) = ledger.issue(BigDecimal("1500"), rate, "7KQ2M9XD", NOW, HEIGHT, "Шұбат")!!
        assertEquals(issued, CashierLedgerJson.decode(CashierLedgerJson.encode(issued)))
        assertEquals(listOf("Бауырсақ"), issued.withoutProduct("Шұбат").products.map { it.name })
    }

    @Test
    fun aProductTamperedInTheFileIsDropped() {
        val text = CashierLedgerJson.encode(shop.withProduct("Шұбат", "1500")!!)
            .replace("\"priceKzt\":\"1500\"", "\"priceKzt\":\"-5\"")
        assertEquals(emptyList<CashierProduct>(), CashierLedgerJson.decode(text)!!.products)
    }

    @Test
    fun aDamagedProductInTheFileIsDroppedAloneAndTheOrdersAreKept() {
        val (sold, _) = shop.withProduct("Шұбат", "1500")!!.withProduct("Құрт", "800")!!
            .issue(BigDecimal("1500"), rate, "7KQ2M9XD", NOW, HEIGHT, "Шұбат")!!
        val text = CashierLedgerJson.encode(sold)
        // a price that is no number, a product without a name, a product that is not an object
        val damaged = listOf(
            text.replace("\"priceKzt\":\"1500\"", "\"priceKzt\":\"abc\""),
            text.replace("\"name\":\"Шұбат\",", ""),
            text.replace("{\"name\":\"Шұбат\",\"priceKzt\":\"1500\"}", "42"),
        )
        damaged.forEach { file ->
            val read = CashierLedgerJson.decode(file)!!
            assertEquals(sold.orders, read.orders)
            assertEquals(listOf(CashierProduct("Құрт", BigDecimal("800"))), read.products)
        }
        // products that are not a list at all: no products, every order kept
        val notAList = text.replace(Regex("\"products\":\\[.*]"), "\"products\":\"x\"")
        assertEquals(sold.orders, CashierLedgerJson.decode(notAList)!!.orders)
        assertEquals(emptyList<CashierProduct>(), CashierLedgerJson.decode(notAList)!!.products)
    }

    @Test
    fun anOrdersItemEditedInTheFileToHideCharactersIsDropped() {
        val (sold, _) = shop.issue(BigDecimal("1500"), rate, "7KQ2M9XD", NOW, HEIGHT, "Шұбат")!!
        val text = CashierLedgerJson.encode(sold)
        listOf("Шұ\\u202Eбат", "Шұбат\\u0007", "a".repeat(41)).forEach { bad ->
            val read = CashierLedgerJson.decode(text.replace("\"item\":\"Шұбат\"", "\"item\":\"$bad\""))!!
            assertNull(read.orders.single().item)
            assertEquals(sold.orders.single().code, read.orders.single().code)
        }
        assertEquals("Шұбат", CashierLedgerJson.decode(text)!!.orders.single().item)
    }

    @Test
    fun aProductEditedInTheFileBeyondWhatCouldBeAddedIsDropped() {
        val text = CashierLedgerJson.encode(shop.withProduct("Шұбат", "1500")!!.withProduct("Құрт", "800")!!)
        val edits = listOf(
            text.replace("\"priceKzt\":\"1500\"", "\"priceKzt\":\"0\""),
            text.replace("\"priceKzt\":\"1500\"", "\"priceKzt\":\"100000000.01\""),
            text.replace("\"name\":\"Шұбат\"", "\"name\":\"Шұ\\u202Eбат\""),
            text.replace("\"name\":\"Шұбат\"", "\"name\":\"${"a".repeat(41)}\""),
        )
        edits.forEach { file ->
            assertEquals(file, listOf(CashierProduct("Құрт", BigDecimal("800"))), CashierLedgerJson.decode(file)!!.products)
        }
    }

    @Test
    fun aPriceWithMoreThanTwoDecimalsInTheFileIsDroppedAndNeverIssued() {
        // the memo's note carries tenge to the tiyn; a price edited to a third decimal would make
        // the invoice ask for one amount and its memo name another
        val text = CashierLedgerJson.encode(shop.withProduct("Шұбат", "1500")!!.withProduct("Құрт", "800")!!)
            .replace("\"priceKzt\":\"1500\"", "\"priceKzt\":\"1500.555\"")
        assertEquals(listOf(CashierProduct("Құрт", BigDecimal("800"))), CashierLedgerJson.decode(text)!!.products)
        assertNull(shop.issue(BigDecimal("1500.555"), rate, "7KQ2M9XD", NOW, HEIGHT, "Шұбат"))
        // trailing zeros are no extra decimals
        assertEquals(BigDecimal("1500.500"), shop.issue(BigDecimal("1500.500"), rate, "7KQ2M9XD", NOW, HEIGHT)!!.second.amountKzt)
    }

    private companion object {
        const val NOW = 1_766_000_000L
        const val HEIGHT = 3_000_000L
    }
}
