package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.math.BigDecimal

/**
 * docs/CASHIER.md#known-limits and #security: the payment-detection side under a hostile or
 * unlucky chain and phone. Listings in any order, the same transaction listed twice, a reorg, a
 * memo written in another case, look-alike codes, the expiry block, a rate that moved, another
 * wallet and a deleted one.
 */
class CashierDetectionAdversarialTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val rate = BigDecimal("250000")
    private val first = order(1, "7KQ2M9XD")
    private val second = order(2, "7KQ2M9XE")
    private val expiry = HEIGHT + CashierLedger.EXPIRY_BLOCKS

    private fun order(number: Int, code: String) =
        ShopOrder(number, SHOP, code, BigDecimal("5000"), rate, BigDecimal("0.02"), ISSUED, ISSUED + 900, HEIGHT)

    private fun tx(id: String, memo: String, zec: String = "0.02", mined: Long? = HEIGHT + 2): MemoJournalEntry =
        MemoJournal.entry(id, mined, ISSUED + 30, BigDecimal(zec), listOf(memo))

    private fun book(entries: List<MemoJournalEntry>, tip: Long = HEIGHT + 3, orders: List<ShopOrder> = listOf(first, second)) =
        CashierMatch.book(orders, entries, SHOP, ISSUED + 60, since = ISSUED, tipHeight = tip)

    private fun CashierBook.of(order: ShopOrder) = orders.single { it.order.number == order.number }

    private fun summary(b: CashierBook) = b.orders.map { Triple(it.order.number, it.status, it.settled) } to
        b.unmatched.map { it.txId }.sorted()

    @Test
    fun theOrderOfTheListingNeverChangesTheBook() {
        val entries = listOf(
            tx("a", first.memo, "0.01"),
            tx("b", first.memo, "0.01", mined = null),
            tx("c", second.memo, "0.03"),
            tx("d", "AQ1|$SHOP|ZZZZZZZZ|#9 1 KZT"),
            tx("e", "thanks"),
        )
        val expected = summary(book(entries))
        permutations(entries).forEach { assertEquals(expected, summary(book(it))) }
        assertEquals(OrderStatus.Paid, book(entries).of(first).status)
        assertFalse(book(entries).of(first).settled)
        assertEquals(OrderStatus.Overpaid, book(entries).of(second).status)
    }

    @Test
    fun aTransactionListedTwiceCountsOnceAndAnUnminedCopyIsNeverCalledMined() {
        // a rescan lists the same transaction again: still one payment
        val twice = book(listOf(tx("a", first.memo), tx("a", first.memo))).of(first)
        assertEquals(OrderStatus.Paid, twice.status)
        assertEquals(1, twice.payments.size)
        // read once mined and once unmined (a reorg between two readings): not settled, whatever the order
        val mined = tx("a", first.memo, mined = HEIGHT + 2)
        val unmined = tx("a", first.memo, mined = null)
        listOf(listOf(mined, unmined), listOf(unmined, mined)).forEach {
            val s = book(it).of(first)
            assertEquals(OrderStatus.Paid, s.status)
            assertFalse(s.settled)
            assertTrue(s.awaitingConfirmation)
        }
        // in two blocks: the higher one is kept, whatever the order, so expiry is judged the same way
        val early = tx("a", first.memo, mined = expiry)
        val late = tx("a", first.memo, mined = expiry + 1)
        assertEquals(book(listOf(early, late), tip = expiry + 2).of(first), book(listOf(late, early), tip = expiry + 2).of(first))
        assertTrue(book(listOf(early, late), tip = expiry + 2).of(first).late)
    }

    @Test
    fun aReorgThatRemovesTheNoteTakesTheOrderBackFromPaid() {
        val paid = book(listOf(tx("a", first.memo))).of(first)
        assertTrue(paid.settled)
        // the note dropped out: nothing is kept from the earlier reading
        assertEquals(OrderStatus.Waiting, book(emptyList()).of(first).status)
        assertEquals(OrderStatus.Expired, book(emptyList(), tip = expiry).of(first).status)
        // back in the mempool: paid in full, but no longer settled
        val back = book(listOf(tx("a", first.memo, mined = null))).of(first)
        assertFalse(back.settled)
        assertTrue(back.awaitingConfirmation)
    }

    @Test
    fun aMemoInAnotherCaseWithSpacesOrLookAlikeLettersPaysTheSameOrderOnly() {
        val order = order(3, "70Q2M9XD")
        listOf(
            " aq1 | Dukeni-Almaty | 70q2-m9xd | #3 5000 KZT ",
            "AQ1|DUKENI-ALMATY|7OQ2M9XD|#3 5000 KZT",
        ).forEach { memo ->
            val b = book(listOf(tx("a", memo)), orders = listOf(order, first))
            assertEquals(OrderStatus.Paid, b.of(order).status)
            assertEquals(OrderStatus.Waiting, b.of(first).status)
        }
    }

    @Test
    fun codesOneCharacterApartAreNeverConfused() {
        val b = book(listOf(tx("a", second.memo)))
        assertEquals(OrderStatus.Waiting, b.of(first).status)
        assertEquals(OrderStatus.Paid, b.of(second).status)
        // a letter outside the code alphabet never makes a code of the ledger
        listOf("7KQ2M9XO", "7KQ2M9XI", "7KQ2M9XL", "7KQ2M9XU").forEach { assertFalse(Aq1DonationMemo.isDonorCode(it)) }
    }

    @Test
    fun aNoteMinedExactlyAtTheExpiryHeightIsOnTimeAndOneBlockLaterIsLate() {
        val atExpiry = book(listOf(tx("a", first.memo, mined = expiry)), tip = expiry).of(first)
        assertEquals(OrderStatus.Paid, atExpiry.status)
        assertTrue(atExpiry.settled)
        assertFalse(atExpiry.late)
        val after = book(listOf(tx("a", first.memo, mined = expiry + 1)), tip = expiry + 1).of(first)
        assertTrue(after.settled)
        assertTrue(after.late)
        // unmined while the tip already is at the expiry height: it can only be mined late
        assertTrue(book(listOf(tx("a", first.memo, mined = null)), tip = expiry).of(first).late)
    }

    @Test
    fun aRateThatMovedAfterIssueChangesNothing() {
        // the price halved since issue: what the order asks and what it counts are still at its own rate
        val s = book(listOf(tx("a", first.memo, "0.02"))).of(first)
        assertEquals(OrderStatus.Paid, s.status)
        assertEquals(0, BigDecimal("5000").compareTo(s.paidKzt))
        // the ZEC of 5000 ₸ at today's halved rate is twice as much: Overpaid, never a new price
        assertEquals(OrderStatus.Overpaid, book(listOf(tx("a", first.memo, "0.04"))).of(first).status)
    }

    @Test
    fun anotherWalletNeverSeesThisWalletsOrders() {
        val filesDir = tmp.newFolder("files")
        val ledger = CashierLedger().withShop(SHOP).issue(BigDecimal("5000"), rate, "7KQ2M9XD", ISSUED, HEIGHT)!!.first
        CashierLedgerStore(filesDir, "wallet-a").save(ledger)
        assertEquals(emptyList<ShopOrder>(), CashierLedgerStore(filesDir, "wallet-b").load().orders)
        assertEquals(1, CashierLedgerStore(filesDir, "wallet-a").load().orders.size)
    }

    @Test
    fun aCashierStillOpenOnADeletedWalletNeverWritesItsOrdersBack() {
        val filesDir = tmp.newFolder("files")
        val open = CashierLedgerStore(filesDir, "wallet-a")
        val ledger = CashierLedger().withShop(SHOP).issue(BigDecimal("5000"), rate, "7KQ2M9XD", ISSUED, HEIGHT)!!.first
        open.save(ledger)
        CashierLedgerStore.clearAccount(filesDir, "wallet-a", NoVoice)
        // the screen issues or edits after the wallet was deleted: refused, nothing on disk
        assertThrows(IOException::class.java) { open.save(ledger) }
        assertFalse(File(filesDir, "cashier/wallet-a.json").exists())
        assertEquals(emptyList<File>(), File(filesDir, "cashier").listFiles().orEmpty().toList())
        // another wallet in the same folder still saves
        CashierLedgerStore(filesDir, "wallet-b").save(ledger)
        assertTrue(File(filesDir, "cashier/wallet-b.json").exists())
    }

    private object NoVoice : CashierVoiceSettings {
        override fun isOn(shop: String) = true
        override fun set(shop: String, on: Boolean) = Unit
        override fun forget(shop: String) = Unit
    }

    private fun <T> permutations(list: List<T>): List<List<T>> =
        if (list.size <= 1) {
            listOf(list)
        } else {
            list.indices.flatMap { i -> permutations(list.take(i) + list.drop(i + 1)).map { listOf(list[i]) + it } }
        }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
    }
}
