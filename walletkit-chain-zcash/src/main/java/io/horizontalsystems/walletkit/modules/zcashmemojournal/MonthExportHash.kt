package io.horizontalsystems.walletkit.modules.zcashmemojournal

import java.time.YearMonth

/**
 * The SHA-256 of the monthly report last exported, and the month it covers. It is shown under the
 * report line only while that month is picked: another month's file has another hash.
 */
data class MonthExportHash(val month: YearMonth, val sha256: String) {
    fun forMonth(shown: YearMonth): String? = sha256.takeIf { shown == month }
}

/** A month report ready to write: the month it covers, the CSV and its file name. */
data class MonthReportCsv(val month: YearMonth, val csv: String, val fileName: String)
