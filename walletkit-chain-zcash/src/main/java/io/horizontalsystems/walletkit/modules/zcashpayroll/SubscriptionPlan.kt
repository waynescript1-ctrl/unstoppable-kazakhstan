package io.horizontalsystems.walletkit.modules.zcashpayroll

import java.time.LocalDate
import java.time.YearMonth

/**
 * A recurring invoice in tenge: one invoice per period, each with its own memo
 * `SUB|<plan>|<period>` so a payment says which period it pays. Zcash has no pull payments: the
 * subscriber's wallet sends each invoice; the seller's viewing key sees which periods are paid.
 *
 * Monthly due days keep their anchor: a plan started on 31 January is due on 28 or 29 February
 * and again on 31 March, never drifting to the 28th.
 */
data class SubscriptionPlan(
    val planId: String,
    val start: LocalDate,
    val period: Period,
    /** Days after the due date before the plan counts as lapsed. */
    val graceDays: Int = 3,
) {
    enum class Period { Weekly, Monthly }

    init {
        require(planRegex.matches(planId)) { "plan id: 1 to 16 of a-z 0-9 -" }
        require(graceDays in 0..30)
    }

    /** The due date of occurrence [n] (0 = the first). */
    fun dueDate(n: Int): LocalDate = when (period) {
        Period.Weekly -> start.plusWeeks(n.toLong())
        Period.Monthly -> {
            val month = YearMonth.from(start).plusMonths(n.toLong())
            month.atDay(minOf(start.dayOfMonth, month.lengthOfMonth()))
        }
    }

    /** The label of occurrence [n] written in its memo: `2026-12` monthly, `2026-12-21` weekly. */
    fun label(n: Int): String = when (period) {
        Period.Weekly -> dueDate(n).toString()
        Period.Monthly -> YearMonth.from(dueDate(n)).toString()
    }

    fun memo(n: Int) = "SUB|$planId|${label(n)}"

    /** The occurrences due on or before [today]. */
    fun dueUpTo(today: LocalDate): List<Int> =
        if (today < start) emptyList() else generateSequence(0) { it + 1 }.takeWhile { dueDate(it) <= today }.toList()

    /**
     * The plan's state on [today], from the memos the seller's viewing key received. Memos of
     * another plan, or of a period that is not one of this plan's, are ignored.
     */
    fun status(today: LocalDate, paidMemos: Collection<String>): Status {
        val due = dueUpTo(today)
        val paid = paidMemos.toSet()
        val unpaid = due.filter { memo(it) !in paid }
        val oldest = unpaid.firstOrNull()
        return when {
            due.isEmpty() -> Status.NotStarted
            oldest == null -> Status.Active
            today > dueDate(oldest).plusDays(graceDays.toLong()) -> Status.Lapsed(unpaid.map { label(it) })
            else -> Status.Due(label(oldest))
        }
    }

    sealed class Status {
        object NotStarted : Status()
        object Active : Status()
        data class Due(val period: String) : Status()
        data class Lapsed(val unpaid: List<String>) : Status()
    }

    companion object {
        private val planRegex = Regex("^[a-z0-9-]{1,16}$")
    }
}
