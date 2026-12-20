package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.math.BigDecimal

/**
 * docs/THREAT_MODEL.md and docs/CASHIER.md#storage: the cashier's orders stay in one file of the
 * app's private files, `cashier/<account>.json`; nothing else is written.
 */
class CashierLedgerStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val ledger = CashierLedger().withShop("dukeni-almaty")
        .issue(BigDecimal("5000"), BigDecimal("250000"), "7KQ2M9XD", 1_766_000_000L, 3_000_000L)!!.first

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
        val store = CashierLedgerStore(filesDir, "account-1")
        assertEquals(CashierLedger(), store.load())
        // the screen tells the cashier instead of starting again at order 1 in silence
        assertTrue(store.damaged)
        assertEquals(listOf("cashier${File.separator}account-1.json.damaged"), filesUnder(filesDir))
    }

    @Test
    fun aGoodOrMissingLedgerIsNotDamaged() {
        val filesDir = tmp.newFolder("files")
        val store = CashierLedgerStore(filesDir, "account-1")
        assertEquals(CashierLedger(), store.load())
        assertFalse(store.damaged)
        store.save(ledger)
        val again = CashierLedgerStore(filesDir, "account-1")
        assertEquals(ledger, again.load())
        assertFalse(again.damaged)
    }

    @Test
    fun aDamagedFileNeverReplacesAnEarlierOne() {
        val filesDir = tmp.newFolder("files")
        val dir = File(filesDir, "cashier").apply { mkdirs() }
        File(dir, "account-1.json.damaged").writeText("first")
        File(dir, "account-1.json").writeText("second")
        val store = CashierLedgerStore(filesDir, "account-1")
        assertEquals(CashierLedger(), store.load())
        assertTrue(store.damaged)
        assertEquals("first", File(dir, "account-1.json.damaged").readText())
        assertEquals("second", File(dir, "account-1.json.damaged-2").readText())
        // the new ledger is saved under the usual name; both damaged files stay
        store.save(ledger)
        assertEquals(
            listOf("account-1.json", "account-1.json.damaged", "account-1.json.damaged-2"),
            dir.list()!!.sorted(),
        )
    }

    @Test
    fun aDamagedFileThatCannotBeMovedAsideIsNeverOverwritten() {
        val filesDir = tmp.newFolder("files")
        val dir = File(filesDir, "cashier").apply { mkdirs() }
        // every name for a damaged file is taken
        File(dir, "account-1.json.damaged").writeText("x")
        (2..100).forEach { File(dir, "account-1.json.damaged-$it").writeText("x") }
        File(dir, "account-1.json").writeText("{")
        val store = CashierLedgerStore(filesDir, "account-1")
        assertEquals(CashierLedger(), store.load())
        assertTrue(store.damaged)
        assertThrows(IOException::class.java) { store.save(ledger) }
        assertEquals("{", File(dir, "account-1.json").readText())
    }

    private class FakeVoice : CashierVoiceSettings {
        val forgotten = mutableListOf<String>()
        override fun isOn(shop: String) = true
        override fun set(shop: String, on: Boolean) = Unit
        override fun forget(shop: String) {
            forgotten += shop
        }
    }

    @Test
    fun deletingAWalletRemovesItsLedgerItsLeftoversAndItsVoiceSwitch() {
        val filesDir = tmp.newFolder("files")
        CashierLedgerStore(filesDir, "account-1").save(ledger)
        File(filesDir, "cashier/account-1.json.tmp").writeText("half")
        File(filesDir, "cashier/account-1.json.damaged").writeText("bad")
        File(filesDir, "cashier/account-1.json.damaged-2").writeText("bad")
        CashierLedgerStore(filesDir, "account-2").save(CashierLedger().withShop("other-shop"))
        val voice = FakeVoice()

        CashierLedgerStore.clearAccount(filesDir, "account-1", voice)

        assertEquals(listOf("cashier/account-2.json"), filesUnder(filesDir).map { it.replace(File.separatorChar, '/') })
        assertEquals(listOf("dukeni-almaty"), voice.forgotten)
    }

    @Test
    fun theVoiceSwitchOfAShopAnotherWalletStillUsesIsKept() {
        val filesDir = tmp.newFolder("files")
        CashierLedgerStore(filesDir, "account-1").save(ledger)
        CashierLedgerStore(filesDir, "account-2").save(CashierLedger().withShop("dukeni-almaty"))
        val voice = FakeVoice()

        CashierLedgerStore.clearAccount(filesDir, "account-1", voice)

        assertEquals(listOf("cashier/account-2.json"), filesUnder(filesDir).map { it.replace(File.separatorChar, '/') })
        assertEquals(emptyList<String>(), voice.forgotten)
        // a wallet that never opened the cashier: nothing to do
        CashierLedgerStore.clearAccount(filesDir, "account-3", voice)
        assertEquals(emptyList<String>(), voice.forgotten)
    }

    @Test
    fun aLedgerThatCouldNotBeSavedIsReportedUntilASaveWorks() {
        val filesDir = tmp.newFolder("files")
        val store = CashierLedgerStore(filesDir, "account-1")
        assertFalse(store.saveFailed)
        // a file where the cashier folder should be: nothing can be written under it
        val blocker = File(filesDir, "cashier").apply { writeText("") }
        assertFalse(store.trySave(ledger))
        assertTrue(store.saveFailed)
        blocker.delete()
        assertTrue(store.trySave(ledger))
        assertFalse(store.saveFailed)
        assertEquals(ledger, store.load())
    }

    @Test
    fun aLedgerLeftOnlyInTheTemporaryFileIsReadBack() {
        // a save that stopped after the old file was removed and before the new one was renamed
        val filesDir = tmp.newFolder("files")
        CashierLedgerStore(filesDir, "account-1").save(ledger)
        val saved = File(filesDir, "cashier/account-1.json")
        assertTrue(saved.renameTo(File(filesDir, "cashier/account-1.json.tmp")))
        val store = CashierLedgerStore(filesDir, "account-1")
        assertEquals(ledger, store.load())
        assertFalse(store.damaged)
        // and it is the ledger file again
        assertEquals(listOf("cashier${File.separator}account-1.json"), filesUnder(filesDir))
    }

    @Test
    fun aHalfWrittenTemporaryFileIsNotALedger() {
        val filesDir = tmp.newFolder("files")
        File(filesDir, "cashier").mkdirs()
        File(filesDir, "cashier/account-1.json.tmp").writeText("{\"version\":")
        val store = CashierLedgerStore(filesDir, "account-1")
        assertEquals(CashierLedger(), store.load())
        assertFalse(store.damaged)
    }

    @Test
    fun aSaveThatWorksNeverReportsAFailure() {
        val store = CashierLedgerStore(tmp.newFolder("files"), "account-1")
        assertTrue(store.trySave(ledger))
        assertTrue(store.trySave(ledger))
        assertFalse(store.saveFailed)
    }

    @Test
    fun theMonthReportSeesTheSavedBook() {
        val filesDir = tmp.newFolder("files")
        CashierLedgerStore(filesDir, "account-1").save(ledger)
        assertEquals(ledger, CashierLedgerStore(filesDir, "account-1").peek())
    }

    @Test
    fun theMonthReportReadingAMissingOrDamagedBookChangesNoFile() {
        val filesDir = tmp.newFolder("files")
        assertEquals(null, CashierLedgerStore(filesDir, "account-1").peek())
        assertEquals(emptyList<String>(), filesUnder(filesDir))
        val file = File(File(filesDir, "cashier").apply { mkdirs() }, "account-1.json")
        file.writeText("{not a ledger")
        val store = CashierLedgerStore(filesDir, "account-1")
        assertEquals(null, store.peek())
        // unlike load, nothing is moved aside and the cashier screen is not told of damage
        assertEquals(listOf("cashier${File.separator}account-1.json"), filesUnder(filesDir))
        assertEquals("{not a ledger", file.readText())
        assertFalse(store.damaged)
    }
}
