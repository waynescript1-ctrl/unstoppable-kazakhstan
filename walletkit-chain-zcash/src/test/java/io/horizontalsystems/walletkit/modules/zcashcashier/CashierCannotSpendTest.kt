package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.entities.AccountType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier

/**
 * docs/THREAT_MODEL.md and docs/CASHIER.md#security: the cashier's phone cannot move the shop's
 * money. The cashier is offered only on a wallet made from a viewing key, and that account type
 * holds the key and its birthday, nothing that can sign.
 */
class CashierCannotSpendTest {
    private val viewingKey = AccountType.ZcashViewingKey("uview1shopkey", 3_100_000)

    @Test
    fun onlyAViewingKeyWalletHasTheCashier() {
        assertTrue(CashierGate.isAvailable(viewingKey))
        assertFalse(CashierGate.isAvailable(AccountType.Mnemonic(List(12) { "abandon" }, "")))
        assertFalse(CashierGate.isAvailable(AccountType.EvmAddress("0x0000000000000000000000000000000000000001")))
        assertFalse(CashierGate.isAvailable(AccountType.TonAddress("UQ0000")))
    }

    @Test
    fun aViewingKeyAccountHoldsTheKeyAndItsBirthdayOnly() {
        val fields = AccountType.ZcashViewingKey::class.java.declaredFields
            .filterNot { Modifier.isStatic(it.modifiers) || it.isSynthetic }
            .map { it.name }
            .toSet()
        assertEquals(setOf("ufvk", "birthdayHeight"), fields)
        assertEquals("uview1shopkey|3100000", viewingKey.serialized)
    }

    @Test
    fun aViewingKeyAccountIsAWatchAccount() {
        // the wallet's send and swap actions are not offered to watch accounts
        assertTrue(viewingKey.isWatchAccountType)
    }

    @Test
    fun theViewingKeyIsNotPrintedWhenTheAccountIs() {
        assertFalse(viewingKey.toString().contains("uview1shopkey"))
    }
}
