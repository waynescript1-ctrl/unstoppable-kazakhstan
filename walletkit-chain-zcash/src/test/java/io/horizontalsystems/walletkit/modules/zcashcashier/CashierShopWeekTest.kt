package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalMonth
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalMonthKzt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlin.random.Random

/**
 * One week of a shop: 7 days of 50 orders each, paid exactly, short, not at all, in two parts or
 * too much, with notes that name no order and a payment for a code the shop never issued, all
 * mined. Each day's Z-report, its summary and its reconciliation agree, and the month report of
 * the same journal adds up to the seven days.
 */
class CashierShopWeekTest {
    private enum class Kind { Exact, Short, None, Parts, Over }

    private class Day(val date: LocalDate, val kinds: List<Kind>, val payments: Map<Int, List<BigDecimal>>)

    private val ledgerAndDays = week()
    private val ledger = ledgerAndDays.first
    private val days = ledgerAndDays.second
    private val entries = ledgerAndDays.third

    @Test
    fun eachDaysZReportSummaryAndReconciliationAgree() {
        days.forEach { day ->
            val end = CashierDay.end(day.date, ZONE)
            val now = end - 1
            // the day as the cashier saw it at 23:59:59: what was issued and mined by then
            val dayLedger = ledger.copy(orders = ledger.orders.filter { it.issuedAt < end })
            val seen = entries.filter { it.timestamp < end }
            val book = CashierDay.book(dayLedger, seen, now, ZONE, height(now))
            val summary = CashierZReport.daySummary(book, dayLedger, seen, day.date, ZONE)
            val settled = day.kinds.count { it in SETTLED }
            val paidZec = day.payments.values.flatten().fold(BigDecimal.ZERO, BigDecimal::add)
            val settledZec = day.payments.filterKeys { day.kinds[it] != Kind.Short }.values.flatten().fold(BigDecimal.ZERO, BigDecimal::add)

            assertEquals(day.date.toString(), ORDERS_PER_DAY, summary.orders)
            assertEquals(settled, summary.paidOrders)
            assertEquals(0, summary.waitingOrders)
            assertEquals(0, paidZec.compareTo(summary.paidZec))
            assertEquals(NOTES_PER_DAY, summary.unmatched)
            assertEquals(0, NOTES_ZEC.compareTo(summary.unmatchedZec))

            val reconciliation = summary.reconciliation
            assertEquals(settled, reconciliation.orders)
            assertEquals(0, settledZec.compareTo(reconciliation.ordersZec))
            assertEquals(NOTES_PER_DAY, reconciliation.other)
            assertEquals(0, NOTES_ZEC.compareTo(reconciliation.otherZec))
            assertEquals(0, reconciliation.missing)

            val records = CashierZReport.build(book).split("\r\n").filter { it.isNotEmpty() }.drop(1).map { it.split(",") }
            val orderRecords = records.filter { it[0] == "order" }
            assertEquals(ORDERS_PER_DAY, orderRecords.size)
            assertEquals(NOTES_PER_DAY, records.count { it[0] == "unmatched" })
            assertEquals(0, summary.paidZec.compareTo(orderRecords.fold(BigDecimal.ZERO) { acc, r -> acc + BigDecimal(r[PAID_ZEC]) }))
        }
    }

    @Test
    fun theMonthReportAddsUpToTheSevenDays() {
        val summaries = days.map { day ->
            val end = CashierDay.end(day.date, ZONE)
            val dayLedger = ledger.copy(orders = ledger.orders.filter { it.issuedAt < end })
            val seen = entries.filter { it.timestamp < end }
            val book = CashierDay.book(dayLedger, seen, end - 1, ZONE, height(end - 1))
            CashierZReport.daySummary(book, dayLedger, seen, day.date, ZONE)
        }
        val report = MemoJournalMonth.report(entries, YearMonth.of(2026, 12), ZONE)
        val rates = MemoJournalMonthKzt.rates(report.rows, ledger.orders)
        val (ratedZec, ratedKzt) = MemoJournalMonthKzt.rated(report.rows, rates)
        val dayPaidZec = summaries.fold(BigDecimal.ZERO) { acc, s -> acc + s.paidZec }
        val dayPaidKzt = summaries.fold(BigDecimal.ZERO) { acc, s -> acc + s.paidKzt }
        val dayNotes = summaries.fold(BigDecimal.ZERO) { acc, s -> acc + s.unmatchedZec }
        val parts = days.sumOf { day -> day.kinds.count { it == Kind.Parts } }

        assertEquals(entries.size, report.rows.size)
        assertEquals(0, report.incoming.compareTo(dayPaidZec + dayNotes))
        assertEquals(0, report.outgoing.signum())
        // every order payment names one order of the book; notes and the unknown code have no rate
        assertEquals(0, ratedZec.compareTo(dayPaidZec))
        assertEquals(entries.size - days.size * NOTES_PER_DAY, rates.size)
        // the month rounds each transaction to the tiyn, the day each order: two parts may differ by one tiyn
        assertTrue("$ratedKzt vs $dayPaidKzt", (ratedKzt - dayPaidKzt).abs() <= BigDecimal("0.01").multiply(BigDecimal(parts)))
        val csv = MemoJournalMonth.csv(report, ZONE, ledger.orders).split("\r\n").filter { it.isNotEmpty() }
        assertEquals(1 + entries.size + 4, csv.size)
        assertEquals(days.size * NOTES_PER_DAY, csv.count { it.endsWith(",${MemoJournalMonthKzt.NO_RATE}") })
    }

