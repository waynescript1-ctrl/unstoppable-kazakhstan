package io.horizontalsystems.walletkit.modules.zcashcashier

import java.io.File
import java.io.IOException

/**
 * The refund book of one wallet in the app's private files, `cashier-refunds/<account>.json`,
 * apart from the ledgers. A file that cannot be read makes [damaged] true and is never saved over:
 * the screen then records no new refund rather than forget the ones in it.
 */
class CashierRefundBookStore(filesDir: File, accountId: String) {
    private val file = File(File(filesDir, DIR), CashierLedgerStore.safeName(accountId) + ".json")

    /** True after [load] found a book file it could not read. */
    @Volatile
    var damaged = false
        private set

    fun load(): CashierRefundBook {
        val book = try {
            if (file.exists()) CashierRefundBookJson.decode(file.readText()) else fromTemporary() ?: CashierRefundBook()
        } catch (_: IOException) {
            null
        }
        damaged = book == null
        return book ?: CashierRefundBook()
    }

    // a save stopped between removing the old book and renaming the new one left it only in the
    // temporary file: it is the book, or the refunds in it would be offered again
    private fun fromTemporary(): CashierRefundBook? {
        val tmp = File(file.parentFile, file.name + ".tmp")
        if (!tmp.exists()) return null
        val book = CashierRefundBookJson.decode(tmp.readText()) ?: return null
        tmp.renameTo(file)
        return book
    }

    /** Writes [book] through a temporary file; false when it was not written (or the file in the way is unreadable). */
    fun save(book: CashierRefundBook): Boolean = !damaged && try {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(CashierRefundBookJson.encode(book))
        tmp.renameTo(file) || (file.delete() && tmp.renameTo(file))
    } catch (_: IOException) {
        false
    }

    /** Deletes the book and a temporary file left by a crash, for a wallet that is being deleted. */
    fun deleteAll() {
        file.delete()
        File(file.parentFile, file.name + ".tmp").delete()
    }

    private companion object {
        const val DIR = "cashier-refunds"
    }
}
