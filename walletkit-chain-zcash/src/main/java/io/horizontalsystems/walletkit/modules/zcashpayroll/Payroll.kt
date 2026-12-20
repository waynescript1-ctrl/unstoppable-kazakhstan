package io.horizontalsystems.walletkit.modules.zcashpayroll

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import io.horizontalsystems.walletkit.modules.zcashcashier.CashierAmount
import java.math.BigDecimal
import java.util.Base64

/**
 * Payroll in tenge, paid in ZEC: each line's tenge amount at one rate, rounded up to the zatoshi
 * (nobody is paid less than their salary because of rounding), one memo per line.
 *
 * Two forms of the same run:
 * - [multiPaymentUri]: one ZIP 321 request of several payments (`address.1`, `amount.1`, …);
 * - [singleUris]: one plain request per person.
 * Some wallets mishandle multi-payment requests (appliedzcash.com found wallets that read only the
 * first payment, or refuse the link); this fork's own Send screen refuses them on purpose. So the
 * single links are always given too, and the multi-payment one is offered only to a wallet known to
 * read it.
 */
data class PayrollLine(val name: String, val address: String, val kzt: BigDecimal)

data class PayrollPayment(val line: PayrollLine, val zec: BigDecimal, val memo: String)

sealed class PayrollResult {
    data class Ready(val payments: List<PayrollPayment>, val totalZec: BigDecimal, val totalKzt: BigDecimal) : PayrollResult() {
        /** ZIP 321: the first payment has no index, the next ones `.1`, `.2`, … */
        fun multiPaymentUri(): String = "zcash:?" + payments.mapIndexed { i, p ->
            val suffix = if (i == 0) "" else ".$i"
            listOf(
                "address$suffix=${p.line.address}",
                "amount$suffix=${p.zec.stripTrailingZeros().toPlainString()}",
                "memo$suffix=" + Base64.getUrlEncoder().withoutPadding().encodeToString(p.memo.toByteArray(Charsets.UTF_8)),
            ).joinToString("&")
        }.joinToString("&")

        /** One single-payment link per person, the form every wallet reads. */
        fun singleUris(): List<String> = payments.map { p ->
            (ZcashRequestUri.build(p.line.address, p.zec, p.memo, null) as ZcashRequestUri.Result.Success).uri
        }
    }

    data class Refused(val lineIndex: Int, val reason: Reason) : PayrollResult()

    enum class Reason { Empty, TooManyLines, NoRate, BadAmount, TransparentAddress, DuplicateAddress, MemoTooLong }
}

object Payroll {
    /** ZIP 321 allows indexes up to 9999; a QR stops being scannable long before, so we stop at 50. */
    const val MAX_LINES = 50
    private const val MEMO_MAX_BYTES = 512

    /** `PAY|<period>|<name>`: the period is the month paid, e.g. 2026-12. */
    fun memo(period: String, name: String) = "PAY|$period|$name"

    fun build(period: String, lines: List<PayrollLine>, rateKztPerZec: BigDecimal?): PayrollResult {
        val runError = when {
            lines.isEmpty() -> PayrollResult.Refused(-1, PayrollResult.Reason.Empty)
            lines.size > MAX_LINES -> PayrollResult.Refused(MAX_LINES, PayrollResult.Reason.TooManyLines)
            rateKztPerZec == null || rateKztPerZec.signum() <= 0 -> PayrollResult.Refused(-1, PayrollResult.Reason.NoRate)
            else -> null
        }
        if (runError != null || rateKztPerZec == null) return runError ?: PayrollResult.Refused(-1, PayrollResult.Reason.NoRate)
        val seen = mutableSetOf<String>()
        val payments = lines.map { line ->
            val memo = memo(period, line.name)
            val zec = CashierAmount.zecFor(line.kzt, rateKztPerZec)
            val reason = lineError(line, zec, memo, seen)
            reason to PayrollPayment(line, zec ?: BigDecimal.ZERO, memo)
        }
        val firstBad = payments.indexOfFirst { it.first != null }
        return if (firstBad >= 0) {
            PayrollResult.Refused(firstBad, payments[firstBad].first!!)
        } else {
            val ready = payments.map { it.second }
            PayrollResult.Ready(ready, ready.fold(BigDecimal.ZERO) { a, p -> a + p.zec }, lines.fold(BigDecimal.ZERO) { a, l -> a + l.kzt })
        }
    }

    private fun lineError(line: PayrollLine, zec: BigDecimal?, memo: String, seen: MutableSet<String>) = when {
        // a memo needs a shielded address; payroll is private by default
        ZcashRequestUri.isTransparent(line.address) -> PayrollResult.Reason.TransparentAddress
        !seen.add(line.address) -> PayrollResult.Reason.DuplicateAddress
        zec == null -> PayrollResult.Reason.BadAmount
        memo.toByteArray(Charsets.UTF_8).size > MEMO_MAX_BYTES -> PayrollResult.Reason.MemoTooLong
        else -> null
    }
}
