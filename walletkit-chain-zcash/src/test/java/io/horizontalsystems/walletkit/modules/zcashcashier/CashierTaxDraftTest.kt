package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** The half-year draft of form 910.00 from the daily Z-reports: totals, the rate of each day, the half-year's edges, refunds. */
class CashierTaxDraftTest {
    // 29 June at 250 000 ₸/ZEC, 30 June 23:50 at 240 000, 2 July at 260 000 (UTC+5)
    private val june29 = order(1, "7KQ2M9XD", "5000", "250000", "0.02", at(6, 29, 12, 0))
    private val june30 = order(2, "05VA0QHP", "3000", "240000", "0.0125", at(6, 30, 23, 50))
    private val july2 = order(3, "Q4RT6YZ0", "2600", "260000", "0.01", at(7, 2, 10, 0))
    private val ledger = CashierLedger(SHOP, 4, listOf(june29, june30, july2))

    private val entries = listOf(
        pay('1', june29, "0.02", at(6, 29, 12, 5)),
        // issued on 30 June, paid ten minutes later: on 1 July, the second half-year's
        pay('2', june30, "0.0125", at(7, 1, 0, 0)),
        pay('3', july2, "0.01", at(7, 2, 10, 5)),
        // no order: not income, counted apart for the accountant
        MemoJournal.entry(tx('5'), 300, at(7, 2, 11, 0), BigDecimal("0.3"), listOf("thanks")),
    )

    private val now = at(7, 3, 9, 0)

