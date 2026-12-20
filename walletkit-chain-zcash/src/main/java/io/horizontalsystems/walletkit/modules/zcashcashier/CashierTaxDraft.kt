package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** A tax half-year: H1 is January to June, H2 July to December. */
data class TaxHalfYear(val year: Int, val second: Boolean) {
    val first: LocalDate get() = LocalDate.of(year, if (second) Month.JULY else Month.JANUARY, 1)

    /** The last day of the half-year, inclusive. */
    val last: LocalDate get() = first.plusMonths(HALF_MONTHS).minusDays(1)

    operator fun contains(date: LocalDate): Boolean = !date.isBefore(first) && !date.isAfter(last)

    override fun toString() = "$year-H${if (second) 2 else 1}"

    companion object {
        private const val HALF_MONTHS = 6L

        fun of(date: LocalDate) = TaxHalfYear(date.year, date.monthValue > Month.JUNE.value)
    }
}

/**
 * One day of the draft, taken from that day's Z-report figures ([CashierZReport.summary]): the money mined
 * that day for the cashier's orders, in tenge at each order's rate of issue (the ZEC price converted
 * with the National Bank's tenge rate of that day), and the refunds mined that day at the rate the
 * refunded sale was booked at. Payments that matched no order are counted apart in [unmatchedZec]:
 * they have no tenge rate and are for the accountant to look at by hand.
 */
data class TaxDraftDay(
    val date: LocalDate,
    val salesZec: BigDecimal,
    val salesKzt: BigDecimal,
    val refundsZec: BigDecimal = BigDecimal.ZERO,
    val refundsKzt: BigDecimal = BigDecimal.ZERO,
    val unmatchedZec: BigDecimal = BigDecimal.ZERO,
) {
    val netKzt: BigDecimal get() = salesKzt - refundsKzt

    /** The day's tenge per ZEC of its sales (one rate a day unless orders of several days were paid); null without sales. */
    val rateKztPerZec: BigDecimal?
        get() = salesZec.takeIf { it.signum() > 0 }?.let { salesKzt.divide(it, 2, RoundingMode.HALF_UP) }

    val empty: Boolean
        get() = salesZec.signum() == 0 && refundsZec.signum() == 0 && unmatchedZec.signum() == 0

    companion object {
        /**
         * The day of [book] ([CashierDay.book] of [date]) with [refunds] mined that day. Of the
         * payments without an order, only those mined in the day count: the book lists every one
         * from its midnight on.
         */
        fun of(date: LocalDate, book: CashierBook, refunds: List<CashierRefundEntry>): TaxDraftDay {
            val summary = CashierZReport.summary(book)
            val day = book.day
            return TaxDraftDay(
                date = date,
                salesZec = summary.paidZec,
                salesKzt = summary.paidKzt,
                refundsZec = refunds.fold(BigDecimal.ZERO) { acc, r -> acc + r.amountZec },
                refundsKzt = refunds.fold(BigDecimal.ZERO) { acc, r -> acc + r.amountKzt },
                unmatchedZec = book.unmatched.filter { it.confirmed && day != null && it.timestamp in day }
                    .fold(BigDecimal.ZERO) { acc, p -> acc + p.amount },
            )
        }
    }
}

/**
 * A DRAFT of the half-year figures of form 910.00 (simplified declaration) for the shop's
 * accountant, not a filing: income is sales less refunds, in tenge; the tax is income times
 * [ratePercent], half of it individual income tax and half social tax, the social tax before the
 * social contributions paid are taken off it. The rate is a parameter: the rate in force and any
 * local change of it are for the accountant to check. Network fees are not taken off, since the
 * simplified regime taxes income, not profit. [coveredFrom]..[coveredTo] are the days the cashier
 * still holds; a half-year with days outside them is not [complete].
 */
