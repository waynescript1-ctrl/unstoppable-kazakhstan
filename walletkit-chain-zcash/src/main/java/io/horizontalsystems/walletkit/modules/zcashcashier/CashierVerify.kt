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
        val status = status(order, payments.isEmpty(), paid)
        val problems = statusProblems(order, status, payments.isNotEmpty(), paid) +
            txidProblems(order, payments) +
            blockProblems(order, payments, tipHeight, minConfirmations) +
            own.map { it.third }.distinct().flatMap { memoProblems(order, it) }
        return OrderCheck(order, payments, paid, status, problems.distinct())
    }

    private fun status(order: JournalOrder, none: Boolean, paid: BigDecimal): ChainStatus {
        val rate = order.rateKztPerZec ?: order.amountKzt?.takeIf { order.expectedZec.signum() > 0 }
            ?.divide(order.expectedZec, MathContext.DECIMAL64)
        val tolerance = rate?.let { CashierAmount.tolerance(it) } ?: CashierAmount.ZATOSHI
        val difference = paid - order.expectedZec
        return when {
            none -> ChainStatus.Unpaid
            difference.abs() <= tolerance -> ChainStatus.Paid
            difference.signum() < 0 -> ChainStatus.Underpaid
            else -> ChainStatus.Overpaid
        }
    }

    // what the journal says of the order against what the chain shows
    private fun statusProblems(order: JournalOrder, status: ChainStatus, onChain: Boolean, paid: BigDecimal): List<String> {
        val claimed = order.status?.lowercase()
        val claimsPayment = claimed in paidWords || order.txids.isNotEmpty()
        val chainWord = status.name.lowercase()
        val amounts = "${plain(paid)} of ${plain(order.expectedZec)} ZEC"
        return listOfNotNull(
            when {
                claimsPayment && !onChain -> "no payment on chain"
                !claimsPayment && onChain -> "journal says ${claimed ?: "no payment"}, chain has ${plain(paid)} ZEC"
                claimed in paidWords && claimed != chainWord -> "journal says $claimed, chain $chainWord: $amounts"
                claimed == null && claimsPayment && status != ChainStatus.Paid -> "chain $chainWord: $amounts"
                else -> null
            }
        )
    }

    private fun txidProblems(order: JournalOrder, payments: List<ChainTx>): List<String> {
        val found = payments.map { it.txid }.toSet()
        val listed = order.txids.toSet()
        val missing = (listed - found).map { "txid ${short(it)} not seen paying this order" }
        val extra = if (listed.isEmpty()) emptyList() else (found - listed).map { "txid ${short(it)} pays it, not in journal" }
        return missing + extra
    }

    private fun blockProblems(order: JournalOrder, payments: List<ChainTx>, tipHeight: Long?, minConfirmations: Int): List<String> {
        val unmined = payments.filter { it.minedHeight == null }.map { "txid ${short(it.txid)} not mined" }
        val shallow = if (tipHeight == null) emptyList() else payments
            .mapNotNull { tx -> tx.minedHeight?.let { tx to tipHeight - it + 1 } }
            .filter { (_, confirmations) -> confirmations < minConfirmations }
            .map { (tx, c) -> "txid ${short(tx.txid)} has $c of $minConfirmations confirmations" }
        val heights = payments.mapNotNull { it.minedHeight }.toSet()
        val wrongBlock = order.heights.filter { it !in heights }.map { "no payment in block $it" }
        return unmined + shallow + wrongBlock
    }

    // the note is for people and never decides the match, but a note naming another order or
    // another sum is a record that does not agree with itself
    private fun memoProblems(order: JournalOrder, parts: OrderMemo.Parts): List<String> {
        val kzt = parts.amountKzt
        return listOfNotNull(
            parts.number?.takeIf { it != order.number }?.let { "memo names order #$it" },
            kzt?.takeIf { order.amountKzt != null && it.compareTo(order.amountKzt) != 0 }?.let { "memo names ${OrderMemo.plainKzt(it)} KZT" },
            if (parts.number == null) "memo note is not the cashier's" else null,
        )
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
