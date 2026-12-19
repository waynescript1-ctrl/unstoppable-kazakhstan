package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.entities.AccountType

/**
 * Which wallets offer the cashier: only one made from a Zcash viewing key (UFVK). Such an account
 * holds the key and its birthday and nothing that can sign, so the cashier's phone cannot spend.
 * A wallet with a recovery phrase never gets the cashier, so it is never handed to a cashier.
 */
object CashierGate {
    fun isAvailable(accountType: AccountType): Boolean = accountType is AccountType.ZcashViewingKey
}
