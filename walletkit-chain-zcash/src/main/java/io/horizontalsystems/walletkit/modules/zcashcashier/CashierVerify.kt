package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal
import java.math.MathContext

/** What the chain shows for one order of the journal. */
enum class ChainStatus { Paid, Underpaid, Overpaid, Unpaid }

/**
 * One order of the journal held against the chain. [payments] are the transactions whose
 * received outputs carry the order's memo (shop and code), [paid] what those outputs brought.
 * [problems] is empty when the order passes.
 */
data class OrderCheck(
    val order: JournalOrder,
    val payments: List<ChainTx>,
    val paid: BigDecimal,
    val status: ChainStatus,
    val problems: List<String>,
) {
    val pass: Boolean get() = problems.isEmpty()
}

/**
 * [orders] checked, and [strangers]: payments to the journal's shops whose code no order has.
 * A stranger is listed, not failed: a payment the cashier never issued an invoice for is the
 * shop's to look at, not a wrong record of the journal.
 */
data class VerifyReport(val orders: List<OrderCheck>, val strangers: List<Pair<ChainTx, OrderMemo.Parts>>) {
    val passed: Int get() = orders.count { it.pass }
    val pass: Boolean get() = orders.isNotEmpty() && passed == orders.size
    val summary: String get() = "${if (pass) "PASS" else "FAIL"} $passed/${orders.size}"
}

/**
 * Checks every order of a shop's journal against what a viewing key sees on chain: for each order
 * the transactions whose memo names it (shop and code, as the cashier matches them), their sum
 * against the invoice within the tolerance of its rate ([CashierAmount.tolerance]), the memo's
 * note (order number and tenge amount), the txids and the blocks the journal recorded, and the
 * status it claimed. Nothing is trusted from the journal that the chain can answer.
 */
object CashierVerify {
    private val paidWords = setOf("paid", "underpaid", "overpaid")

    fun check(orders: List<JournalOrder>, chain: List<ChainTx>, tipHeight: Long? = null, minConfirmations: Int = 1): VerifyReport {
        val named = chain.flatMap { tx ->
            tx.received.mapNotNull { out -> out.memo?.let(OrderMemo::parse)?.let { Triple(tx, out, it) } }
        }
        val checks = orders.sortedBy { it.number }.map { order ->
            val own = named.filter { (_, _, parts) -> parts.shop == order.shop && parts.code == order.code }
            check(order, own, tipHeight, minConfirmations)
        }
        val shops = orders.map { it.shop }.toSet()
        val codes = orders.map { it.shop to it.code }.toSet()
        val strangers = named.filter { (_, _, p) -> p.shop in shops && (p.shop to p.code) !in codes }
            .map { (tx, _, p) -> tx to p }
            .distinctBy { it.first.txid to it.second.code }
        return VerifyReport(checks, strangers)
    }

