package io.horizontalsystems.walletkit.modules.zcashcashier

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * When the day's first and last orders were issued, in the shop's local time. Times are not
 * amounts: *Hide totals* does not hide them.
 */
data class CashierShiftHours(val first: LocalTime, val last: LocalTime) {
    val firstText: String get() = first.format(HH_MM)
    val lastText: String get() = last.format(HH_MM)

    companion object {
        private val HH_MM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        /**
         * The first and last of [orders] issued on [date] in [zone] (by the time they were issued,
         * not by number); null when none was issued that day.
         */
        fun of(orders: List<ShopOrder>, date: LocalDate, zone: ZoneId): CashierShiftHours? {
            val times = CashierDay.orders(orders, date, zone).map { it.issuedAt }
            val first = times.minOrNull() ?: return null
            return CashierShiftHours(time(first, zone), time(times.max(), zone))
        }

        private fun time(epochSeconds: Long, zone: ZoneId): LocalTime = Instant.ofEpochSecond(epochSeconds).atZone(zone).toLocalTime()
    }
}
