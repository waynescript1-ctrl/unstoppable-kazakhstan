package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * docs/THREAT_MODEL.md: an export (memo journal CSV or Z-report) is written to the export folder
 * of the app cache, replaces the previous one, and that folder is all the file provider shares.
 */
class MemoJournalCsvShareTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun anExportIsOneFileInTheExportFolderOfTheCache() {
        val cache = tmp.newFolder("cache")
        val (file, sha256) = MemoJournalCsvShare.writeFile(cache, "a,b\r\n", "memo-journal-2026-12-19.csv")
        assertEquals(File(File(cache, "memo-journal"), "memo-journal-2026-12-19.csv"), file)
        assertArrayEquals(MemoJournalExport.bytes("a,b\r\n"), file.readBytes())
        assertEquals(MemoJournalExport.sha256(file.readBytes()), sha256)
    }

    @Test
    fun aNewExportReplacesThePreviousOne() {
        val cache = tmp.newFolder("cache")
        MemoJournalCsvShare.writeFile(cache, "old\r\n", "memo-journal-2026-12-18.csv")
        MemoJournalCsvShare.writeFile(cache, "new\r\n", "z-report-dukeni-almaty-2026-12-19.csv")
        assertEquals(listOf("z-report-dukeni-almaty-2026-12-19.csv"), File(cache, "memo-journal").list()!!.toList())
    }

    @Test
    fun aNameCannotLeadOutOfTheExportFolder() {
        val cache = tmp.newFolder("cache")
        listOf("../x.csv", "a/b.csv", "..", ".", "").forEach { name ->
            assertThrows(name, IllegalArgumentException::class.java) { MemoJournalCsvShare.writeFile(cache, "x", name) }
        }
        assertTrue(cache.walkTopDown().none { it.isFile })
    }

    @Test
    fun theFileProviderSharesOnlyTheExportFolderAndIsNotExported() {
        val paths = File("src/main/res/xml/zcash_memo_journal_paths.xml").readText()
        val entries = Regex("<([a-z-]+-path)\\b([^>]*)/>").findAll(paths).map { it.groupValues[1] to it.groupValues[2] }.toList()
        assertEquals(1, entries.size)
        assertEquals("cache-path", entries.single().first)
        assertTrue(entries.single().second.contains("path=\"${MemoJournalCsvShare.DIR}/\""))

        val manifest = File("src/main/AndroidManifest.xml").readText()
        val provider = Regex("<provider\\b(.*?)</provider>", RegexOption.DOT_MATCHES_ALL).find(manifest)!!.groupValues[1]
        assertTrue(provider.contains("android:exported=\"false\""))
        assertTrue(provider.contains("@xml/zcash_memo_journal_paths"))
    }

    @Test
    fun exportsLeftFromAnEarlierRunAreDeletedAtStart() {
        val cache = tmp.newFolder("cache")
        MemoJournalCsvShare.writeFile(cache, "a\r\n", "z-report-dukeni-almaty-2026-12-19.csv")
        File(cache, "other.txt").writeText("not ours")

        MemoJournalCsvShare.clearExports(cache)

        assertEquals(emptyList<String>(), File(cache, MemoJournalCsvShare.DIR).list()!!.toList())
        assertTrue(File(cache, "other.txt").exists())
        // nothing exported yet: nothing to do
        MemoJournalCsvShare.clearExports(tmp.newFolder("empty"))
    }
}
