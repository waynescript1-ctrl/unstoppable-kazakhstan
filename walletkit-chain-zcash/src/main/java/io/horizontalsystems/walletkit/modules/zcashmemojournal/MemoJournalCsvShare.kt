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
    private const val DIR = "memo-journal"
    private const val MIME = "text/csv"

    /**
     * Writes [csv] off the main thread as [name] and returns the file with the hash of the bytes
     * written; the previous export (of the journal or the cashier's Z-report) is replaced.
     */
    suspend fun write(context: Context, csv: String, name: String = MemoJournalExport.fileName()): MemoJournalExportFile = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, DIR)
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, name)
        val bytes = MemoJournalExport.bytes(csv)
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(context, context.packageName + ".memojournal.files", file)
        MemoJournalExportFile(uri, name, MemoJournalExport.sha256(bytes))
    }

    /** The share sheet for [export]; its text is the checksum line, so the hash travels with the file. */
    fun chooser(export: MemoJournalExportFile, title: String): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = MIME
            putExtra(Intent.EXTRA_STREAM, export.uri)
            putExtra(Intent.EXTRA_SUBJECT, export.fileName)
            putExtra(Intent.EXTRA_TEXT, MemoJournalExport.checksumLine(export.sha256, export.fileName))
            clipData = ClipData.newRawUri(export.fileName, export.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, title)
    }
}
