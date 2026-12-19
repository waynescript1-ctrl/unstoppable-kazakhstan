package io.horizontalsystems.walletkit.modules.zcashcashier

import java.io.File
import java.io.IOException

/**
 * The ledger of one wallet in the app's private files, `cashier/<account>.json`. Nothing of it
 * leaves the phone; the Z-report is the only export. A file that cannot be read is kept aside as
 * `.damaged` (`.damaged-2`, `-3`… when one is already there) instead of being overwritten, and
 * [damaged] tells the screen so the cashier is told; if it cannot even be moved aside, it stays
 * where it is and nothing is saved over it.
 */
class CashierLedgerStore(filesDir: File, accountId: String) {
    private val file = File(File(filesDir, DIR), safeName(accountId) + ".json")

    /** True after [load] found a ledger file it could not read. */
    @Volatile
    var damaged = false
        private set

    // false while an unreadable file could not be moved aside: saving would overwrite it
    @Volatile
    private var writable = true

    fun load(): CashierLedger {
        if (!file.exists()) return CashierLedger()
        val ledger = try {
            CashierLedgerJson.decode(file.readText())
        } catch (_: IOException) {
            null
        }
        if (ledger == null) {
            damaged = true
            writable = keepAside()
        }
        return ledger ?: CashierLedger()
    }

    /** Writes [ledger] to a temporary file first, so a crash never leaves half a ledger. */
    fun save(ledger: CashierLedger) {
        if (!writable) throw IOException("an unreadable ledger is in the way; not overwritten")
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(CashierLedgerJson.encode(ledger))
        if (!tmp.renameTo(file)) {
            file.delete()
            if (!tmp.renameTo(file)) throw IOException("could not save ${file.name}")
        }
    }

    // a rename never replaces an earlier damaged file: the first free name is taken
    private fun keepAside(): Boolean {
        val target = (1..MAX_DAMAGED).asSequence()
            .map { n -> File(file.parentFile, file.name + ".damaged" + if (n == 1) "" else "-$n") }
            .firstOrNull { !it.exists() }
            ?: return false
        return file.renameTo(target)
    }

    private companion object {
        const val DIR = "cashier"
        const val MAX_DAMAGED = 100

        fun safeName(id: String) = id.map { if (it.isLetterOrDigit() || it == '-') it else '_' }.joinToString("")
    }
}
