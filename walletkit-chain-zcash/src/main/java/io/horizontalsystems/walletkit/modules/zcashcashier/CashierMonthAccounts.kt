package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalCsv
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The conventional fee of ZIP 317: 5 000 zatoshi per logical action, at least 2 actions. */
object Zip317Fee {
    val MARGINAL_FEE = BigDecimal("0.00005")
    const val GRACE_ACTIONS = 2

    fun fee(logicalActions: Int): BigDecimal = MARGINAL_FEE.multiply(BigDecimal(maxOf(GRACE_ACTIONS, logicalActions)))

    /** Whether [fee] is a fee ZIP 317 gives for some number of actions: a positive multiple of 5 000 zatoshi, at least 10 000. */
    fun isConventional(fee: BigDecimal): Boolean =
        fee >= fee(GRACE_ACTIONS) && fee.remainder(MARGINAL_FEE).signum() == 0
}

/**
 * One line of a shop's month: a sale (a mined payment of one of its orders) or a refund (mined).
 * Tenge is at the order's rate of issue, the rate of [rateDate]: the only dated rate the app holds,
 * since it keeps no tenge rate for past dates. A refund's [feeZec] is what the shop paid the
 * network to send it (ZIP 317); a sale has none, its buyer paid it. [check] marks a payment that
 * also paid other orders: its split is a guess to check by hand.
 */
data class ShopMonthLine(
    val refund: Boolean,
    val at: Long,
    val orderNumber: Int,
    val item: String?,
    val zec: BigDecimal,
    val rateKztPerZec: BigDecimal,
    val rateDate: Long,
    val txId: String,
    val sourceTxId: String? = null,
    val feeZec: BigDecimal = BigDecimal.ZERO,
    val check: Boolean = false,
) {
    val kzt: BigDecimal get() = CashierAmount.kztFor(zec, rateKztPerZec)
    val feeKzt: BigDecimal get() = CashierAmount.kztFor(feeZec, rateKztPerZec)
}

/** A shop's month: its lines, oldest first, and their totals, each tenge total the sum of its column. */
data class ShopMonthReport(val month: YearMonth, val lines: List<ShopMonthLine>) {
    private val sales get() = lines.filterNot { it.refund }
    private val returns get() = lines.filter { it.refund }

    val salesZec: BigDecimal get() = sales.sum { it.zec }
    val salesKzt: BigDecimal get() = sales.sum { it.kzt }
    val refundsZec: BigDecimal get() = returns.sum { it.zec }
    val refundsKzt: BigDecimal get() = returns.sum { it.kzt }
    val feesZec: BigDecimal get() = lines.sum { it.feeZec }
    val feesKzt: BigDecimal get() = lines.sum { it.feeKzt }

    /** Sales less refunds less fees. */
    val netZec: BigDecimal get() = salesZec - refundsZec - feesZec
    val netKzt: BigDecimal get() = salesKzt - refundsKzt - feesKzt

    private fun List<ShopMonthLine>.sum(value: (ShopMonthLine) -> BigDecimal) = fold(BigDecimal.ZERO) { acc, l -> acc + value(l) }
}

/**
 * The monthly accounts of a shop, for its accountant: the month's mined payments of the cashier's
 * orders as sales, and the month's mined refunds, in ZEC and tenge, with the fees the shop paid.
 * A month is counted in [zone], by block time; a payment or refund not mined yet is not in it.
 * Payments without an order are not sales here: they stay in the memo journal's monthly report.
 */
object CashierMonthAccounts {
    fun report(
        ledger: CashierLedger,
        refunds: CashierRefundBook,
        entries: List<MemoJournalEntry>,
        month: YearMonth,
        zone: ZoneId,
    ): ShopMonthReport {
        val first = month.atDay(1).atStartOfDay(zone).toEpochSecond()
        val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toEpochSecond()
        val orders = ledger.orders.associateBy { it.shop to it.code }
        val sales = CashierMatch.payments(entries)
            .filter { it.confirmed && it.timestamp in first until end && it.amount.signum() > 0 }
            .mapNotNull { p ->
                orders[p.shop to p.code]?.let { o ->
                    ShopMonthLine(false, p.timestamp, o.number, o.item, p.amount, o.rateKztPerZec, o.issuedAt, p.txId, check = p.shared)
                }
            }
        val returns = refunds.refunds
            .filter { it.stage == RefundStage.Confirmed && (it.minedAt ?: -1) in first until end }
            .map { r ->
                val order = orders[r.shop to r.code]
                ShopMonthLine(
                    refund = true,
                    at = r.minedAt ?: 0,
                    orderNumber = r.orderNumber,
                    item = order?.item,
                    zec = r.amountZec,
                    rateKztPerZec = r.rateKztPerZec,
                    rateDate = order?.issuedAt ?: r.requestedAt,
                    txId = r.sentTxId.orEmpty(),
                    sourceTxId = r.sourceTxIds.first(),
                    feeZec = r.feeZec ?: BigDecimal.ZERO,
                    // a fee no number of ZIP-317 actions gives, or none known: checked by hand
                    check = r.feeZec?.let { !Zip317Fee.isConventional(it) } ?: true,
                )
            }
        return ShopMonthReport(month, (sales + returns).sortedWith(compareBy({ it.at }, { it.refund }, { it.txId })))
    }
}