    private fun check(
        order: JournalOrder,
        own: List<Triple<ChainTx, ChainOutput, OrderMemo.Parts>>,
        tipHeight: Long?,
        minConfirmations: Int,
    ): OrderCheck {
        val payments = own.map { it.first }.distinctBy { it.txid }.sortedWith(compareBy({ it.minedHeight ?: Long.MAX_VALUE }, { it.txid }))
        val paid = own.fold(BigDecimal.ZERO) { acc, (_, out, _) -> acc + out.value }
        val rate = order.rateKztPerZec ?: order.amountKzt?.takeIf { order.expectedZec.signum() > 0 }
            ?.divide(order.expectedZec, MathContext.DECIMAL64)
        val tolerance = rate?.let { CashierAmount.tolerance(it) } ?: CashierAmount.ZATOSHI
        val difference = paid - order.expectedZec
        val status = when {
            payments.isEmpty() -> ChainStatus.Unpaid
            difference.abs() <= tolerance -> ChainStatus.Paid
            difference.signum() < 0 -> ChainStatus.Underpaid
            else -> ChainStatus.Overpaid
        }
        val problems = mutableListOf<String>()
        val claimed = order.status?.lowercase()
        val claimsPayment = claimed in paidWords || order.txids.isNotEmpty()

        val chainWord = status.name.lowercase()
        when {
            claimsPayment && payments.isEmpty() -> problems += "no payment on chain"
            !claimsPayment && payments.isNotEmpty() -> problems += "journal says ${claimed ?: "no payment"}, chain has ${plain(paid)} ZEC"
            claimed in paidWords && claimed != chainWord ->
                problems += "journal says $claimed, chain $chainWord: ${plain(paid)} of ${plain(order.expectedZec)} ZEC"
            claimed == null && claimsPayment && status != ChainStatus.Paid ->
                problems += "chain $chainWord: ${plain(paid)} of ${plain(order.expectedZec)} ZEC"
        }

        val found = payments.map { it.txid }.toSet()
        val listed = order.txids.toSet()
        (listed - found).forEach { problems += "txid ${short(it)} not seen paying this order" }
        if (listed.isNotEmpty()) (found - listed).forEach { problems += "txid ${short(it)} pays it, not in journal" }

        payments.filter { it.minedHeight == null }.forEach { problems += "txid ${short(it.txid)} not mined" }
        if (tipHeight != null) {
            payments.mapNotNull { tx -> tx.minedHeight?.let { tx to tipHeight - it + 1 } }
                .filter { (_, confirmations) -> confirmations < minConfirmations }
                .forEach { (tx, c) -> problems += "txid ${short(tx.txid)} has $c of $minConfirmations confirmations" }
        }
        val heights = payments.mapNotNull { it.minedHeight }.toSet()
        order.heights.filter { it !in heights }.forEach { problems += "no payment in block $it" }

        own.map { it.third }.distinct().forEach { parts ->
            if (parts.number != null && parts.number != order.number) problems += "memo names order #${parts.number}"
            val kzt = parts.amountKzt
            if (kzt != null && order.amountKzt != null && kzt.compareTo(order.amountKzt) != 0) {
                problems += "memo names ${OrderMemo.plainKzt(kzt)} KZT"
            }
            if (parts.number == null) problems += "memo note is not the cashier's"
        }
        return OrderCheck(order, payments, paid, status, problems.distinct())
    }

    /** The report as a fixed-width table, one line per order, then strangers and the summary. */
    fun table(report: VerifyReport): String = buildString {
        val header = listOf("order", "shop", "code", "expected_zec", "paid_zec", "chain", "txids", "blocks", "result")
        val rows = report.orders.map { c ->
            listOf(
                "#${c.order.number}",
                c.order.shop,
                c.order.code,
                plain(c.order.expectedZec),
                plain(c.paid),
                c.status.name.lowercase(),
                c.payments.joinToString(";") { short(it.txid) }.ifEmpty { "-" },
                c.payments.joinToString(";") { it.minedHeight?.toString() ?: "unmined" }.ifEmpty { "-" },
                if (c.pass) "PASS" else "FAIL",
            )
        }
        val widths = header.indices.map { i -> (rows.map { it[i] } + header[i]).maxOf { it.length } }
        fun line(fields: List<String>) = fields.mapIndexed { i, f -> f.padEnd(widths[i]) }.joinToString("  ").trimEnd()
        appendLine(line(header))
        rows.forEach { appendLine(line(it)) }
        report.orders.filterNot { it.pass }.forEach { c ->
            c.problems.forEach { appendLine("  #${c.order.number}: $it") }
        }
        report.strangers.forEach { (tx, p) ->
            appendLine("  not in journal: ${short(tx.txid)} block ${tx.minedHeight ?: "unmined"} names ${p.shop}|${p.code}")
        }
        append(report.summary)
    }

    private fun plain(value: BigDecimal) = if (value.signum() == 0) "0" else value.stripTrailingZeros().toPlainString()

    private fun short(txid: String) = if (txid.length > 16) txid.take(8) + ".." + txid.takeLast(8) else txid
}
