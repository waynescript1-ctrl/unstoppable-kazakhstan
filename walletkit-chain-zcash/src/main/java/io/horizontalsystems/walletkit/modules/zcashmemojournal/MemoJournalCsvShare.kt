package io.horizontalsystems.walletkit.modules.zcashmemojournal

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** A written export: the file to share, its name and the SHA-256 of its exact bytes. */
internal data class MemoJournalExportFile(val uri: Uri, val fileName: String, val sha256: String)

/** Writes the journal CSV to the app cache and builds the share sheet intent for it. */
internal object MemoJournalCsvShare {
    /** The export folder in the app cache; the only folder the file provider shares. */
    const val DIR = "memo-journal"
    private const val MIME = "text/csv"

    /**
     * Writes [csv] off the main thread as [name] and returns the file with the hash of the bytes
     * written; the previous export (of the journal or the cashier's Z-report) is replaced.
     */
    suspend fun write(context: Context, csv: String, name: String = MemoJournalExport.fileName()): MemoJournalExportFile = withContext(Dispatchers.IO) {
        val (file, sha256) = writeFile(context.cacheDir, csv, name)
        val uri = FileProvider.getUriForFile(context, context.packageName + ".memojournal.files", file)
        MemoJournalExportFile(uri, name, sha256)
    }

    /**
     * Writes [csv] as [name] into the export folder of [cacheDir], after removing the previous
     * export, and returns the file and the SHA-256 of its bytes.
     */
    fun writeFile(cacheDir: File, csv: String, name: String): Pair<File, String> {
        val dir = File(cacheDir, DIR)
        val file = File(dir, name)
        require(file.parentFile == dir && name.isNotBlank() && name != "." && name != "..") { "not a file name: $name" }
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        val bytes = MemoJournalExport.bytes(csv)
        file.writeBytes(bytes)
        return file to MemoJournalExport.sha256(bytes)
    }

    /**
     * Deletes every export left in [cacheDir]: run at app start, so a journal CSV or Z-report
     * shared earlier does not stay on the phone. Not right after sharing: the app picked in the
     * share sheet may still be reading it.
     */
    fun clearExports(cacheDir: File) {
        File(cacheDir, DIR).listFiles()?.forEach { it.delete() }
    }

    /**
     * The share sheet for [export]; its text is the checksum line, so the hash travels with the
     * file, then [extra] on its own line if given ([MemoJournalExport.shareText]).
     */
    fun chooser(export: MemoJournalExportFile, title: String, extra: String? = null): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = MIME
            putExtra(Intent.EXTRA_STREAM, export.uri)
            putExtra(Intent.EXTRA_SUBJECT, export.fileName)
            putExtra(Intent.EXTRA_TEXT, MemoJournalExport.shareText(export.sha256, export.fileName, extra))
            clipData = ClipData.newRawUri(export.fileName, export.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, title)
    }
}