/**
 * The month as a CSV that 1C and Excel with Russian or Kazakh regional settings open as columns:
 * UTF-8 with a BOM, `;` between fields, CRLF, a decimal comma, no thousands separator, dates as
 * dd.MM.yyyy. Refunds and fees are negative, so a column's sum is the month's net. The one field a
 * person typed (the product) is made harmless if it starts like a formula.
 */
object CashierMonthCsv {
    const val BOM = "\uFEFF"

    val HEADER = listOf(
        "Дата", "Время", "Операция", "Заказ", "Товар", "Сумма ZEC", "Курс ₸ за 1 ZEC", "Дата курса",
        "Сумма ₸", "Комиссия ZEC", "Комиссия ₸", "Транзакция", "Исходная транзакция", "Проверить",
    )

    const val SALE = "Продажа"
    const val REFUND = "Возврат"
    const val TOTAL_SALES = "Итого продажи"
    const val TOTAL_REFUNDS = "Итого возвраты"
    const val TOTAL_FEES = "Итого комиссии"
    const val TOTAL_NET = "Итого"

    private val DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    private val TIME = DateTimeFormatter.ofPattern("HH:mm:ss")
    private val quoteTriggers = setOf(';', '"', '\n', '\r')

    fun fileName(shop: String, month: YearMonth) = "shop-month-$shop-$month.csv"

    fun build(report: ShopMonthReport, zone: ZoneId): String = buildString {
        append(BOM)
        record(HEADER)
        report.lines.forEach { l ->
            val at = Instant.ofEpochSecond(l.at).atZone(zone)
            val sign = if (l.refund) -1 else 1
            record(
                listOf(
                    at.format(DATE),
                    at.format(TIME),
                    if (l.refund) REFUND else SALE,
                    l.orderNumber.toString(),
                    MemoJournalCsv.neutralize(l.item.orEmpty()),
                    number(l.zec.multiply(BigDecimal(sign))),
                    number(l.rateKztPerZec),
                    Instant.ofEpochSecond(l.rateDate).atZone(zone).format(DATE),
                    number(l.kzt.multiply(BigDecimal(sign)), 2),
                    number(l.feeZec.negate()),
                    number(l.feeKzt.negate(), 2),
                    l.txId,
                    l.sourceTxId.orEmpty(),
                    if (l.check) "да" else "",
                ),
            )
        }
        total(TOTAL_SALES, report.salesZec, report.salesKzt, BigDecimal.ZERO, BigDecimal.ZERO)
        total(TOTAL_REFUNDS, report.refundsZec.negate(), report.refundsKzt.negate(), BigDecimal.ZERO, BigDecimal.ZERO)
        total(TOTAL_FEES, BigDecimal.ZERO, BigDecimal.ZERO, report.feesZec.negate(), report.feesKzt.negate())
        total(TOTAL_NET, report.salesZec - report.refundsZec, report.salesKzt - report.refundsKzt, report.feesZec.negate(), report.feesKzt.negate())
    }

    private fun StringBuilder.total(name: String, zec: BigDecimal, kzt: BigDecimal, feeZec: BigDecimal, feeKzt: BigDecimal) =
        record(listOf("", "", name, "", "", number(zec), "", "", number(kzt, 2), number(feeZec), number(feeKzt, 2), "", "", ""))

    /** [value] as 1C and Russian Excel read a number: a decimal comma, no exponent, [scale] decimals when given. */
    fun number(value: BigDecimal, scale: Int? = null): String {
        val v = if (scale != null) value.setScale(scale, RoundingMode.HALF_UP) else value.stripTrailingZeros()
        val plain = if (v.signum() == 0 && scale == null) "0" else v.toPlainString()
        return plain.replace('.', ',')
    }

    internal fun field(value: String): String =
        if (value.any { it in quoteTriggers }) "\"" + value.replace("\"", "\"\"") + "\"" else value

    private fun StringBuilder.record(fields: List<String>) {
        fields.joinTo(this, separator = ";") { field(it) }
        append("\r\n")
    }
}
