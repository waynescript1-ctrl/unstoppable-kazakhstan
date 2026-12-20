package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

/**
 * A busy day: 1000 orders of mixed amounts at seven rates, each paid, some in two parts, some
 * overpaid, some late, some two by one transaction split by its outputs (a few with an output no
 * order memo names), and payments without an order next to them. The day's summary, the Z-report
 * file, the shift QR and the reconciliation all give the same money, to the zatoshi, as the
 * payments themselves.
 */
class CashierThousandOrdersTest {
    private val date = LocalDate.of(2026, 12, 19)
    private val dayStart = CashierDay.start(date, ALMATY)

    private class Day(val ledger: CashierLedger, val entries: List<MemoJournalEntry>, val paidZec: BigDecimal, val paidKzt: BigDecimal, val otherZec: BigDecimal, val other: Int)

    /** The day's payments as they are made, and the money they bring orders and no order. */
    private class Payments {
        val entries = mutableListOf<MemoJournalEntry>()
        var paidZec: BigDecimal = BigDecimal.ZERO
        var paidKzt: BigDecimal = BigDecimal.ZERO
        var otherZec: BigDecimal = BigDecimal.ZERO
        var other = 0

        fun paid(order: ShopOrder, zec: BigDecimal) {
            paidZec += zec
            paidKzt += CashierAmount.kztFor(zec, order.rateKztPerZec)
        }

        fun noOrder(zec: BigDecimal) {
            otherZec += zec
            other++
        }
    }

    private fun code(i: Int): String {
        var n = i
        val chars = CharArray(7) { '0' }
        for (k in 6 downTo 0) {
            chars[k] = CROCKFORD[n % 32]
            n /= 32
        }
        return "Z" + String(chars)
    }

    private fun issueAll(): Pair<CashierLedger, List<ShopOrder>> {
        var ledger = CashierLedger(shop = SHOP)
        val orders = (0 until COUNT).map { i ->
            val kzt = BigDecimal.valueOf(50_000L + (i * 7_919L) % 4_950_000L, 2)
            val rate = BigDecimal(250_000 + (i % 7) * 1_000)
            val (next, order) = ledger.issue(kzt, rate, code(i), dayStart + 600 + i * 80L, HEIGHT + i)!!
            ledger = next
            order
        }
        return ledger to orders
    }

    // order i of [orders] paid the way its last digit says
    private fun pay(i: Int, orders: List<ShopOrder>, p: Payments) {
        val o = orders[i]
        val at = o.issuedAt + 30
        val mined = o.issuedHeight!! + 1
        when (i % 10) {
            5 -> {
                val half = o.amountZec.divide(BigDecimal(2), 8, java.math.RoundingMode.DOWN)
                p.entries += MemoJournal.entry("a$i", mined, at, half, listOf(o.memo))
                p.entries += MemoJournal.entry("b$i", mined + 1, at + 60, o.amountZec - half, listOf(o.memo))
                p.paid(o, o.amountZec)
            }
            6 -> {
                val zec = o.amountZec + BigDecimal("0.0001")
                p.entries += MemoJournal.entry("t$i", mined, at, zec, listOf(o.memo))
                p.paid(o, zec)
            }
            // mined after the order's expiry height: late, still paid
            7 -> {
                p.entries += MemoJournal.entry("t$i", o.issuedHeight!! + CashierLedger.EXPIRY_BLOCKS + 1, at + 900, o.amountZec, listOf(o.memo))
                p.paid(o, o.amountZec)
            }
            8 -> payTogether(o, orders[i + 1], extra = i % 20 == 8, p)
            9 -> Unit
            else -> {
                p.entries += MemoJournal.entry("t$i", mined, at, o.amountZec, listOf(o.memo))
                p.paid(o, o.amountZec)
            }
        }
    }

    // [o] and [n] by one transaction split by its outputs; with [extra], 0.003 ZEC more in an output no order memo names
    private fun payTogether(o: ShopOrder, n: ShopOrder, extra: Boolean, p: Payments) {
        val memos = listOf(o.memo, n.memo) + if (extra) listOf("thanks") else emptyList()
        val values = listOf(o.amountZec, n.amountZec) + if (extra) listOf(EXTRA) else emptyList()
        val total = values.fold(BigDecimal.ZERO) { acc, v -> acc + v }
        p.entries += MemoJournal.entry("g${o.number}", n.issuedHeight!! + 1, n.issuedAt + 30, total, memos, memoValues = values)
        p.paid(o, o.amountZec)
        p.paid(n, n.amountZec)
        if (extra) p.noOrder(EXTRA)
    }