    private fun week(): Triple<CashierLedger, List<Day>, List<MemoJournalEntry>> {
        var ledger = CashierLedger().withShop(SHOP)
        val entries = mutableListOf<MemoJournalEntry>()
        val days = (0 until DAYS).map { d ->
            val date = FIRST.plusDays(d.toLong())
            val random = Random(SEED + d)
            val rate = BigDecimal(BASE_RATE + d * 1000)
            val kinds = mutableListOf<Kind>()
            val payments = mutableMapOf<Int, List<BigDecimal>>()
            repeat(ORDERS_PER_DAY) { i ->
                val issued = CashierDay.start(date, ZONE) + OPENS + i * EVERY
                val amount = BigDecimal(random.nextInt(500, 20_001))
                val (next, order) = ledger.issue(amount, rate, code(d * ORDERS_PER_DAY + i), issued, height(issued))!!
                ledger = next
                val kind = kind(random.nextInt(20))
                kinds += kind
                val paid = pay(order, kind)
                payments[i] = paid
                paid.forEachIndexed { part, zec ->
                    val at = issued + PAID_AFTER + part * PART_AFTER
                    entries += MemoJournal.entry("d$d-o$i-$part", height(at), at, zec, listOf(order.memo))
                }
            }
            entries += notes(d, date)
            Day(date, kinds, payments)
        }
        return Triple(ledger, days, entries)
    }

    private fun pay(order: ShopOrder, kind: Kind): List<BigDecimal> {
        val zec = order.amountZec
        val half = zec.divide(BigDecimal(2), 8, RoundingMode.DOWN)
        return when (kind) {
            Kind.Exact -> listOf(zec)
            Kind.Short -> listOf(half)
            Kind.None -> emptyList()
            Kind.Parts -> listOf(half, zec - half)
            Kind.Over -> listOf(zec.multiply(BigDecimal("1.5")).setScale(8, RoundingMode.DOWN))
        }
    }

    // two notes without an order memo and one for a code the shop never issued
    private fun notes(d: Int, date: LocalDate): List<MemoJournalEntry> {
        val start = CashierDay.start(date, ZONE)
        val unknown = OrderMemo.build(SHOP, code(UNKNOWN_CODES + d), 1, BigDecimal("100"))
        return listOf(
            MemoJournal.entry("d$d-note-1", height(start + 12 * HOUR), start + 12 * HOUR, BigDecimal("0.01"), listOf("rahmet")),
            MemoJournal.entry("d$d-note-2", height(start + 13 * HOUR), start + 13 * HOUR, BigDecimal("0.02"), emptyList()),
            MemoJournal.entry("d$d-unknown", height(start + 14 * HOUR), start + 14 * HOUR, BigDecimal("0.03"), listOf(unknown)),
        )
    }

    private fun kind(roll: Int) = when (roll) {
        in 0..11 -> Kind.Exact
        in 12..13 -> Kind.Short
        in 14..15 -> Kind.None
        in 16..17 -> Kind.Parts
        else -> Kind.Over
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        val SETTLED = setOf(Kind.Exact, Kind.Parts, Kind.Over)
        val ZONE: ZoneOffset = ZoneOffset.ofHours(5)
        val FIRST: LocalDate = LocalDate.of(2026, 12, 7)
        const val DAYS = 7
        const val ORDERS_PER_DAY = 50
        const val NOTES_PER_DAY = 3
        val NOTES_ZEC = BigDecimal("0.06")
        const val SEED = 2026
        const val BASE_RATE = 250_000
        const val HOUR = 3600L
        const val OPENS = 9 * HOUR
        const val EVERY = 600L
        const val PAID_AFTER = 120L
        const val PART_AFTER = 180L
        const val UNKNOWN_CODES = 1_000_000
        const val PAID_ZEC = 9
        const val FIRST_HEIGHT = 3_100_000L
        const val BLOCK_SECONDS = 75L

        // one block every 75 seconds from the first day's midnight
        fun height(time: Long): Long = FIRST_HEIGHT + (time - CashierDay.start(FIRST, ZONE)) / BLOCK_SECONDS

        fun code(n: Int): String =
            (0 until Aq1DonationMemo.CODE_LENGTH).map { Aq1DonationMemo.ALPHABET[(n shr (5 * (7 - it))) and 31] }.joinToString("")
    }
}
