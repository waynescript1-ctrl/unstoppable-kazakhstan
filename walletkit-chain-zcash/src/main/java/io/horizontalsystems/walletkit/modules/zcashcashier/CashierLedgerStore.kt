package io.horizontalsystems.walletkit.modules.zcashcashier

import java.io.File
import java.io.IOException

/**
 * The ledger of one wallet in the app's private files, `cashier/<account>.json`. Nothing of it
 * leaves the phone; the Z-report is the only export. A file that cannot be read is kept aside as
 * `.damaged` instead of being overwritten.
 */
class CashierLedgerStore(filesDir: File, accountId: String) {
    private val file = File(File(filesDir, DIR), safeName(accountId) + ".json")

    fun load(): CashierLedger {
        val text = try {
            if (file.exists()) file.readText() else null
        } catch (_: IOException) {
            null
        }
        val ledger = text?.let(CashierLedgerJson::decode)
        if (text != null && ledger == null) {
            file.renameTo(File(file.parentFile, file.name + ".damaged"))
        }
        return ledger ?: CashierLedger()
    }

    /** Writes [ledger] to a temporary file first, so a crash never leaves half a ledger. */
    fun save(ledger: CashierLedger) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(CashierLedgerJson.encode(ledger))
        if (!tmp.renameTo(file)) {
            file.delete()
            if (!tmp.renameTo(file)) throw IOException("could not save ${file.name}")
        }
    }

    private companion object {
        const val DIR = "cashier"

        fun safeName(id: String) = id.map { if (it.isLetterOrDigit() || it == '-') it else '_' }.joinToString("")
    }
}
