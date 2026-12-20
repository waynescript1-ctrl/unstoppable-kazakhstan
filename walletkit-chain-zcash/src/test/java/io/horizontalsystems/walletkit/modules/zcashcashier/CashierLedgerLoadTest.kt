package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.math.BigDecimal
import java.time.ZoneId

/**
 * A ledger file that is cut short, edited or written by something else: it is read whole, or it
 * is not read at all and the store keeps it aside as `.damaged` and says so. It is never read
 * as other numbers than the ones it holds, never read with an order quietly left out when it is
 * not clear which order is the real one, and it never crashes the screen or the Z-report.
 */
class CashierLedgerLoadTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val rate = BigDecimal("250000")

    private fun issue(l: CashierLedger, code: String, now: Long = NOW) =
        l.issue(BigDecimal("5000"), rate, code, now, HEIGHT)!!.first

    private val three = listOf("7KQ2M9XD", "05VA0QHP", "3HJ8W2NC")
        .fold(CashierLedger(shop = SHOP)) { l, code -> issue(l, code) }
        .withProduct("Құрт", "800")!!
        .withMinimum("100")!!

    private val text = CashierLedgerJson.encode(three)

    @Test
    fun aFileCutShortAnywhereIsNotReadAndNeverThrows() {
        assertEquals(three, CashierLedgerJson.decode(text))
        for (n in text.indices) {
            assertNull(text.substring(0, n), CashierLedgerJson.decode(text.substring(0, n)))
        }
    }

    @Test
    fun aFieldOfTheWrongTypeIsRefusedNeverReadAsAnotherValue() {
        val one = CashierLedgerJson.encode(issue(CashierLedger(shop = SHOP), "7KQ2M9XD"))
        val edits = listOf(
            // a number past Int would wrap to order 2, a fraction would be cut to order 1
            "\"number\":1," to "\"number\":4294967298,",
            "\"number\":1," to "\"number\":1.5,",
            "\"number\":1," to "\"number\":true,",
            "\"number\":1," to "\"number\":null,",
            "\"number\":1," to "\"number\":{},",
            "\"number\":1," to "\"number\":[1],",
            "\"version\":1," to "\"version\":1.9,",
            "\"nextNumber\":2," to "\"nextNumber\":2.5,",
            "\"nextNumber\":2," to "\"nextNumber\":4294967298,",
            "\"issuedAt\":$NOW," to "\"issuedAt\":$NOW.5,",
            // one past Long would wrap to the earliest second there is
            "\"issuedAt\":$NOW," to "\"issuedAt\":9223372036854775808,",
            "\"issuedHeight\":$HEIGHT" to "\"issuedHeight\":$HEIGHT.5",
            "\"code\":\"7KQ2M9XD\"" to "\"code\":[\"7KQ2M9XD\"]",
            "\"shop\":\"$SHOP\",\"nextNumber\"" to "\"shop\":[\"$SHOP\"],\"nextNumber\"",
            "\"amountKzt\":\"5000\"" to "\"amountKzt\":{}",
        )
        for ((from, to) in edits) {
            assertTrue(from, one.contains(from))
            assertNull(to, CashierLedgerJson.decode(one.replace(from, to)))
        }
    }

    @Test
    fun twoDifferentOrdersWithOneCodeOrOneNumberAreNotReadAsOne() {
        val sameCode = text.replace("\"code\":\"05VA0QHP\"", "\"code\":\"7KQ2M9XD\"")
        val sameNumber = text.replace("\"number\":2,", "\"number\":1,")
        assertNull(CashierLedgerJson.decode(sameCode))
        assertNull(CashierLedgerJson.decode(sameNumber))
        // the same order written twice loses nothing: it is read once
        val first = ORDER.find(text)!!.value
        val twice = text.replace(first, "$first,$first")
        assertEquals(three, CashierLedgerJson.decode(twice))
    }

    @Test
    fun anOrderNumberGapIsReadWholeAndTheCounterGoesPastIt() {
        val gap = text.replace("\"number\":3,", "\"number\":7,")
        val read = CashierLedgerJson.decode(gap)!!
        assertEquals(listOf(1, 2, 7), read.orders.map { it.number })
        assertEquals(8, read.nextNumber)
        assertEquals(8, issue(read, "Q4RT6YZ0").orders.last().number)
        // orders pruned from the start leave a gap below: the counter keeps counting
        val pruned = CashierLedgerJson.decode(CashierLedgerJson.encode(three.copy(orders = three.orders.drop(2))))!!
        assertEquals(4, pruned.nextNumber)
    }

    @Test
    fun anOrderIssuedInTheFutureIsKeptAndOnTheBookWhileOpen() {
        val ahead = NOW + 365 * DAY
        val ledger = issue(issue(CashierLedger(shop = SHOP), "7KQ2M9XD"), "05VA0QHP", ahead)
        val read = CashierLedgerJson.decode(CashierLedgerJson.encode(ledger))!!
        assertEquals(ledger, read)
        assertFalse(read.clockLooksAhead(NOW))
        assertEquals(read, read.pruneAt(NOW))
        val book = CashierDay.book(read, emptyList(), NOW, ALMATY, HEIGHT + 1)
        assertEquals(listOf(1, 2), book.orders.map { it.order.number }.sorted())
        assertNotNull(CashierZReport.build(book))
    }

    @Test
    fun anIssueTimeNoClockCanShowIsDroppedAndTheZReportStillBuilds() {
        val two = CashierLedgerJson.encode(issue(issue(CashierLedger(shop = SHOP), "7KQ2M9XD"), "05VA0QHP", NOW + 60))
        for (bad in listOf(Long.MAX_VALUE, 31_556_889_864_403_199L, Long.MIN_VALUE, -1L)) {
            val read = CashierLedgerJson.decode(two.replace("\"issuedAt\":${NOW + 60},", "\"issuedAt\":$bad,"))!!
            assertEquals(bad.toString(), listOf(1), read.orders.map { it.number })
            assertEquals(3, read.nextNumber)
            CashierZReport.build(CashierDay.book(read, emptyList(), NOW, ALMATY, HEIGHT + 1))
        }
    }

    @Test
    fun theStoreKeepsAFileItCannotReadAsideAndStartsANewLedger() {
        for (bad in listOf(text.substring(0, text.length / 2), text.replace("\"code\":\"05VA0QHP\"", "\"code\":\"7KQ2M9XD\""))) {
            val filesDir = tmp.newFolder()
            File(filesDir, "cashier").mkdirs()
            File(filesDir, "cashier/account-1.json").writeText(bad)
            val store = CashierLedgerStore(filesDir, "account-1")
            assertEquals(CashierLedger(), store.load())
            assertTrue(store.damaged)
            assertEquals(bad, File(filesDir, "cashier/account-1.json.damaged").readText())
            // what the cashier does next never overwrites the file kept aside
            store.save(issue(CashierLedger(shop = SHOP), "Q4RT6YZ0"))
            assertEquals(bad, File(filesDir, "cashier/account-1.json.damaged").readText())
        }
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val NOW = 1_766_000_000L
        const val DAY = 86_400L
        const val HEIGHT = 3_000_000L
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
        val ORDER = Regex("\\{\"number\":1,[^{}]*\\}")
    }
}
