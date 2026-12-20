package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

/** A shop's month for its accountant: sales and refunds in ZEC and tenge, ZIP-317 fees, a CSV 1C and Excel open. */
class CashierMonthAccountsTest {
    // two orders issued on 30 November and 1 December (UTC+5) at two different rates
    private val first = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), NOV_30, NOV_30 + 900, 100, item = "=cmd")
    private val second = ShopOrder(2, SHOP, "05VA0QHP", BigDecimal("3000"), BigDecimal("240000"), BigDecimal("0.0125"), DEC_1, DEC_1 + 900, 200)
    private val ledger = CashierLedger(SHOP, 3, listOf(first, second))

    private fun pay(tx: String, order: ShopOrder, amount: String, time: Long, height: Long? = 300) =
        MemoJournal.entry(tx, height, time, BigDecimal(amount), listOf(order.memo))

    private val entries = listOf(
        // paid on 30 November at 23:50 local time: a November sale, not December's
        pay(tx('1'), first, "0.02", NOV_30 + 600, height = 150),
        // paid twice on 1 December: both are sales; the extra is refunded below
        pay(tx('2'), second, "0.0125", DEC_1 + 60),
        pay(tx('3'), second, "0.005", DEC_1 + 120),
        // not mined: not in any month
        pay(tx('4'), second, "0.001", 0, height = null),
        // no order: stays in the memo journal, not a sale
        MemoJournal.entry(tx('5'), 300, DEC_1 + 200, BigDecimal("0.3"), listOf("thanks")),
    )

    private fun refunds(): CashierRefundBook {
        val state = CashierMatch.state(second, CashierMatch.payments(entries).filter { it.code == second.code }, DEC_1 + 1_000, tipHeight = 400)
        val requested = (CashierRefundBook().request(state, BUYER, BigDecimal("0.005"), DEC_1 + 1_000, BUYER) as CashierRefundBook.Result.Ok).book
        val refundTx = MemoJournal.entry(tx('e'), 410, DEC_1 + 3_600, BigDecimal("0.00515"), emptyList(), incoming = false)
        return requested.markSent(1, tx('e'))!!.confirm(listOf(refundTx))
    }

    @Test
    fun theMonthCountsMinedSalesAndRefundsInItsOwnZone() {
        val report = CashierMonthAccounts.report(ledger, refunds(), entries, DECEMBER, ZONE)
        assertEquals(listOf(false, false, true), report.lines.map { it.refund })
        assertEquals(BigDecimal("0.0175"), report.salesZec)
        // 0.0125 × 240 000 + 0.005 × 240 000
        assertEquals(BigDecimal("4200.00"), report.salesKzt)
        assertEquals(BigDecimal("0.005"), report.refundsZec)
        assertEquals(BigDecimal("1200.00"), report.refundsKzt)
        // ZIP 317: 3 logical actions, 15 000 zatoshi, at the order's rate 36 tenge
        assertEquals(BigDecimal("0.00015"), report.feesZec)
        assertEquals(BigDecimal("36.00"), report.feesKzt)
        assertEquals(BigDecimal("0.01235"), report.netZec)
        assertEquals(BigDecimal("2964.00"), report.netKzt)

        val november = CashierMonthAccounts.report(ledger, refunds(), entries, DECEMBER.minusMonths(1), ZONE)
        assertEquals(listOf(tx('1')), november.lines.map { it.txId })
        assertEquals(BigDecimal("5000.00"), november.salesKzt)
        // the same payment in UTC: 18:50 on 30 November, still November; the December one at 19:01 on 30 November
        val utc = CashierMonthAccounts.report(ledger, refunds(), entries, DECEMBER.minusMonths(1), ZoneOffset.UTC)
        assertEquals(4, utc.lines.size)
    }

    @Test
    fun aRefundNotMinedIsNotInTheMonth() {
        val state = CashierMatch.state(second, CashierMatch.payments(entries).filter { it.code == second.code }, DEC_1 + 1_000, tipHeight = 400)
        val sentOnly = (CashierRefundBook().request(state, BUYER, BigDecimal("0.005"), DEC_1 + 1_000, BUYER) as CashierRefundBook.Result.Ok).book.markSent(1, tx('e'))!!
        val report = CashierMonthAccounts.report(ledger, sentOnly, entries, DECEMBER, ZONE)
        assertTrue(report.lines.none { it.refund })
        assertEquals(BigDecimal.ZERO, report.feesZec)
    }

    @Test
    fun theZip317FeeIsFiveThousandZatoshiPerActionAtLeastTwo() {
        assertEquals(BigDecimal("0.00010"), Zip317Fee.fee(0))
        assertEquals(BigDecimal("0.00010"), Zip317Fee.fee(2))
        assertEquals(BigDecimal("0.00015"), Zip317Fee.fee(3))
        assertTrue(Zip317Fee.isConventional(BigDecimal("0.0001")))
        assertFalse(Zip317Fee.isConventional(BigDecimal("0.00005")))
        assertFalse(Zip317Fee.isConventional(BigDecimal("0.00012")))
    }

    @Test
    fun theCsvOpensAsColumnsIn1cAndExcelAndItsColumnsAddUp() {
        val csv = CashierMonthCsv.build(CashierMonthAccounts.report(ledger, refunds(), entries, DECEMBER, ZONE), ZONE)
        assertTrue(csv.startsWith("\uFEFFДата;Время;Операция;"))
        val lines = csv.removePrefix("\uFEFF").split("\r\n").dropLast(1)
        assertEquals(1 + 3 + 4, lines.size)
        assertEquals("01.12.2026;00:01:00;Продажа;2;;0,0125;240000;01.12.2026;3000,00;0;0,00;${tx('2')};;", lines[1])
        assertEquals("01.12.2026;00:02:00;Продажа;2;;0,005;240000;01.12.2026;1200,00;0;0,00;${tx('3')};;", lines[2])
        assertEquals("01.12.2026;01:00:00;Возврат;2;;-0,005;240000;01.12.2026;-1200,00;-0,00015;-36,00;${tx('e')};${tx('2')};", lines[3])
        assertEquals(";;Итого продажи;;;0,0175;;;4200,00;0;0,00;;;", lines[4])
        assertEquals(";;Итого возвраты;;;-0,005;;;-1200,00;0;0,00;;;", lines[5])
        assertEquals(";;Итого;;;0,0125;;;3000,00;-0,00015;-36,00;;;", lines[7])
        // every record has the header's 14 fields
        assertTrue(lines.all { it.count { c -> c == ';' } == 13 })
    }

    @Test
    fun theTengeTotalIsTheSumOfItsRoundedColumn() {
        // three sales of 1 zatoshi short of a tiyn boundary each: the total adds the rounded lines
        val rate = BigDecimal("333333")
        val order = ShopOrder(5, SHOP, "AB12CD34", BigDecimal("1"), rate, BigDecimal("0.00000301"), DEC_1, DEC_1 + 900, 200)
        val pays = (1..3).map { MemoJournal.entry(tx(('a' + it)), 300, DEC_1 + it, BigDecimal("0.00000301"), listOf(order.memo)) }
        val report = CashierMonthAccounts.report(CashierLedger(SHOP, 6, listOf(order)), CashierRefundBook(), pays, DECEMBER, ZONE)
        assertEquals(report.lines.fold(BigDecimal.ZERO) { a, l -> a + l.kzt }, report.salesKzt)
        assertEquals(BigDecimal("3.00"), report.salesKzt)
    }

    @Test
    fun aTypedProductThatLooksLikeAFormulaIsMadeHarmless() {
        val janEntries = listOf(pay(tx('9'), first, "0.02", NOV_30 + 600, height = 150))
        val csv = CashierMonthCsv.build(CashierMonthAccounts.report(ledger, CashierRefundBook(), janEntries, DECEMBER.minusMonths(1), ZONE), ZONE)
        assertTrue(csv.contains(";'=cmd;"))
        assertEquals("shop-month-dukeni-almaty-2026-12.csv", CashierMonthCsv.fileName(SHOP, DECEMBER))
    }

    @Test
    fun numbersUseADecimalCommaAndNoExponent() {
        assertEquals("0,00000001", CashierMonthCsv.number(BigDecimal("1E-8")))
        assertEquals("-1200,00", CashierMonthCsv.number(BigDecimal("-1200"), 2))
        assertEquals("250000", CashierMonthCsv.number(BigDecimal("2.5E+5")))
        assertEquals("0", CashierMonthCsv.number(BigDecimal("0.000")))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val BUYER = "u1qpzry9x8gf2tvdw0s3jn54khce6mua7lqpzry9x8gf2tvdw0s3jn54khce6mua7l"

        // fixed at UTC+5 (Kazakhstan since March 2024), so an older tz database cannot move a date
        val ZONE: ZoneId = ZoneOffset.ofHours(5)
        val DECEMBER: YearMonth = YearMonth.of(2026, 12)

        // 30 November 2026 23:40 and 1 December 2026 00:00, both UTC+5
        val NOV_30 = java.time.LocalDateTime.of(2026, 11, 30, 23, 40).toEpochSecond(ZoneOffset.ofHours(5))
        val DEC_1 = java.time.LocalDateTime.of(2026, 12, 1, 0, 0).toEpochSecond(ZoneOffset.ofHours(5))

        fun tx(c: Char) = c.toString().repeat(64)
    }
}
