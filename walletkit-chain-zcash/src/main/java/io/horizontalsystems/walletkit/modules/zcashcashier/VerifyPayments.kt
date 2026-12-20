package io.horizontalsystems.walletkit.modules.zcashcashier

import java.io.File

/**
 * `verifyPayments`: every order of a shop's journal against the chain, in one command.
 *
 *     ./gradlew :walletkit-chain-zcash:verifyPayments \
 *         -Pjournal=docs/runs/verify/journal.csv -Pchain=docs/runs/verify/list-tx.txt [-Ptip=4765000] [-PminConf=1]
 *
 * `journal`: a Z-report CSV the cashier exported (its order rows). `chain`: the transcript of
 * `zcash-devtool wallet list-tx` for a view-only wallet made from the shop's viewing key
 * (scripts/verify-payments.sh makes it). Prints one line per order and `PASS n/n` or `FAIL k/n`.
 * Exit code 0 when every order passes, 1 when one fails, 2 when an input cannot be read.
 */
object VerifyPayments {
    const val EXIT_PASS = 0
    const val EXIT_FAIL = 1
    const val EXIT_INPUT = 2

    data class Result(val code: Int, val output: String)

    fun run(args: List<String>): Result {
        val options = args.chunked(2).associate { it[0].removePrefix("--") to it.getOrElse(1) { "" } }
        val journal = options["journal"]?.let(::File)
        val chain = options["chain"]?.let(::File)
        if (journal == null || chain == null) return Result(EXIT_INPUT, USAGE)
        return try {
            val orders = JournalCsv.parse(journal.readText(Charsets.UTF_8))
            val txs = DevtoolListTx.parse(chain.readText(Charsets.UTF_8))
            if (orders.isEmpty()) return Result(EXIT_INPUT, "no order rows in ${journal.name}")
            val tip = options["tip"]?.takeIf { it.isNotEmpty() }?.toLong() ?: txs.mapNotNull { it.minedHeight }.maxOrNull()
            val minConf = options["minConf"]?.takeIf { it.isNotEmpty() }?.toInt() ?: 1
            val report = CashierVerify.check(orders, txs, tip, minConf)
            val head = "journal: ${journal.name} (${orders.size} orders), chain: ${chain.name} (${txs.size} transactions), " +
                "tip: ${tip ?: "unknown"}, min confirmations: $minConf"
            Result(if (report.pass) EXIT_PASS else EXIT_FAIL, head + "\n" + CashierVerify.table(report))
        } catch (e: java.io.IOException) {
            Result(EXIT_INPUT, "cannot read: ${e.message}")
        } catch (e: IllegalArgumentException) {
            Result(EXIT_INPUT, "bad input: ${e.message}")
        }
    }

    private const val USAGE = "usage: verifyPayments --journal <z-report.csv> --chain <list-tx.txt> [--tip <height>] [--minConf <n>]"
}

fun main(args: Array<String>) {
    val result = VerifyPayments.run(args.toList())
    println(result.output)
    kotlin.system.exitProcess(result.code)
}
