package io.horizontalsystems.walletkit.modules.zcashcashier

import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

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

    /** True after [trySave] could not write the ledger, until a later save works. */
    @Volatile
    var saveFailed = false
        private set

    // false while an unreadable file could not be moved aside: saving would overwrite it
    @Volatile
    private var writable = true

    fun load(): CashierLedger {
        if (!file.exists()) return fromTemporary() ?: CashierLedger()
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

    /**
     * The ledger as saved, for a reader that is not the cashier screen (the memo journal's monthly
     * report): null when there is none, it cannot be read or its wallet was deleted. It changes no file and sets no flag.
     */
    fun peek(): CashierLedger? =
        try {
            if (file.isFile && !deleted()) CashierLedgerJson.decode(file.readText()) else null
        } catch (_: IOException) {
            null
        }

    /**
     * Writes [ledger] to a temporary file first, so a crash never leaves half a ledger. Refused
     * (IOException) while an unreadable ledger is in the way, and once the wallet was deleted.
     */
    fun save(ledger: CashierLedger) {
        refusal()?.let { throw IOException(it) }
        write(ledger)
        // a save that was already writing while the wallet was deleted is undone
        if (deleted()) {
            file.delete()
            throw IOException(DELETED)
        }
    }

    /**
     * The ledger a save left only in its temporary file ([write] stopped after removing the old
     * file), made the ledger file again; null when there is none or it is not a whole ledger.
     */
    private fun fromTemporary(): CashierLedger? {
        val tmp = File(file.parentFile, file.name + ".tmp")
        // a deleted wallet's ledger is never brought back
        if (deleted() || !tmp.exists()) return null
        val ledger = try {
            CashierLedgerJson.decode(tmp.readText())
        } catch (_: IOException) {
            null
        }
        // if the rename fails, the next save writes it anyway
        if (ledger != null) tmp.renameTo(file)
        return ledger
    }

    /** [save], telling instead of throwing: false (and [saveFailed]) when the ledger could not be written. */
    fun trySave(ledger: CashierLedger): Boolean {
        val ok = try {
            save(ledger)
            true
        } catch (_: IOException) {
            false
        }
        saveFailed = !ok
        return ok
    }

    private fun refusal(): String? = when {
        !writable -> "an unreadable ledger is in the way; not overwritten"
        // a cashier screen still open on a deleted wallet never writes its orders back
        deleted() -> DELETED
        else -> null
    }

    private fun deleted() = file.absolutePath in cleared

    private fun write(ledger: CashierLedger) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(CashierLedgerJson.encode(ledger))
        if (!tmp.renameTo(file)) {
            file.delete()
            if (!tmp.renameTo(file)) throw IOException("could not save ${file.name}")
        }
    }

    /**
     * Deletes every file of this ledger: the ledger, a temporary file left by a crash and every
     * `.damaged` copy. Returns the shop name the ledger carried, or null when none could be read.
     */
    fun deleteAll(): String? {
        val shop = if (file.exists()) {
            try {
                CashierLedgerJson.decode(file.readText())?.shop
            } catch (_: IOException) {
                null
            }
        } else {
            null
        }
        file.parentFile?.listFiles()
            ?.filter { it.name == file.name || it.name == file.name + ".tmp" || it.name.startsWith(file.name + ".damaged") }
            ?.forEach { it.delete() }
        return shop
    }

    // a rename never replaces an earlier damaged file: the first free name is taken
    private fun keepAside(): Boolean {
        val target = (1..MAX_DAMAGED).asSequence()
            .map { n -> File(file.parentFile, file.name + ".damaged" + if (n == 1) "" else "-$n") }
            .firstOrNull { !it.exists() }
            ?: return false
        return file.renameTo(target)
    }

    companion object {
        private const val DIR = "cashier"
        private const val MAX_DAMAGED = 100
        private const val DELETED = "the wallet of this ledger was deleted"

        // the ledgers of wallets deleted while the app runs: account ids are never reused
        private val cleared: MutableSet<String> = ConcurrentHashMap.newKeySet()

        /** The shop names of the ledgers left in [filesDir]. */
        fun shops(filesDir: File): Set<String> =
            File(filesDir, DIR).listFiles { f -> f.name.endsWith(".json") }.orEmpty()
                .mapNotNull { f ->
                    try {
                        CashierLedgerJson.decode(f.readText())?.shop
                    } catch (_: IOException) {
                        null
                    }
                }
                .toSet()

        /**
         * Removes what the cashier kept for a wallet that is being deleted: its ledger files, its refund book, and
         * the voice switch of its shop unless another wallet's ledger has the same shop.
         */
        fun clearAccount(filesDir: File, accountId: String, voice: CashierVoiceSettings) {
            val store = CashierLedgerStore(filesDir, accountId)
            cleared += store.file.absolutePath
            val shop = store.deleteAll()
            CashierRefundBookStore(filesDir, accountId).deleteAll()
            if (!shop.isNullOrEmpty() && shop !in shops(filesDir)) voice.forget(shop)
        }

        internal fun safeName(id: String) = id.map { if (it.isLetterOrDigit() || it == '-') it else '_' }.joinToString("")
    }
}