data class TaxDraft910(
    val period: TaxHalfYear,
    val days: List<TaxDraftDay>,
    val ratePercent: BigDecimal,
    val coveredFrom: LocalDate?,
    val coveredTo: LocalDate?,
) {
    val salesZec: BigDecimal get() = days.sum { it.salesZec }
    val salesKzt: BigDecimal get() = days.sum { it.salesKzt }
    val refundsZec: BigDecimal get() = days.sum { it.refundsZec }
    val refundsKzt: BigDecimal get() = days.sum { it.refundsKzt }
    val unmatchedZec: BigDecimal get() = days.sum { it.unmatchedZec }

    /** Sales less refunds, never below zero. */
    val incomeKzt: BigDecimal get() = (salesKzt - refundsKzt).max(BigDecimal.ZERO)

    /** Income times the rate, in whole tenge. */
    val taxKzt: BigDecimal
        get() = incomeKzt.multiply(ratePercent).divide(HUNDRED, 0, RoundingMode.HALF_UP)

    /** Half of the tax, in whole tenge. */
    val ipnKzt: BigDecimal get() = taxKzt.divide(TWO, 0, RoundingMode.HALF_UP)

    /** The rest of the tax, before the social contributions are taken off it. */
    val socialTaxKzt: BigDecimal get() = taxKzt - ipnKzt

    val complete: Boolean get() = coveredFrom == period.first && coveredTo == period.last

    private fun List<TaxDraftDay>.sum(value: (TaxDraftDay) -> BigDecimal) = fold(BigDecimal.ZERO) { acc, d -> acc + value(d) }

    private companion object {
        val HUNDRED = BigDecimal(100)
        val TWO = BigDecimal(2)
    }
}

/**
 * The half-year draft of form 910.00 from the cashier's daily Z-reports: each day's book
 * ([CashierDay.book]) and figures ([CashierZReport.summary]) as the Z-report gives them, with the
 * day's mined refunds taken off. The cashier keeps orders for [CashierLedger.KEEP_SECONDS], so
 * only the days since then are counted; the draft says which.
 */
object CashierTaxDraft {
    /** 3 %: 1.5 % individual income tax and 1.5 % social tax. A default to check, not a rule. */
    val DEFAULT_RATE_PERCENT = BigDecimal("3")

    /** The draft of [period] from daily figures: days outside it and days with nothing left out, the rest oldest first. */
    fun draft(
        period: TaxHalfYear,
        days: List<TaxDraftDay>,
        coveredFrom: LocalDate?,
        coveredTo: LocalDate?,
        ratePercent: BigDecimal = DEFAULT_RATE_PERCENT,
    ): TaxDraft910 {
        val from = coveredFrom?.let { maxOf(it, period.first) }
        val to = coveredTo?.let { minOf(it, period.last) }
        val covered = from != null && to != null && !from.isAfter(to)
        return TaxDraft910(
            period = period,
            days = days.filter { it.date in period && !it.empty }.sortedBy { it.date },
            ratePercent = ratePercent,
            coveredFrom = from.takeIf { covered },
            coveredTo = to.takeIf { covered },
        )
    }

    /**
     * The draft of [period] from [ledger], [refunds] and [entries], as of [now]: one Z-report a day
     * from the oldest day the ledger keeps (or the half-year's first) to today (or its last).
     */
    fun build(
        ledger: CashierLedger,
        refunds: CashierRefundBook,
        entries: List<MemoJournalEntry>,
        period: TaxHalfYear,
        now: Long,
        zone: ZoneId,
        ratePercent: BigDecimal = DEFAULT_RATE_PERCENT,
    ): TaxDraft910 {
        val today = CashierDay.of(now, zone)
        val kept = CashierDay.of(now - CashierLedger.KEEP_SECONDS, zone).plusDays(1)
        val oldestOrder = ledger.orders.minOfOrNull { it.issuedAt }?.let { CashierDay.of(it, zone) }
        val from = maxOf(period.first, minOf(kept, oldestOrder ?: kept))
        val to = minOf(period.last, today)
        val mined = refunds.refunds.filter { it.stage == RefundStage.Confirmed && it.minedAt != null }
            .groupBy { CashierDay.of(it.minedAt!!, zone) }
        val days = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.map { date ->
            val end = CashierDay.end(date, zone)
            val book = CashierDay.book(ledger, entries, minOf(end - 1, now), zone)
            TaxDraftDay.of(date, book, mined[date].orEmpty())
        }.toList()
        return draft(period, days, from, to, ratePercent)
    }

    fun fileName(shop: String, period: TaxHalfYear) = "form-910-draft-$shop-$period.csv"

    /** The words of [summary]; every amount comes as text in tenge, the rate in percent. */
    fun interface Words {
        @Suppress("LongParameterList")
        fun line(
            period: String,
            income: String,
            sales: String,
            refunds: String,
            rate: String,
            tax: String,
            ipn: String,
            socialTax: String,
            from: String,
            to: String,
        ): String
    }

