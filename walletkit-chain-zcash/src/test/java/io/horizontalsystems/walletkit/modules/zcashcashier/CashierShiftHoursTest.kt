package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/**
 * docs/CASHIER.md#z-report: the Z-report's first and last order of the day, by when they were
 * issued, in the shop's local time. Times only: no amount, address, memo or code.
 */
class CashierShiftHoursTest {
    // Kazakhstan's time, as a fixed offset so the test does not depend on the JDK's zone data
    private val almaty = ZoneOffset.ofHours(5)
    private val day = LocalDate.of(2026, 12, 17)

    private fun order(number: Int, utc: String) = ShopOrder(
        number, "dukeni-almaty", "CODE000$number", BigDecimal("1000"), BigDecimal("250000"), BigDecimal("0.004"),
        Instant.parse(utc).epochSecond, Instant.parse(utc).epochSecond + 900,
    )

    private fun hours(vararg orders: ShopOrder, date: LocalDate = day) = CashierShiftHours.of(orders.toList(), date, almaty)

    @Test
    fun aDayWithoutOrdersHasNoHours() {
        assertNull(hours())
        // an order of another day does not make one
        assertNull(hours(order(1, "2026-12-16T10:00:00Z")))
    }

    @Test
    fun oneOrderIsBothTheFirstAndTheLast() {
        val hours = hours(order(1, "2026-12-17T04:12:30Z"))!!
        assertEquals("09:12", hours.firstText)
        assertEquals("09:12", hours.lastText)
    }

    @Test
    fun ordersAcrossLocalMidnightBelongToTheirOwnDay() {
        // 23:59:59 on 16 December in Almaty, then 00:00 and 18:40 on 17 December
        val late = order(1, "2026-12-16T18:59:59Z")
        val midnight = order(2, "2026-12-16T19:00:00Z")
        val evening = order(3, "2026-12-17T13:40:00Z")
        val today = hours(late, midnight, evening)!!
        assertEquals("00:00", today.firstText)
        assertEquals("18:40", today.lastText)
        val yesterday = hours(late, midnight, evening, date = day.minusDays(1))!!
        assertEquals("23:59", yesterday.firstText)
        assertEquals("23:59", yesterday.lastText)
    }

    @Test
    fun theFirstAndLastAreByTimeNotByOrderNumber() {
        // order 2 was issued before order 1 (the phone's clock was set back between them)
        val hours = hours(order(1, "2026-12-17T08:00:00Z"), order(2, "2026-12-17T05:30:00Z"), order(3, "2026-12-17T07:00:00Z"))!!
        assertEquals("10:30", hours.firstText)
        assertEquals("13:00", hours.lastText)
    }

    @Test
    fun theShiftQrCarriesTheHoursOnlyWhenThereAreSome() {
        val summary = CashierSummary(2, 1, 1, BigDecimal("0.02"), BigDecimal("5000"), 0, BigDecimal.ZERO)
        val withHours = CashierShiftQr.payload("dukeni-almaty", day, summary, "ab".repeat(32), hours(order(1, "2026-12-17T04:12:00Z"), order(2, "2026-12-17T13:40:00Z")))
        assertTrue(withHours, withHours.contains("\nfirst_order: 09:12\nlast_order: 18:40\n"))
        val without = CashierShiftQr.payload("dukeni-almaty", day, summary, "ab".repeat(32))
        assertFalse(without, without.contains("first_order"))
    }

    @Test
    fun theShiftQrIsTheSameTextWhateverThePhonesLanguage() {
        // another phone scans and compares it: a decimal comma or other digits would make it differ
        val summary = CashierSummary(2, 1, 1, BigDecimal("0.0201"), BigDecimal("5025.5"), 0, BigDecimal.ZERO)
        val hours = hours(order(1, "2026-12-17T04:12:00Z"), order(2, "2026-12-17T13:40:00Z"))
        fun qr() = CashierShiftQr.payload("dukeni-almaty", day, summary, "ab".repeat(32), hours)
        val expected = qr()
        val default = Locale.getDefault()
        try {
            for (language in listOf("ru", "kk", "ar", "fa")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                assertEquals(language, expected, qr())
            }
        } finally {
            Locale.setDefault(default)
        }
        assertTrue(expected, expected.contains("\ntotal_kzt: 5025.5\ntotal_zec: 0.0201\n"))
    }
}
