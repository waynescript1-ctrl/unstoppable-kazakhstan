package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalCsv
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The cashier's day: from local midnight to the next one, in epoch seconds. */
object CashierDay {
    fun start(date: LocalDate, zone: ZoneId): Long = date.atStartOfDay(zone).toEpochSecond()

    fun end(date: LocalDate, zone: ZoneId): Long = date.plusDays(1).atStartOfDay(zone).toEpochSecond()

    fun of(epochSeconds: Long, zone: ZoneId): LocalDate = Instant.ofEpochSecond(epochSeconds).atZone(zone).toLocalDate()

    /**
     * The cashier's book of the day of [now]: the orders issued that day, and the earlier orders
     * the day still has business with, matched with [entries]; payments without an order count
     * from local midnight on.
     *
     * An earlier order is on the day's book when a payment for it came that day (or is still
     * unmined), or when nothing has paid it yet and its invoice was still open at midnight: an
     * order issued at 23:55 and paid at 00:02 is paid today, never an "unknown order". A payment
     * for an order of the ledger that is on another day's book is not listed as unmatched. An
     * unpaid order still open by blocks at [tipHeight] stays on the book whatever the clock says,
     * even one dated after today (issued while the clock was ahead, then set right).
     */
    fun book(ledger: CashierLedger, entries: List<MemoJournalEntry>, now: Long, zone: ZoneId, tipHeight: Long? = null): CashierBook {
        val date = of(now, zone)
        val from = start(date, zone)
        val to = end(date, zone)
        val payments = CashierMatch.payments(entries).groupBy { it.shop to it.code }
        val orders = ledger.orders.filter { order ->
            val own = payments[order.shop to order.code].orEmpty()
            when {
                order.issuedAt in from until to -> true
                own.any { !it.confirmed || it.timestamp >= from } -> true
                // dated after today: issued while the clock was ahead, then set right; today's
                // business only while still open by blocks (a payment for it is seen above)
                order.issuedAt >= to -> own.isEmpty() && stillOpen(order, tipHeight)
                else -> own.isEmpty() && (order.expiresAt > from || stillOpen(order, tipHeight))
            }
        }
        return CashierMatch.book(orders, entries, ledger.shop, now, from, known = ledger.orders, tipHeight = tipHeight)
            .copy(day = from until to)
    }

    private fun stillOpen(order: ShopOrder, tipHeight: Long?): Boolean {
        val expiry = order.expiryHeight ?: return false
        return tipHeight != null && tipHeight < expiry
    }

    /** The orders issued on [date]. */
    fun orders(orders: List<ShopOrder>, date: LocalDate, zone: ZoneId): List<ShopOrder> {
        val from = start(date, zone)
        val to = end(date, zone)
        return orders.filter { it.issuedAt in from until to }
    }
}

/**
 * The day's figures the cashier screen and the Z-report show. [paidZec] and [paidKzt] are the
 * money mined that day for the day's orders (an Underpaid order's mined part included, an unmined
 * payment or one mined on another day left out), in tenge at the rate of each order's issue.
 * [paidOrders] counts an order on the day the payment with which its mined payments reached the
 * invoice was mined: an order paid in parts across midnight is paid on the second day, and a
 * second payment the next day adds its money then, not the order again.
 */
data class CashierSummary(
    val orders: Int,
    val paidOrders: Int,
    val waitingOrders: Int,
    val paidZec: BigDecimal,
    val paidKzt: BigDecimal,
    val unmatched: Int,
    val unmatchedZec: BigDecimal,
    /** The day's paid orders against the payments the viewing key sees ([CashierReconcile]). */
    val reconciliation: CashierReconciliation = CashierReconciliation(),
    /** When the day's first and last orders were issued; null on a day without orders. */
    val hours: CashierShiftHours? = null,
    /** How the paid orders were paid: one payment, in parts, or together with other orders. */
    val mix: CashierPaymentMix = CashierPaymentMix(),
)

/** A Z-report ready to share: the CSV and its [CashierZReport.recordsLine] for the share text. */
data class ZReportExport(val csv: String, val records: String)

/**
 * The end-of-day report: every order of the day with what was received for it, then every
 * payment that matched no order. CSV as the memo journal writes it (RFC 4180, CRLF), exported
 * with the journal's code, so the file carries a UTF-8 BOM and its SHA-256 travels with it.
 */
object CashierZReport {
    val HEADER = listOf(
        "row", "order", "shop", "code", "issued_at", "status", "amount_kzt", "rate_kzt_per_zec",
        "expected_zec", "paid_zec", "paid_kzt_at_issue_rate", "confirmed", "txids", "product",
        // the tip included in amount_kzt, added last so the earlier columns keep their place
        "tip_kzt",
        // the part of paid_zec mined on the report's day, what the day's totals count; last, for the same reason
        "mined_zec",
    )

    fun fileName(shop: String, date: LocalDate) = "z-report-$shop-$date.csv"

    /** How many records [build] writes for [book] after the header, orders and unmatched payments apart. */
    fun recordsLine(book: CashierBook): String =
        "records: ${book.orders.size + book.unmatched.size} (orders: ${book.orders.size}, unmatched: ${book.unmatched.size})"

