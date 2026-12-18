package io.horizontalsystems.walletkit.modules.zcashmemojournal

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset

/** Writes the journal CSV to the app cache and builds the share sheet intent for it. */
internal object MemoJournalCsvShare {
    private const val DIR = "memo-journal"
    private const val MIME = "text/csv"

    // Spreadsheet apps read a UTF-8 file as UTF-8 (Kazakh and Russian text included) when it starts with a BOM
    private const val BOM = "\uFEFF"

    fun fileName(date: LocalDate = LocalDate.now(ZoneOffset.UTC)) = "memo-journal-$date.csv"

    /** Writes [csv] off the main thread and returns its content URI; the previous export is replaced. */
    suspend fun write(context: Context, csv: String): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, DIR)
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, fileName())
        file.writeText(BOM + csv, Charsets.UTF_8)
        FileProvider.getUriForFile(context, context.packageName + ".memojournal.files", file)
    }

    fun chooser(uri: Uri, title: String): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, uri.lastPathSegment)
            clipData = ClipData.newRawUri(uri.lastPathSegment, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, title)
    }
}
