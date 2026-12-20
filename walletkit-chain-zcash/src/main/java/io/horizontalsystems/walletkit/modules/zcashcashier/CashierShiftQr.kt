package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalExport
import java.time.LocalDate

/**
 * The day's figures as one QR code for the accountant: the shop, the date, the number of orders
 * and of paid ones (with how they were paid when not all came in one payment, [CashierMixLine]), the times of the first and last orders, the totals in tenge and ZEC as the day's summary shows them, and the SHA-256
 * of the day's Z-report file, so the CSV sent later can be checked against it. It never carries an
 * address, a memo, an invoice code or a txid: those stay in the CSV.
 */
object CashierShiftQr {
    private const val TITLE = "Z-report"

    /** With [hours], the local times of the day's first and last orders follow the counts. */
    fun payload(shop: String, date: LocalDate, summary: CashierSummary, csvSha256: String, hours: CashierShiftHours? = null): String =
        listOfNotNull(
            TITLE,
            "shop: $shop",
            "date: $date",
            "orders: ${summary.orders}",
            "paid: ${summary.paidOrders}",
            CashierMixLine.qr(summary.mix),
            hours?.let { "first_order: ${it.firstText}" },
            hours?.let { "last_order: ${it.lastText}" },
            "total_kzt: ${OrderMemo.plainKzt(summary.paidKzt)}",
            "total_zec: ${summary.paidZec.stripTrailingZeros().toPlainString()}",
            "csv_sha256: $csvSha256",
        ).joinToString("\n")

    /** The payload of [book]: the hash is that of the file the Z-report export writes now. */
    fun of(shop: String, date: LocalDate, book: CashierBook, hours: CashierShiftHours? = null): String {
        val sha256 = MemoJournalExport.sha256(MemoJournalExport.bytes(CashierZReport.build(book)))
        return payload(shop, date, CashierZReport.summary(book), sha256, hours)
    }
}