    fun build(book: CashierBook): String = buildString {
        appendRecord(HEADER)
        book.orders.sortedBy { it.order.number }.forEach { appendRecord(orderRecord(it, book.day)) }
        book.unmatched.forEach { appendRecord(unmatchedRecord(it)) }
    }

    /** The record of [state]; its mined_zec counts only payments mined in [day] when one is given. */
    fun orderRecord(state: OrderState, day: LongRange? = null): List<String> {
        val order = state.order
        return listOf(
            "order",
            order.number.toString(),
            order.shop,
            order.code,
            Instant.ofEpochSecond(order.issuedAt).toString(),
            status(state.status),
            OrderMemo.plainKzt(order.amountKzt),
            order.rateKztPerZec.stripTrailingZeros().toPlainString(),
            order.amountZec.stripTrailingZeros().toPlainString(),
            state.paid.stripTrailingZeros().toPlainString(),
            if (state.payments.isEmpty()) "" else state.paidKzt.toPlainString(),
            if (state.payments.isEmpty()) "" else yesNo(state.confirmed),
            state.payments.joinToString(";") { it.txId },
            // the one field a person typed: made harmless if it starts like a formula
            MemoJournalCsv.neutralize(order.item.orEmpty()),
            order.tipKzt?.let { OrderMemo.plainKzt(it) }.orEmpty(),
            state.minedZecIn(day).stripTrailingZeros().toPlainString(),
        )
    }


    fun unmatchedRecord(payment: UnmatchedPayment): List<String> = listOf(
        "unmatched",
        "",
        payment.shop.orEmpty(),
        payment.code.orEmpty(),
        if (payment.timestamp > 0) Instant.ofEpochSecond(payment.timestamp).toString() else "",
        reason(payment.reason),
        "",
        "",
        "",
        payment.amount.stripTrailingZeros().toPlainString(),
        "",
        yesNo(payment.confirmed),
        payment.txId,
        "",
        "",
        "",
    )

    fun summary(
        book: CashierBook,
        reconciliation: CashierReconciliation = CashierReconciliation(),
        hours: CashierShiftHours? = null,
    ): CashierSummary {
        // the money mined for each order on the book's day: a payment not mined yet may drop out,
        // and one mined on another day is that day's, so neither is in this total
        val mined = book.orders.map { state -> state to state.minedZecIn(book.day) }
        val paid = book.orders.filter { it.paidOn(book.day) }
        return CashierSummary(
            orders = book.orders.size,
            // an order paid by a payment not mined yet is not counted as paid
            paidOrders = paid.size,
            waitingOrders = book.orders.count { it.status == OrderStatus.Waiting },
            paidZec = mined.fold(BigDecimal.ZERO) { acc, (_, zec) -> acc + zec },
            paidKzt = mined.fold(BigDecimal.ZERO) { acc, (s, zec) -> acc + CashierAmount.kztFor(zec, s.order.rateKztPerZec) },
            unmatched = book.unmatched.size,
            unmatchedZec = book.unmatched.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount },
            reconciliation = reconciliation,
            hours = hours,
            mix = CashierPaymentMix.of(paid),
        )
    }

    /**
     * The summary the cashier screen shows for [date]: the figures of [book], its reconciliation
     * against [entries], and the times of the first and last orders of [ledger] issued that day.
     */
    fun daySummary(book: CashierBook, ledger: CashierLedger, entries: List<MemoJournalEntry>, date: LocalDate, zone: ZoneId): CashierSummary =
        summary(book, CashierReconcile.of(book, entries, date, zone), CashierShiftHours.of(ledger.orders, date, zone))

    private fun status(status: OrderStatus) = when (status) {
        OrderStatus.Waiting -> "waiting"
        OrderStatus.Expired -> "expired"
        OrderStatus.Paid -> "paid"
        OrderStatus.Underpaid -> "underpaid"
        OrderStatus.Overpaid -> "overpaid"
    }

    private fun reason(reason: UnmatchedReason) = when (reason) {
        UnmatchedReason.UnknownOrder -> "unknown_order"
        UnmatchedReason.WrongShop -> "wrong_shop"
        UnmatchedReason.NoOrderMemo -> "no_order_memo"
        UnmatchedReason.ShopNotSet -> "shop_not_set"
    }

    private fun yesNo(value: Boolean) = if (value) "yes" else "no"

    // Every field is a number, a slug, a code, a txid or a fixed word, none of which can start a
    // formula, except the product name, which is neutralized in orderRecord
    private fun StringBuilder.appendRecord(fields: List<String>) {
        fields.joinTo(this, separator = ",") { MemoJournalCsv.field(it) }
        append("\r\n")
    }
}

// what came in for the order in payments mined in [day] (every mined one with no day): an unmined
// one may still drop out
private fun OrderState.minedZecIn(day: LongRange?): BigDecimal =
    payments.filter { it.minedOn(day) }.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount }

// mined, in [day] when one is given; a block time not known yet (0) is taken as the book's day,
// so the payment is counted somewhere rather than nowhere
private fun OrderPayment.minedOn(day: LongRange?): Boolean =
    confirmed && (day == null || timestamp <= 0 || timestamp in day)

// settled, and with no day or on [day]: the payment with which the mined ones reached the
// invoice was mined in it
private fun OrderState.paidOn(day: LongRange?): Boolean {
    val reached = CashierMatch.covering(order, payments)?.lastOrNull()
    return settled && reached?.minedOn(day) == true
}
