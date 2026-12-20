package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.math.BigDecimal

/** The cashier's refund book stays in one private file, apart from the ledgers, and is never overwritten when unreadable. */
class CashierRefundBookStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val order = ShopOrder(3, "dukeni-almaty", "7KQ2M9XD", BigDecimal("1500"), BigDecimal("250000"), BigDecimal("0.006"), 0, 900, 100)
    private val state = CashierMatch.state(
        order,
        listOf(OrderPayment("a", order.shop, order.code, BigDecimal("0.01"), true, 10, 105L)),
        60,
        tipHeight = 105,
    )
    private val book = (CashierRefundBook().request(state, BUYER, BigDecimal("0.004"), 1_000, SHOP_ADDRESS) as CashierRefundBook.Result.Ok).book

    private fun filesUnder(dir: File) = dir.walkTopDown().filter { it.isFile }.map { it.relativeTo(dir).path }.toList()

    @Test
    fun theBookIsOneFileOutsideTheLedgerFolder() {
        val filesDir = tmp.newFolder("files")
        val store = CashierRefundBookStore(filesDir, "account-1")
        assertEquals(CashierRefundBook(), store.load())
        assertTrue(store.save(book))
        assertEquals(listOf("cashier-refunds${File.separator}account-1.json"), filesUnder(filesDir))
        assertEquals(book, CashierRefundBookStore(filesDir, "account-1").load())
    }

    @Test
    fun anUnreadableBookIsNeverOverwritten() {
        val filesDir = tmp.newFolder("files")
        val file = File(filesDir, "cashier-refunds/account-1.json").apply { parentFile.mkdirs(); writeText("not json") }
        val store = CashierRefundBookStore(filesDir, "account-1")
        assertEquals(CashierRefundBook(), store.load())
        assertTrue(store.damaged)
        assertFalse(store.save(book))
        assertEquals("not json", file.readText())
    }

    @Test
    fun aDamagedBookRecordsNoRefundAndSaysItFailed() {
        val filesDir = tmp.newFolder("files")
        File(filesDir, "cashier-refunds/account-1.json").apply { parentFile.mkdirs(); writeText("not json") }
        val store = CashierRefundBookStore(filesDir, "account-1")
        val book = store.load()
        assertEquals(CashierRefund.Recorded.Failed, CashierRefund.record(state, book, BUYER, SHOP_ADDRESS, store::save))
    }

    @Test
    fun aBookLeftOnlyInTheTemporaryFileIsNotForgotten() {
        val filesDir = tmp.newFolder("files")
        // a save stopped after removing the old book and before renaming the new one
        File(filesDir, "cashier-refunds/account-1.json.tmp").apply { parentFile.mkdirs(); writeText(CashierRefundBookJson.encode(book)) }
        val store = CashierRefundBookStore(filesDir, "account-1")
        assertEquals(book, store.load())
        assertFalse(store.damaged)
        assertEquals(null, CashierRefund.extra(state, store.load()))
    }

    @Test
    fun aFractionalOrOverflowingNumberMakesTheBookDamagedNotWrapped() {
        val json = CashierRefundBookJson.encode(book)
        assertTrue(json.contains("\"id\":1,"))
        listOf(
            json.replace("\"id\":1,", "\"id\":1.5,"),
            json.replace("\"id\":1,", "\"id\":4294967297,"),
            json.replace("\"order\":3,", "\"order\":3.9,"),
            json.replace("\"id\":1,", "\"id\":2147483647,"),
        ).forEachIndexed { i, text ->
            val filesDir = tmp.newFolder("files$i")
            val file = File(filesDir, "cashier-refunds/account-1.json").apply { parentFile.mkdirs(); writeText(text) }
            val store = CashierRefundBookStore(filesDir, "account-1")
            assertEquals(CashierRefundBook(), store.load())
            assertTrue(store.damaged)
            assertFalse(store.save(book))
            assertEquals(text, file.readText())
        }
    }

    @Test
    fun deletingTheWalletDeletesItsBook() {
        val filesDir = tmp.newFolder("files")
        val store = CashierRefundBookStore(filesDir, "../account-1")
        store.save(book)
        store.deleteAll()
        assertEquals(emptyList<String>(), filesUnder(filesDir))
    }

    private companion object {
        const val SHOP_ADDRESS = "u1shopshopshopshopshopshopshopshop"
        const val BUYER = "u1qpzry9x8gf2tvdw0s3jn54khce6mua7lqpzry9x8gf2tvdw0s3jn54khce6mua7l"
    }
}
