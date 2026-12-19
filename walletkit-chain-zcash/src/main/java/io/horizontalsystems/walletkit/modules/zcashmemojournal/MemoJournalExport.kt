package io.horizontalsystems.walletkit.modules.zcashmemojournal

import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * The exact bytes of an exported journal file and their SHA-256. Two auditors who export the same
 * rows get the same file, byte for byte, so comparing the hashes compares the exports.
 */
object MemoJournalExport {
    // Spreadsheet apps read a UTF-8 file as UTF-8 (Kazakh and Russian text included) when it starts with a BOM
    private const val BOM = "\uFEFF"
    private const val SHORT_PART = 8

    fun fileName(date: LocalDate = LocalDate.now(ZoneOffset.UTC)) = "memo-journal-$date.csv"

    /** The file as written: a UTF-8 BOM, then [csv] in UTF-8. */
    fun bytes(csv: String): ByteArray = (BOM + csv).toByteArray(Charsets.UTF_8)

    /** SHA-256 of [bytes], lowercase hex, as `sha256sum` prints it. */
    fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /** The first and last 8 hex digits, enough to compare two exports by eye. */
    fun shortHash(hex: String): String =
        if (hex.length <= SHORT_PART * 2) hex else hex.take(SHORT_PART) + "…" + hex.takeLast(SHORT_PART)

    /** A line `sha256sum -c` checks: the hash, two spaces, the file name. */
    fun checksumLine(hex: String, fileName: String): String = "$hex  $fileName"

    /**
     * The share text of an export: its [checksumLine], then [extra] on a line of its own if given.
     * `sha256sum -c` checks the first line and reports the second as not a checksum line.
     */
    fun shareText(hex: String, fileName: String, extra: String? = null): String =
        listOfNotNull(checksumLine(hex, fileName), extra).joinToString("\n")
}
