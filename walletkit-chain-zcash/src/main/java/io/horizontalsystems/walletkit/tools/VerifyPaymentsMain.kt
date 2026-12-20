package io.horizontalsystems.walletkit.tools

import io.horizontalsystems.walletkit.modules.zcashcashier.VerifyPayments
import kotlin.system.exitProcess

/**
 * The command line of `./gradlew :walletkit-chain-zcash:verifyPayments` (docs/VERIFY_PAYMENTS.md).
 * Kept out of the cashier's package, whose code never prints: this prints only the report, which
 * holds txids, amounts and memo codes the shop already has, never a key.
 */
fun main(args: Array<String>) {
    val result = VerifyPayments.run(args.toList())
    println(result.output)
    exitProcess(result.code)
}
