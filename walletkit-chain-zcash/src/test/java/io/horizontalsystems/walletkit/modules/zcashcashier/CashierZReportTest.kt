package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class CashierZReportTest {
    private val rate = BigDecimal("250000")
    private val paid = ShopOrder(1, SHOP, "7KQ2M9XD", BigDecimal("5000"), rate, BigDecimal("0.02"), ISSUED, ISSUED + 900)
    private val waiting = ShopOrder(2, SHOP, "05VA0QHP", BigDecimal("100"), rate, BigDecimal("0.0004"), ISSUED + 10, ISSUED + 910)
    private val entries = listOf(
        MemoJournal.entry("tx1", 100, ISSUED + 30, BigDecimal("0.02"), listOf(paid.memo)),
        MemoJournal.entry("tx2", null, 0, BigDecimal("0.5"), listOf("hello, \"world\"")),
    )
    private val book = CashierMatch.book(listOf(paid, waiting), entries, SHOP, ISSUED + 60, ISSUED)

    @Test
    fun theReportListsOrdersThenUnmatchedPayments() {
        val expected = listOf(
            CashierZReport.HEADER.joinToString(","),
            "order,1,dukeni-almaty,7KQ2M9XD,2025-12-17T19:33:20Z,paid,5000,250000,0.02,0.02,5000.00,yes,tx1,,,0.02",
            "order,2,dukeni-almaty,05VA0QHP,2025-12-17T19:33:30Z,waiting,100,250000,0.0004,0,,,,,,0",
            "unmatched,,,,,no_order_memo,,,,0.5,,no,tx2,,,",
        ).joinToString("\r\n", postfix = "\r\n")
        assertEquals(expected, CashierZReport.build(book))
    }

    @Test
    fun theReportIsTheSameFileWhateverThePhonesLanguage() {
        // a comma as decimal separator (ru, kk, de) or other digits (ar) would break the CSV and its hash
        val default = Locale.getDefault()
        val expected = CashierZReport.build(book)
        try {
            for (language in listOf("ru", "kk", "de", "ar", "tr")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                assertEquals(language, expected, CashierZReport.build(book))
            }
        } finally {
            Locale.setDefault(default)
        }
        assertTrue(expected.contains(",5000.00,"))
    }

    @Test
    fun theProductTipAndMinedZecAreTheLastColumnsAndTheOldColumnsKeepTheirOrder() {
        assertEquals(
            listOf(
                "row", "order", "shop", "code", "issued_at", "status", "amount_kzt", "rate_kzt_per_zec",
                "expected_zec", "paid_zec", "paid_kzt_at_issue_rate", "confirmed", "txids", "product", "tip_kzt", "mined_zec",
            ),
            CashierZReport.HEADER,
        )
        val sold = paid.copy(item = "Шұбат 1 л, \"үлкен\"")
        val record = CashierZReport.orderRecord(CashierMatch.book(listOf(sold), entries, SHOP, ISSUED + 60, ISSUED).orders.single())
        assertEquals(CashierZReport.HEADER.size, record.size)
        assertEquals("Шұбат 1 л, \"үлкен\"", record[13])
        assertEquals("", record[14])
        assertEquals("0.02", record.last())
        assertEquals("tx1", record[12])
        val report = CashierZReport.build(CashierMatch.book(listOf(sold), entries, SHOP, ISSUED + 60, ISSUED))
        assertTrue(report.contains(",tx1,\"Шұбат 1 л, \"\"үлкен\"\"\",,0.02\r\n"))
        assertEquals(CashierZReport.HEADER.size, CashierZReport.unmatchedRecord(book.unmatched.single()).size)
    }

    @Test
    fun aProductNameShapedLikeAFormulaNeverStartsACell() {
        listOf("=1+1", "+7 777", "-5%", "@SUM(A1)").forEach { name ->
            val sold = paid.copy(item = name)
            val record = CashierZReport.orderRecord(CashierMatch.book(listOf(sold), entries, SHOP, ISSUED + 60, ISSUED).orders.single())
            assertEquals("'$name", record[CashierZReport.HEADER.indexOf("product")])
        }
    }

    @Test
    fun theMemoTextNeverReachesTheReport() {
        // a payer's memo is free text; the report has no column for it
        assertEquals(false, CashierZReport.build(book).contains("hello"))
    }

    @Test
    fun aPayersMemoShapedLikeAFormulaNeverStartsACell() {
        val memos = listOf(
            "=HYPERLINK(\"https://example.com\")", "+1+1", "-2+3", "@SUM(A1)",
            "AQ1|=cmd|7KQ2M9XD|x", "AQ1|-shop|7KQ2M9XD|x", "AQ1|dukeni-almaty|=1+1|x", "AQ1|dukeni-almaty|7KQ2M9XD|=1+1",
        )
        val payments = memos.mapIndexed { i, memo -> MemoJournal.entry("f$i", null, 0, BigDecimal("0.01"), listOf(memo)) }
        val report = CashierZReport.build(CashierMatch.book(listOf(paid), payments, SHOP, ISSUED + 60, ISSUED))
        val cells = report.split("\r\n").filter { it.isNotEmpty() }.flatMap { it.split(",") }
        assertEquals(listOf<String>(), cells.filter { it.isNotEmpty() && it[0] in "=+-@\t\r" })
    }

    @Test
    fun theSameDayGivesTheSameBytesAndHash() {
        val a = MemoJournalExport.sha256(MemoJournalExport.bytes(CashierZReport.build(book)))
        val b = MemoJournalExport.sha256(MemoJournalExport.bytes(CashierZReport.build(book.copy())))
        assertEquals(a, b)
        assertEquals(64, a.length)
    }

    @Test
    fun summary() {
        val s = CashierZReport.summary(book)
        assertEquals(2, s.orders)
        assertEquals(1, s.paidOrders)
        assertEquals(1, s.waitingOrders)
        assertEquals(0, BigDecimal("0.02").compareTo(s.paidZec))
        assertEquals(0, BigDecimal("5000").compareTo(s.paidKzt))
        assertEquals(1, s.unmatched)
        assertEquals(0, BigDecimal("0.5").compareTo(s.unmatchedZec))
    }

    @Test
    fun anOverpaidOrderWhosePaymentsAreMinedCountsAsPaid() {
        val twice = listOf(
            MemoJournal.entry("tx1", 100, ISSUED + 30, BigDecimal("0.02"), listOf(paid.memo)),
            MemoJournal.entry("tx2", 101, ISSUED + 40, BigDecimal("0.02"), listOf(paid.memo)),
        )
        val book = CashierMatch.book(listOf(paid, waiting), twice, SHOP, ISSUED + 60, ISSUED)
        assertEquals(OrderStatus.Overpaid, book.orders.first { it.order.number == 1 }.status)
        assertTrue(book.orders.first { it.order.number == 1 }.settled)
        assertEquals(1, CashierZReport.summary(book).paidOrders)
        // the second still unmined: the mined first one already paid the invoice, the second is extra
        val extraUnmined = listOf(twice[0], MemoJournal.entry("tx2", null, ISSUED + 40, BigDecimal("0.02"), listOf(paid.memo)))
        assertEquals(1, CashierZReport.summary(CashierMatch.book(listOf(paid, waiting), extraUnmined, SHOP, ISSUED + 60, ISSUED)).paidOrders)
        // two halves, one still unmined: the mined payments do not reach the invoice, not yet counted
        val half = listOf(
            MemoJournal.entry("tx1", 100, ISSUED + 30, BigDecimal("0.01"), listOf(paid.memo)),
            MemoJournal.entry("tx2", null, ISSUED + 40, BigDecimal("0.01"), listOf(paid.memo)),
        )
        assertEquals(0, CashierZReport.summary(CashierMatch.book(listOf(paid, waiting), half, SHOP, ISSUED + 60, ISSUED)).paidOrders)
    }

    @Test
    fun anOrderPaidByAnUnminedPaymentIsNotCountedAsPaid() {
        val unmined = listOf(MemoJournal.entry("tx1", null, ISSUED + 30, BigDecimal("0.02"), listOf(paid.memo)))
        val s = CashierZReport.summary(CashierMatch.book(listOf(paid, waiting), unmined, SHOP, ISSUED + 60, ISSUED))
        assertEquals(0, s.paidOrders)
    }

    @Test
    fun theDayRunsFromLocalMidnight() {
        val almaty = ZoneId.of("Asia/Almaty")
        val day = LocalDate.of(2025, 12, 18)
        // ISSUED is 00:33 on 18 Dec in Almaty (UTC+5) and still 17 Dec in UTC
        assertEquals(day, CashierDay.of(ISSUED, almaty))
        assertEquals(listOf(1, 2), CashierDay.orders(listOf(paid, waiting), day, almaty).map { it.number })
        assertEquals(emptyList<Int>(), CashierDay.orders(listOf(paid, waiting), day, ZoneId.of("UTC")).map { it.number })
        assertEquals("z-report-dukeni-almaty-2025-12-18.csv", CashierZReport.fileName(SHOP, day))
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
    }
}
