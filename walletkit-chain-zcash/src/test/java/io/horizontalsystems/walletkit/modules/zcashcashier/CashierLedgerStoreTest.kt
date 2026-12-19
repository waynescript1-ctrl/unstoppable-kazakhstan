package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.math.BigDecimal

/**
 * docs/THREAT_MODEL.md and docs/CASHIER.md#storage: the cashier's orders stay in one file of the
 * app's private files, `cashier/<account>.json`; nothing else is written.
 */
class CashierLedgerStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val ledger = CashierLedger().withShop("dukeni-almaty")
        .issue(BigDecimal("5000"), BigDecimal("250000"), "7KQ2M9XD", 1_766_000_000L)!!.first

    private fun filesUnder(dir: File) = dir.walkTopDown().filter { it.isFile }.map { it.relativeTo(dir).path }.toList()

    @Test
    fun theLedgerIsOneFileInTheCashierFolder() {
        val filesDir = tmp.newFolder("files")
        val store = CashierLedgerStore(filesDir, "account-1")
        store.save(ledger)
        store.save(ledger)
        assertEquals(listOf("cashier${File.separator}account-1.json"), filesUnder(filesDir))
        assertEquals(ledger, store.load())
    }

    @Test
    fun anAccountIdCannotLeadOutOfTheCashierFolder() {
        val filesDir = tmp.newFolder("files")
        CashierLedgerStore(filesDir, "../../outside").save(ledger)
        val written = filesUnder(tmp.root)
        assertEquals(1, written.size)
        assertTrue(written.single(), written.single().startsWith("files${File.separator}cashier${File.separator}"))
    }

    @Test
    fun aDamagedFileIsKeptAsideAndANewLedgerStarts() {
        val filesDir = tmp.newFolder("files")
        File(filesDir, "cashier").mkdirs()
        File(filesDir, "cashier/account-1.json").writeText("{")
        assertEquals(CashierLedger(), CashierLedgerStore(filesDir, "account-1").load())
        assertEquals(listOf("cashier${File.separator}account-1.json.damaged"), filesUnder(filesDir))
    }
}