    /** The short text that goes with the CSV: the period, the income, the tax and its halves, the days counted. */
    fun summary(draft: TaxDraft910, words: Words): String = words.line(
        draft.period.toString(),
        CashierMonthCsv.number(draft.incomeKzt, 2),
        CashierMonthCsv.number(draft.salesKzt, 2),
        CashierMonthCsv.number(draft.refundsKzt, 2),
        CashierMonthCsv.number(draft.ratePercent),
        CashierMonthCsv.number(draft.taxKzt, 0),
        CashierMonthCsv.number(draft.ipnKzt, 0),
        CashierMonthCsv.number(draft.socialTaxKzt, 0),
        draft.coveredFrom?.format(DATE).orEmpty(),
        draft.coveredTo?.format(DATE).orEmpty(),
    )

    private val DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy")
}

/**
 * The draft as a CSV the way [CashierMonthCsv] writes one for 1C and Excel (BOM, `;`, CRLF, a decimal
 * comma): a title line that says it is a draft, a line a day, then the totals form 910.00 asks for.
 */
object CashierTaxDraftCsv {
    const val TITLE = "ЧЕРНОВИК для бухгалтера, не декларация: форма 910.00"

    val HEADER = listOf(
        "Дата", "Продажи ZEC", "Продажи ₸", "Курс ₸ за 1 ZEC", "Возвраты ZEC", "Возвраты ₸", "Доход ₸", "Без заказа ZEC (проверить)",
    )

    const val PERIOD = "Период"
    const val DAYS = "Дни в расчёте"
    const val INCOME = "Доход за полугодие ₸"
    const val RATE = "Ставка %"
    const val TAX = "Налог ₸"
    const val IPN = "ИПН ₸"
    const val SOCIAL = "Социальный налог ₸ (до вычета социальных отчислений)"
    const val INCOMPLETE = "Не все дни полугодия: остальные взять из сохранённых Z-отчётов"

    private val DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    fun build(draft: TaxDraft910): String = buildString {
        append(CashierMonthCsv.BOM)
        record(listOf(TITLE))
        record(listOf(PERIOD, draft.period.toString()))
        record(listOf(DAYS, draft.coveredFrom?.format(DATE).orEmpty(), draft.coveredTo?.format(DATE).orEmpty()))
        if (!draft.complete) record(listOf(INCOMPLETE))
        record(HEADER)
        draft.days.forEach { d ->
            record(
                listOf(
                    d.date.format(DATE),
                    CashierMonthCsv.number(d.salesZec),
                    CashierMonthCsv.number(d.salesKzt, 2),
                    d.rateKztPerZec?.let { CashierMonthCsv.number(it, 2) }.orEmpty(),
                    CashierMonthCsv.number(d.refundsZec.negate()),
                    CashierMonthCsv.number(d.refundsKzt.negate(), 2),
                    CashierMonthCsv.number(d.netKzt, 2),
                    CashierMonthCsv.number(d.unmatchedZec),
                ),
            )
        }
        record(
            listOf(
                CashierMonthCsv.TOTAL_NET,
                CashierMonthCsv.number(draft.salesZec),
                CashierMonthCsv.number(draft.salesKzt, 2),
                "",
                CashierMonthCsv.number(draft.refundsZec.negate()),
                CashierMonthCsv.number(draft.refundsKzt.negate(), 2),
                CashierMonthCsv.number(draft.salesKzt - draft.refundsKzt, 2),
                CashierMonthCsv.number(draft.unmatchedZec),
            ),
        )
        record(listOf(INCOME, CashierMonthCsv.number(draft.incomeKzt, 2)))
        record(listOf(RATE, CashierMonthCsv.number(draft.ratePercent)))
        record(listOf(TAX, CashierMonthCsv.number(draft.taxKzt, 0)))
        record(listOf(IPN, CashierMonthCsv.number(draft.ipnKzt, 0)))
        record(listOf(SOCIAL, CashierMonthCsv.number(draft.socialTaxKzt, 0)))
    }

    private fun StringBuilder.record(fields: List<String>) {
        fields.joinTo(this, separator = ";") { CashierMonthCsv.field(it) }
        append("\r\n")
    }
}