    @Test
    fun theTotalsAddUpTheDays() {
        val h2 = CashierTaxDraft.build(ledger, CashierRefundBook(), entries, H2, now, ZONE)
        assertEquals(listOf(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 2)), h2.days.map { it.date })
        assertEquals(BigDecimal("0.0225"), h2.salesZec)
        // 0.0125 × 240 000 + 0.01 × 260 000
        assertEquals(BigDecimal("5600.00"), h2.salesKzt)
        assertEquals(BigDecimal("5600.00"), h2.incomeKzt)
        // 3 % of 5 600: 168, half and half
        assertEquals(BigDecimal("168"), h2.taxKzt)
        assertEquals(BigDecimal("84"), h2.ipnKzt)
        assertEquals(BigDecimal("84"), h2.socialTaxKzt)
        assertEquals(0, BigDecimal("0.3").compareTo(h2.unmatchedZec))
        // each day is what that day's Z-report says
        h2.days.forEach { day ->
            val book = CashierDay.book(ledger, entries, CashierDay.end(day.date, ZONE) - 1, ZONE)
            assertEquals(CashierZReport.summary(book).paidKzt, day.salesKzt)
        }
    }

    @Test
    fun everyDayKeepsTheRateOfItsOwnSales() {
        val h2 = CashierTaxDraft.build(ledger, CashierRefundBook(), entries, H2, now, ZONE)
        assertEquals(listOf(BigDecimal("240000.00"), BigDecimal("260000.00")), h2.days.map { it.rateKztPerZec })
        assertEquals(listOf(BigDecimal("3000.00"), BigDecimal("2600.00")), h2.days.map { it.salesKzt })
        val csv = CashierTaxDraftCsv.build(h2)
        assertTrue(csv, csv.contains("01.07.2026;0,0125;3000,00;240000,00;"))
        assertTrue(csv, csv.contains("02.07.2026;0,01;2600,00;260000,00;"))
    }

    @Test
    fun aHalfYearEndsOnThirtyJuneAndTheNextStartsOnFirstJuly() {
        assertEquals(LocalDate.of(2026, 6, 30), H1.last)
        assertEquals(LocalDate.of(2026, 7, 1), H2.first)
        assertEquals(LocalDate.of(2026, 12, 31), H2.last)
        assertEquals(H1, TaxHalfYear.of(LocalDate.of(2026, 6, 30)))
        assertEquals(H2, TaxHalfYear.of(LocalDate.of(2026, 7, 1)))
        assertEquals("2026-H2", H2.toString())

        val h1 = CashierTaxDraft.build(ledger, CashierRefundBook(), entries, H1, now, ZONE)
        // the 30 June order was paid after midnight: only 29 June's sale is the first half-year's
        assertEquals(listOf(LocalDate.of(2026, 6, 29)), h1.days.map { it.date })
        assertEquals(BigDecimal("5000.00"), h1.incomeKzt)
        assertEquals(LocalDate.of(2026, 6, 30), h1.coveredTo)

        // a day handed in from outside the half-year is left out
        val stray = TaxDraftDay(LocalDate.of(2026, 7, 1), BigDecimal("1"), BigDecimal("100"))
        assertTrue(CashierTaxDraft.draft(H1, listOf(stray), H1.first, H1.last).days.isEmpty())
        assertTrue(CashierTaxDraft.draft(H1, listOf(stray), H1.first, H1.last).complete)
    }

    @Test
    fun refundsMinedInTheHalfYearAreTakenOffTheIncome() {
        val refund = CashierRefundEntry(
            id = 1, orderNumber = 3, shop = SHOP, code = july2.code, sourceTxIds = listOf(tx('3')), address = BUYER,
            amountZec = BigDecimal("0.005"), rateKztPerZec = july2.rateKztPerZec, requestedAt = at(7, 2, 11, 0),
            stage = RefundStage.Confirmed, sentTxId = tx('e'), minedHeight = 410, minedAt = at(7, 2, 12, 0), feeZec = BigDecimal("0.00015"),
        )
        // asked for but not mined: not taken off
        val pending = refund.copy(id = 2, stage = RefundStage.Sent, sentTxId = tx('f'), minedHeight = null, minedAt = null, feeZec = null)
        val h2 = CashierTaxDraft.build(ledger, CashierRefundBook(3, listOf(refund, pending)), entries, H2, now, ZONE)
        // 0.005 × 260 000, at the rate the sale was booked at
        assertEquals(BigDecimal("1300.00"), h2.refundsKzt)
        assertEquals(BigDecimal("1300.00"), h2.days.single { it.date == LocalDate.of(2026, 7, 2) }.refundsKzt)
        assertEquals(BigDecimal("4300.00"), h2.incomeKzt)
        // 3 % of 4 300 = 129: 65 + 64, fees not taken off
        assertEquals(BigDecimal("129"), h2.taxKzt)
        assertEquals(BigDecimal("65"), h2.ipnKzt)
        assertEquals(BigDecimal("64"), h2.socialTaxKzt)
        assertTrue(CashierTaxDraftCsv.build(h2).contains("02.07.2026;0,01;2600,00;260000,00;-0,005;-1300,00;1300,00;0,3"))
    }

    @Test
    fun anEmptyHalfYearIsAllZeroesAndStillADraft() {
        val empty = CashierTaxDraft.build(CashierLedger(SHOP), CashierRefundBook(), emptyList(), H1, at(12, 20, 20, 0), ZONE)
        assertTrue(empty.days.isEmpty())
        assertEquals(BigDecimal.ZERO, empty.incomeKzt)
        assertEquals(BigDecimal.ZERO, empty.taxKzt)
        // December's ledger holds nothing of the first half-year: no day is counted
        assertNull(empty.coveredFrom)
        assertFalse(empty.complete)
        val csv = CashierTaxDraftCsv.build(empty)
        assertTrue(csv.startsWith(CashierMonthCsv.BOM + CashierTaxDraftCsv.TITLE + "\r\n"))
        assertTrue(csv.contains(CashierTaxDraftCsv.INCOMPLETE))
        assertTrue(csv.contains(CashierTaxDraftCsv.TAX + ";0\r\n"))
    }

    @Test
    fun theRateIsAParameterAndTheSummarySaysWhichDaysWereCounted() {
        val h2 = CashierTaxDraft.build(ledger, CashierRefundBook(), entries, H2, now, ZONE, ratePercent = BigDecimal("4"))
        assertEquals(BigDecimal("224"), h2.taxKzt)
        // the ledger keeps 35 days, so the draft counts from 1 July (the half-year's first) to today
        assertEquals(H2.first, h2.coveredFrom)
        assertEquals(LocalDate.of(2026, 7, 3), h2.coveredTo)
        assertFalse(h2.complete)
        val text = CashierTaxDraft.summary(h2) { period, income, _, _, rate, tax, ipn, social, from, to ->
            "$period $income $rate% $tax $ipn $social $from-$to"
        }
        assertEquals("2026-H2 5600,00 4% 224 112 112 01.07.2026-03.07.2026", text)
    }

    private fun order(number: Int, code: String, kzt: String, rate: String, zec: String, at: Long) =
        ShopOrder(number, SHOP, code, BigDecimal(kzt), BigDecimal(rate), BigDecimal(zec), at, at + 900, 100L + number)

    private fun pay(c: Char, order: ShopOrder, amount: String, time: Long) =
        MemoJournal.entry(tx(c), 300, time, BigDecimal(amount), listOf(order.memo))

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val BUYER = "u1qpzry9x8gf2tvdw0s3jn54khce6mua7lqpzry9x8gf2tvdw0s3jn54khce6mua7l"

        val ZONE: ZoneId = ZoneOffset.ofHours(5)
        val H1 = TaxHalfYear(2026, second = false)
        val H2 = TaxHalfYear(2026, second = true)

        fun at(month: Int, day: Int, hour: Int, minute: Int) =
            LocalDateTime.of(2026, month, day, hour, minute).toEpochSecond(ZoneOffset.ofHours(5))

        fun tx(c: Char) = c.toString().repeat(64)
    }
}