    // payments for no order of this shop: no memo, and another shop's invoice
    private fun payNoOrder(p: Payments) {
        repeat(10) { k ->
            p.entries += MemoJournal.entry("n$k", HEIGHT + 10 * k + 3, dayStart + 1_000 + k * 7_000L, BigDecimal("0.005"), emptyList())
            p.noOrder(BigDecimal("0.005"))
        }
        repeat(5) { k ->
            val memo = OrderMemo.build("other-shop", code(5_000 + k), 1, BigDecimal("2500"))
            p.entries += MemoJournal.entry("w$k", HEIGHT + 10 * k + 5, dayStart + 2_000 + k * 9_000L, BigDecimal("0.01"), listOf(memo))
            p.noOrder(BigDecimal("0.01"))
        }
    }

    private fun day(): Day {
        val (ledger, orders) = issueAll()
        val p = Payments()
        orders.indices.forEach { pay(it, orders, p) }
        payNoOrder(p)
        return Day(ledger, p.entries, p.paidZec, p.paidKzt, p.otherZec, p.other)
    }

    private fun assertSame(expected: BigDecimal, actual: BigDecimal) = assertEquals("$expected vs $actual", 0, expected.compareTo(actual))

    private fun column(csv: String, name: String): BigDecimal {
        val rows = csv.split("\r\n").filter { it.isNotEmpty() }
        val index = CashierZReport.HEADER.indexOf(name)
        return rows.drop(1).map { it.split(",")[index] }.filter { it.isNotEmpty() }
            .fold(BigDecimal.ZERO) { acc, cell -> acc + BigDecimal(cell) }
    }

    @Test
    fun everyFigureOfTheDayAgreesToTheZatoshi() {
        val day = day()
        val book = CashierDay.book(day.ledger, day.entries, dayStart + 86_000, ALMATY, HEIGHT + 2 * COUNT)
        assertEquals(COUNT, book.orders.size)
        assertEquals(COUNT / 10, book.orders.count { it.status == OrderStatus.Overpaid })
        assertEquals(COUNT / 10, book.orders.count { it.late })
        assertTrue(book.orders.all { it.settled })

        val summary = CashierZReport.daySummary(book, day.ledger, day.entries, date, ALMATY)
        assertEquals(COUNT, summary.paidOrders)
        assertEquals(0, summary.waitingOrders)
        assertSame(day.paidZec, summary.paidZec)
        assertSame(day.paidKzt, summary.paidKzt)
        assertEquals(day.other, summary.unmatched)
        assertSame(day.otherZec, summary.unmatchedZec)
        assertEquals(COUNT, summary.mix.total)
        assertEquals(COUNT / 10, summary.mix.inParts)

        // the reconciliation: every zatoshi the viewing key saw that day, once
        val reconciliation = summary.reconciliation
        assertEquals(COUNT, reconciliation.orders)
        assertEquals(0, reconciliation.missing)
        assertSame(day.paidZec, reconciliation.ordersZec)
        assertEquals(day.other, reconciliation.other)
        assertSame(day.otherZec, reconciliation.otherZec)
        val seen = day.entries.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount }
        assertSame(seen, reconciliation.ordersZec + reconciliation.otherZec)

        // the Z-report file: its columns add up to the same figures
        val csv = CashierZReport.build(book)
        assertEquals("records: ${COUNT + day.other} (orders: $COUNT, unmatched: ${day.other})", CashierZReport.recordsLine(book))
        val unmatchedZec = csv.split("\r\n").filter { it.startsWith("unmatched,") }
            .fold(BigDecimal.ZERO) { acc, row -> acc + BigDecimal(row.split(",")[CashierZReport.HEADER.indexOf("paid_zec")]) }
        assertSame(day.paidZec + unmatchedZec, column(csv, "paid_zec"))
        assertSame(day.otherZec, unmatchedZec)
        assertSame(day.paidZec, column(csv, "mined_zec"))
        assertSame(day.paidKzt, column(csv, "paid_kzt_at_issue_rate"))

        // the shift QR
        val qr = CashierShiftQr.of(SHOP, date, book, summary.hours).lines()
        assertTrue(qr.contains("orders: $COUNT"))
        assertTrue(qr.contains("paid: $COUNT"))
        assertTrue(qr.contains("total_zec: ${day.paidZec.stripTrailingZeros().toPlainString()}"))
        assertTrue(qr.contains("total_kzt: ${OrderMemo.plainKzt(day.paidKzt)}"))
    }

    private companion object {
        const val COUNT = 1000
        const val SHOP = "dukeni-almaty"
        const val HEIGHT = 3_000_000L
        const val CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
        val EXTRA = BigDecimal("0.003")
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
    }
}
