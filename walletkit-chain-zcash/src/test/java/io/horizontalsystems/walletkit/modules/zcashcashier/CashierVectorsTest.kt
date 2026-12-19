package io.horizontalsystems.walletkit.modules.zcashcashier

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Every case of `cashierVectors.json`: memo build and parse, tenge to ZEC, and order matching. */
class CashierVectorsTest {

    private val vectors: JsonObject by lazy {
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream("cashierVectors.json")) { "vectors not found" }
        JsonParser.parseString(stream.readBytes().toString(Charsets.UTF_8)).asJsonObject
    }

    private fun cases(name: String): List<JsonObject> = vectors.getAsJsonArray(name).map { it.asJsonObject }

    private fun JsonObject.str(key: String): String? = get(key)?.takeUnless(JsonElement::isJsonNull)?.asString

    private fun assertSame(expected: String?, actual: BigDecimal?, message: String) {
        if (expected == null) {
            assertNull(message, actual)
        } else {
            assertTrue("$message: $actual", actual != null && actual.compareTo(BigDecimal(expected)) == 0)
        }
    }

    @Test
    fun theFileHoldsEveryGroup() {
        assertTrue(cases("memos").size >= 5)
        assertTrue(cases("parse").size >= 10)
        assertTrue(cases("amounts").size >= 5)
        assertTrue(cases("matching").size >= 10)
    }

    @Test
    fun memosAreBuiltAsTheVectorsWriteThem() {
        cases("memos").forEach { case ->
            val memo = OrderMemo.build(case.str("shop")!!, case.str("code")!!, case.get("number").asInt, BigDecimal(case.str("amountKzt")))
            assertEquals(case.str("memo"), memo)
        }
    }

    @Test
    fun builtMemosReadBack() {
        cases("memos").forEach { case ->
            val parts = OrderMemo.parse(case.str("memo")!!)!!
            assertEquals(case.str("shop"), parts.shop)
            assertEquals(case.str("code"), parts.code)
            assertEquals(case.get("number").asInt, parts.number)
        }
    }

    @Test
    fun memosParseAsTheVectorsSay() {
        cases("parse").forEach { case ->
            val memo = case.str("memo")!!
            val parts = OrderMemo.parse(memo)
            val shop = case.str("shop")
            if (shop == null) {
                assertNull(memo, parts)
            } else {
                assertEquals(memo, shop, parts?.shop)
                assertEquals(memo, case.str("code"), parts?.code)
                assertEquals(memo, case.get("number").takeUnless(JsonElement::isJsonNull)?.asInt, parts?.number)
                assertSame(case.str("amountKzt"), parts?.amountKzt, memo)
            }
        }
    }

    @Test
    fun theJournalReadsEveryInvoiceMemoAsADonationOfTheShop() {
        cases("memos").forEach { case ->
            val entry = MemoJournal.entry("tx", 1, 1, BigDecimal.ONE, listOf(case.str("memo")!!))
            assertEquals(case.str("shop"), MemoJournal.campaign(entry))
            assertEquals(case.str("code"), MemoJournal.donorCode(entry))
        }
    }

    @Test
    fun amountsAndTolerances() {
        cases("amounts").forEach { case ->
            val kzt = BigDecimal(case.str("kzt"))
            val rate = BigDecimal(case.str("rate"))
            assertSame(case.str("zec"), CashierAmount.zecFor(kzt, rate), "zec of $kzt at $rate")
            assertSame(case.str("tolerance"), CashierAmount.tolerance(rate), "tolerance at $rate")
        }
    }

    @Test
    fun ordersEndInTheStatusTheVectorsSay() {
        cases("matching").forEach { case ->
            val name = case.str("name")!!
            val orders = case.getAsJsonArray("orders").map { it.asJsonObject }.map { o ->
                val kzt = BigDecimal(o.str("kzt"))
                val rate = BigDecimal(o.str("rate"))
                ShopOrder(o.get("number").asInt, SHOP, o.str("code")!!, kzt, rate, CashierAmount.zecFor(kzt, rate)!!, ISSUED, ISSUED + CashierLedger.TTL_SECONDS)
            }
            val entries = case.getAsJsonArray("txs").map { it.asJsonObject }.map { tx ->
                MemoJournal.entry(
                    txId = tx.str("txid")!!,
                    minedHeight = 100,
                    timestamp = ISSUED + 30,
                    amount = BigDecimal(tx.str("amount")),
                    rawMemos = tx.getAsJsonArray("memos").map { it.asString },
                    incoming = tx.get("incoming")?.asBoolean ?: true,
                    memoValues = tx.getAsJsonArray("values")?.map { BigDecimal(it.asString) }.orEmpty(),
                )
            }
            val book = CashierMatch.book(orders, entries, SHOP, now = ISSUED + 60, since = ISSUED - 3600)
            val expected = case.getAsJsonObject("expect").entrySet().associate { it.key.toInt() to it.value.asString }
            assertEquals(name, expected, book.orders.associate { it.order.number to it.status.name })
            val unmatched = case.getAsJsonArray("unmatched").map { it.asJsonArray.let { pair -> pair[0].asString to pair[1].asString } }
            assertEquals(name, unmatched, book.unmatched.map { it.txId to it.reason.name })
        }
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
    }
}
