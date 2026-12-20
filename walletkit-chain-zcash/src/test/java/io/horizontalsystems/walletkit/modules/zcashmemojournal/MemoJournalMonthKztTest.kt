package io.horizontalsystems.walletkit.modules.zcashmemojournal

import io.horizontalsystems.walletkit.modules.zcashcashier.ShopOrder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset

/** docs/THREAT_MODEL.md claim 68: the tenge column of a shop wallet's monthly report. */
class MemoJournalMonthKztTest {
    private val almaty = ZoneOffset.ofHours(5)
    private val december = YearMonth.of(2026, 12)
    private val issued = Instant.parse("2026-12-02T05:00:00Z").epochSecond

    private fun order(number: Int, code: String, rate: String, shop: String = SHOP) =
        ShopOrder(number, shop, code, BigDecimal("5000"), BigDecimal(rate), BigDecimal("0.02"), issued, issued + 900)

    private fun tx(id: String, utc: String, zec: String, memos: List<String>, incoming: Boolean = true) =
        MemoJournal.entry(id, 4_763_000, Instant.parse(utc).epochSecond, BigDecimal(zec), memos, incoming)

    private fun csv(orders: List<ShopOrder>?, vararg entries: MemoJournalEntry) =
        MemoJournalMonth.csv(MemoJournalMonth.report(entries.toList(), december, almaty), almaty, orders)

    private val first = order(1, "7KQ2M9XD", "250000")
    private val second = order(2, "3HN8P4TW", "262500.5")

    @Test
    fun aPaymentOfAnInvoiceIsWorthItsZecAtTheInvoicesRate() {
        assertEquals(
            HEADER +
                "2026-12,2026-12-02T10:01:00+05:00,a,in,0.02,5000,250000\r\n" +
                "2026-12,,,total_in,0.02,,\r\n" +
                "2026-12,,,total_out,0,,\r\n" +
                "2026-12,,,change,0.02,,\r\n" +
                "2026-12,,,total_in_with_rate,0.02,5000,rows with a rate only\r\n",
            csv(listOf(first), tx("a", "2026-12-02T05:01:00Z", "0.02", listOf(first.memo))),
        )
    }

    @Test
    fun aTransactionNamingNoInvoiceOfTheBookHasNoRateAndStaysOutOfTheTengeTotal() {
        val unknown = order(9, "9WX4R7TB", "1")
        assertEquals(
            HEADER +
                "2026-12,2026-12-02T10:01:00+05:00,a,in,0.02,5000,250000\r\n" +
                "2026-12,2026-12-02T11:00:00+05:00,b,in,0.5,,no rate\r\n" +
                "2026-12,2026-12-02T12:00:00+05:00,c,in,0.1,,no rate\r\n" +
                "2026-12,2026-12-02T13:00:00+05:00,d,out,0.01,,no rate\r\n" +
                "2026-12,,,total_in,0.62,,\r\n" +
                "2026-12,,,total_out,0.01,,\r\n" +
                "2026-12,,,change,0.61,,\r\n" +
                "2026-12,,,total_in_with_rate,0.02,5000,rows with a rate only\r\n",
            csv(
                listOf(first),
                tx("a", "2026-12-02T05:01:00Z", "0.02", listOf(first.memo)),
                // an invoice code the book does not hold, and a transaction without a memo
                tx("b", "2026-12-02T06:00:00Z", "0.5", listOf(unknown.memo)),
                tx("c", "2026-12-02T07:00:00Z", "0.1", emptyList()),
                // outgoing is never an invoice payment, whatever its memo says
                tx("d", "2026-12-02T08:00:00Z", "0.01", listOf(first.memo), incoming = false),
            ),
        )
    }

    @Test
    fun twoInvoicesOfOneDayEachUseTheirOwnRateAndOneTransactionNamingBothHasNone() {
        assertEquals(
            HEADER +
                "2026-12,2026-12-02T10:01:00+05:00,a,in,0.02,5000,250000\r\n" +
                "2026-12,2026-12-02T10:02:00+05:00,b,in,0.0190476,5000,262500.5\r\n" +
                "2026-12,2026-12-02T10:03:00+05:00,c,in,0.04,,no rate\r\n" +
                "2026-12,,,total_in,0.0790476,,\r\n" +
                "2026-12,,,total_out,0,,\r\n" +
                "2026-12,,,change,0.0790476,,\r\n" +
                "2026-12,,,total_in_with_rate,0.0390476,10000,rows with a rate only\r\n",
            csv(
                listOf(first, second),
                tx("a", "2026-12-02T05:01:00Z", "0.02", listOf(first.memo)),
                // 0.0190476 × 262500.5 = 5000.0045238: rounded half up to the tiyn
                tx("b", "2026-12-02T05:02:00Z", "0.0190476", listOf(second.memo)),
                tx("c", "2026-12-02T05:03:00Z", "0.04", listOf(first.memo, second.memo)),
            ),
        )
    }

    @Test
    fun theSameCodeUnderAnotherShopHasNoRate() {
        val elsewhere = order(1, "7KQ2M9XD", "250000", shop = "baska-dukeni")
        assertEquals(
            mapOf<String, BigDecimal>(),
            MemoJournalMonthKzt.rates(listOf(tx("a", "2026-12-02T05:01:00Z", "0.02", listOf(elsewhere.memo))), listOf(first)),
        )
        assertEquals(
            mapOf("a" to BigDecimal("250000")),
            MemoJournalMonthKzt.rates(listOf(tx("a", "2026-12-02T05:01:00Z", "0.02", listOf(first.memo))), listOf(first)),
        )
    }

    @Test
    fun withoutABookTheFileIsAsBefore() {
        assertEquals(
            "month,date,txid,direction,amount_zec\r\n" +
                "2026-12,2026-12-02T10:01:00+05:00,a,in,0.02\r\n" +
                "2026-12,,,total_in,0.02\r\n" +
                "2026-12,,,total_out,0\r\n" +
                "2026-12,,,change,0.02\r\n",
            csv(null, tx("a", "2026-12-02T05:01:00Z", "0.02", listOf(first.memo))),
        )
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val HEADER = "month,date,txid,direction,amount_zec,amount_kzt,kzt_per_zec\r\n"
    }
}
