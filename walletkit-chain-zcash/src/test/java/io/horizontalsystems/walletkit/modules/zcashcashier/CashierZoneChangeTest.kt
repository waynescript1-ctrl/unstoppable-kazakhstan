package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * The phone's time zone changes in the middle of a shift, Almaty to UTC and back. The ledger
 * keeps times as instants and no zone, so nothing is rewritten: the day is only cut at another
 * midnight. In either zone every order and every tenge is on exactly one day's book (each read as
 * the phone had it at that day's end), and back in Almaty the book and the Z-report are the same
 * bytes as before the change. After a change to UTC at 14:00 Almaty, the orders sold before 05:00
 * Almaty are on UTC's previous day, not on today's report.
 */
class CashierZoneChangeTest {
    private val almatyDay = LocalDate.of(2026, 12, 19)
    private val start = CashierDay.start(almatyDay, ALMATY)
    private val rate = BigDecimal("250000")

    // an order every half hour from 00:10 Almaty, each paid a minute later
    private val issued: Pair<CashierLedger, List<ShopOrder>> = run {
        var ledger = CashierLedger(shop = SHOP)
        val orders = (0 until COUNT).map { i ->
            val kzt = BigDecimal(1_000 + 250 * i)
            val (next, order) = ledger.issue(kzt, rate, CODES[i], start + 600 + i * 1_800L, HEIGHT + 24L * i)!!
            ledger = next
            order
        }
        ledger to orders
    }
    private val ledger = issued.first
    private val orders = issued.second
    private val entries: List<MemoJournalEntry> = orders.mapIndexed { i, o ->
        MemoJournal.entry("t$i", o.issuedHeight!! + 1, o.issuedAt + 60, o.amountZec, listOf(o.memo))
    }
    private val total = orders.fold(BigDecimal.ZERO) { acc, o -> acc + o.amountZec }
    private val tip = HEIGHT + 24L * COUNT

    // the book as the phone has it at [now]: the orders issued and the payments mined by then
    private fun bookAt(now: Long, zone: ZoneId) = CashierDay.book(
        ledger.copy(orders = orders.filter { it.issuedAt <= now }),
        entries.filter { it.timestamp <= now },
        now, zone, tip,
    )

    // the books of [dates] in [zone], each read at the last second of its day
    private fun books(zone: ZoneId, dates: List<LocalDate>) = dates.map { bookAt(CashierDay.end(it, zone) - 1, zone) }

    private fun assertEachOrderOnce(books: List<CashierBook>) {
        val paid = books.flatMap { book -> book.orders.filter { it.settled }.map { it.order.number } }
        assertEquals(orders.map { it.number }, paid.sorted())
        val summaries = books.map { CashierZReport.summary(it) }
        assertEquals(COUNT, summaries.sumOf { it.paidOrders })
        assertEquals(0, total.compareTo(summaries.fold(BigDecimal.ZERO) { acc, s -> acc + s.paidZec }))
        assertEquals(0, books.sumOf { it.unmatched.size })
    }

    @Test
    fun inAlmatyTheWholeShiftIsOneDay() {
        val book = bookAt(CashierDay.end(almatyDay, ALMATY) - 1, ALMATY)
        assertEquals(COUNT, book.orders.size)
        assertEachOrderOnce(listOf(book))
    }

    @Test
    fun inUtcTheShiftIsCutAtUtcMidnightAndEveryOrderIsOnOneDay() {
        // Almaty's day runs from 19:00 UTC the day before: the first ten orders are on that UTC day
        val utcBooks = books(ZoneOffset.UTC, listOf(almatyDay.minusDays(1), almatyDay))
        assertEquals(listOf(10, COUNT - 10), utcBooks.map { b -> b.orders.count { it.order.issuedAt in b.day!! } })
        assertEachOrderOnce(utcBooks)
    }

    @Test
    fun aChangeMidShiftLosesNothingAndChangingBackGivesTheSameReport() {
        // at 14:00 Almaty (09:00 UTC) the phone switches to UTC
        val switchAt = start + 14 * 3_600L
        val before = bookAt(switchAt - 1, ALMATY)
        val utcToday = bookAt(switchAt, ZoneOffset.UTC)
        val utcYesterday = bookAt(CashierDay.start(almatyDay, ZoneOffset.UTC) - 1, ZoneOffset.UTC)
        // what UTC's today does not hold is on UTC's yesterday, and nothing is on both
        val sold = orders.filter { it.issuedAt < switchAt }.map { it.number }
        val today = utcToday.orders.map { it.order.number }
        val yesterday = utcYesterday.orders.map { it.order.number }
        assertEquals(emptyList<Int>(), today.intersect(yesterday.toSet()).toList())
        assertEquals(sold, (yesterday + today).sorted())
        assertEquals(sold, before.orders.map { it.order.number }.sorted())

        // back in Almaty at the same moment: the same book and the same file
        val back = bookAt(switchAt - 1, ALMATY)
        assertEquals(before, back)
        assertEquals(CashierZReport.build(before), CashierZReport.build(back))
        // and at the end of the day the Almaty report holds the whole shift again
        assertEachOrderOnce(listOf(bookAt(CashierDay.end(almatyDay, ALMATY) - 1, ALMATY)))
    }

    private companion object {
        const val COUNT = 48
        const val SHOP = "dukeni-almaty"
        const val HEIGHT = 3_000_000L
        val ALMATY: ZoneId = ZoneId.of("Asia/Almaty")
        // Q00000 then the order's index in two symbols of the code's alphabet
        private const val CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
        val CODES = (0 until COUNT).map { "Q00000" + CROCKFORD[it / 32] + CROCKFORD[it % 32] }
    }
}
