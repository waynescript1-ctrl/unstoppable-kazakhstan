package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId

/**
 * The Z-report of a day without sales is still a file an accountant can open: on a day without
 * orders, the header alone, `records: 0`, zero totals and its hash; on a day whose orders all
 * expired unpaid, one `expired` row each with nothing paid, and the totals still zero.
 */
class CashierZReportEmptyDayTest {
    private val rate = BigDecimal("250000")
    private val empty = CashierLedger(shop = SHOP)
    private val date = CashierDay.of(ISSUED, ALMATY)

    private fun assertZero(value: BigDecimal) = assertEquals(0, BigDecimal.ZERO.compareTo(value))

    @Test
    fun aDayWithoutOrdersIsTheHeaderAloneWithZeroTotals() {
        val book = CashierDay.book(empty, emptyList(), ISSUED, ALMATY, HEIGHT)
        assertTrue(book.orders.isEmpty() && book.unmatched.isEmpty())

        val csv = CashierZReport.build(book)
        assertEquals(CashierZReport.HEADER.joinToString(",") + "\r\n", csv)
        assertEquals("records: 0 (orders: 0, unmatched: 0)", CashierZReport.recordsLine(book))
        val bytes = MemoJournalExport.bytes(csv)
        assertTrue(MemoJournalExport.sha256(bytes).matches(Regex("[0-9a-f]{64}")))

        val summary = CashierZReport.daySummary(book, empty, emptyList(), date, ALMATY)
        assertEquals(listOf(0, 0, 0, 0), listOf(summary.orders, summary.paidOrders, summary.waitingOrders, summary.unmatched))
        assertZero(summary.paidZec)
        assertZero(summary.paidKzt)
        assertZero(summary.unmatchedZec)
        assertNull(summary.hours)
        assertEquals(CashierReconciliation(), summary.reconciliation)

        val qr = CashierShiftQr.of(SHOP, date, book)
        assertTrue(qr, qr.contains("orders: 0") && qr.contains("total_kzt: 0") && qr.contains("total_zec: 0"))
        assertFalse(qr, qr.contains("first_order"))
    }

    @Test
    fun aDayOfExpiredOrdersListsThemWithNothingPaid() {
        val (withOne, first) = empty.issue(BigDecimal("5000"), rate, "7KQ2M9XD", ISSUED, HEIGHT)!!
        val (ledger, second) = withOne.issue(BigDecimal("2500"), rate, "05VA0QHP", ISSUED + 60, HEIGHT)!!
        val later = ISSUED + 3_600
        val tip = HEIGHT + CashierLedger.EXPIRY_BLOCKS + 10
        val book = CashierDay.book(ledger, emptyList(), later, ALMATY, tip)
        assertEquals(listOf(OrderStatus.Expired, OrderStatus.Expired), book.orders.map { it.status })

        val rows = CashierZReport.build(book).split("\r\n").filter { it.isNotEmpty() }
        assertEquals(3, rows.size)
        val header = CashierZReport.HEADER
        for ((row, order) in rows.drop(1).zip(listOf(first, second))) {
            val cells = row.split(",")
            assertEquals(header.size, cells.size)
            val cell = { name: String -> cells[header.indexOf(name)] }
            assertEquals(order.number.toString(), cell("order"))
            assertEquals("expired", cell("status"))
            assertEquals("0", cell("paid_zec"))
            assertEquals("", cell("paid_kzt_at_issue_rate"))
            assertEquals("", cell("confirmed"))
            assertEquals("", cell("txids"))
            assertEquals("0", cell("mined_zec"))
        }
        assertEquals("records: 2 (orders: 2, unmatched: 0)", CashierZReport.recordsLine(book))

        val summary = CashierZReport.daySummary(book, ledger, emptyList(), date, ALMATY)
        assertEquals(listOf(2, 0, 0, 0), listOf(summary.orders, summary.paidOrders, summary.waitingOrders, summary.unmatched))
        assertZero(summary.paidZec)
        assertZero(summary.paidKzt)
        // the day had orders, so the screen and the QR still say when the first and last were issued
        assertNotNull(summary.hours)
        val qr = CashierShiftQr.of(SHOP, date, book, summary.hours)
        assertTrue(qr, qr.contains("orders: 2") && qr.contains("paid: 0") && qr.contains("total_zec: 0"))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val HEIGHT = 3_000_000L
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
    }
}
