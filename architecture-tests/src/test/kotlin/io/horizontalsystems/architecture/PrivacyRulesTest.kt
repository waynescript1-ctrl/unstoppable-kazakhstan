package io.horizontalsystems.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The privacy claims of docs/THREAT_MODEL.md that can be read off the source code: what the
 * memo journal, the cashier and the payment-request code never do. Each rule names the files it
 * covers; docs/THREAT_MODEL.md names the rule next to its claim.
 */
class PrivacyRulesTest {

    private val production = Konsist.scopeFromProject()
        .slice { !it.modulePath.startsWith("/.claude/") && !TEST_SOURCE_SET.containsMatchIn(it.modulePath) }

    // The memo journal, the cashier and the journal's data source: they handle memo text.
    private val memoCode = production.slice { file ->
        MEMO_PACKAGES.any { it in file.modulePath } || file.modulePath.endsWith("/ZcashMemoJournalSource.kt")
    }

    // Everything of the fork that reads, builds or fetches what a payment carries.
    private val privacyCode = production.slice { file ->
        MEMO_PACKAGES.any { it in file.modulePath } || PRIVACY_FILES.any { file.modulePath.endsWith("/$it") }
    }

    @Test
    fun memoJournalAndCashierOpenNoNetworkConnection() {
        val files = memoCode.files.toList()
        assertTrue("found ${files.size} files", files.size >= 20)
        files.forEach { file ->
            file.imports.forEach { import ->
                assertTrue("${file.modulePath} imports ${import.name}", NETWORK_PACKAGES.none { import.name.startsWith(it) })
            }
            val code = file.text.withoutCommentsAndLiteralText()
            NETWORK_CALLS.forEach { assertTrue("${file.modulePath} uses $it", !code.contains(it)) }
        }
    }

    @Test
    fun memoAndRateCodeLogsOnlyFixedText() {
        val files = privacyCode.files.toList()
        assertTrue("found ${files.size} files", files.size >= 25)
        files.forEach { file ->
            assertTrue(file.modulePath, file.imports.none { it.name == "android.util.Log" })
            val code = file.text.withoutComments()
            assertTrue(file.modulePath, !PRINT_CALL.containsMatchIn(code))
            // a log line is a fixed text and the exception: never a memo, a key or an address
            TIMBER_CALL.findAll(code).forEach { call ->
                assertTrue("${file.modulePath}: ${call.value}", FIXED_TIMBER_CALL.matches(call.value))
            }
        }
    }

    @Test
    fun exportsAreWrittenOnlyByTheExportActions() {
        val writers = production.files
            .filter { WRITE_EXPORT in it.text.withoutCommentsAndLiteralText() }
            .associate { file ->
                val code = file.text.withoutComments()
                file.name to WRITE_EXPORT.toRegex(RegexOption.LITERAL).findAll(code)
                    .map { call -> FUNCTION.findAll(code.substring(0, call.range.first)).last().groupValues[1] }
                    .toSet()
            }
        assertEquals(
            mapOf("ZcashMemoJournalScreen" to setOf("exportCsv"), "ZcashCashierScreen" to setOf("exportZReport")),
            writers,
        )
        // in the memo journal and the cashier, files are written in three places only: the CSV
        // share, the ledger and the refund book (both in the app's private files)
        memoCode.files
            .filter { file -> FILE_WRITES.any { it in file.text.withoutCommentsAndLiteralText() } }
            .map { it.name }
            .toSet()
            .let { assertEquals(setOf("MemoJournalCsvShare", "CashierLedgerStore", "CashierRefundBookStore"), it) }
    }

    @Test
    fun theAppKeepsItsFilesOutOfBackups() {
        // the cashier's orders and the last export live in the app's files and cache
        val manifests = PROJECT_ROOT.listFiles().orEmpty()
            .flatMap { module -> File(module, "src").listFiles().orEmpty().map { File(it, "AndroidManifest.xml") } }
            .filter { it.isFile }
        assertTrue("found ${manifests.size} manifests", manifests.size >= 5)
        manifests.forEach { assertTrue(it.path, "android:allowBackup=\"true\"" !in it.readText()) }
        assertTrue(File(PROJECT_ROOT, "app/src/main/AndroidManifest.xml").readText().contains("android:allowBackup=\"false\""))
    }

    @Test
    fun theThreatModelNamesOnlyTestsThatExist() {
        val doc = File(PROJECT_ROOT, "docs/THREAT_MODEL.md").readText()
        val references = TEST_REFERENCE.findAll(doc).map { it.groupValues[1] to it.groupValues[2] }.toSet()
        assertTrue("found ${references.size} test references", references.size >= 40)
        val testFiles = Konsist.scopeFromProject()
            .slice { !it.modulePath.startsWith("/.claude/") && TEST_SOURCE_SET.containsMatchIn(it.modulePath) }
            .files
            .groupBy { it.name }
        references.forEach { (testClass, method) ->
            val files = testFiles[testClass].orEmpty()
            assertTrue("$testClass is not a test file", files.isNotEmpty())
            assertTrue(
                "$testClass has no test $method",
                files.any { file -> Regex("""@Test\s+fun\s+`?${Regex.escape(method)}`?\s*\(""").containsMatchIn(file.text) },
            )
        }
    }

    private companion object {
        val TEST_SOURCE_SET = Regex("""/src/(test|androidTest)[A-Za-z]*/""")
        val MEMO_PACKAGES = listOf("/modules/zcashmemojournal/", "/modules/zcashcashier/")
        val PRIVACY_FILES = listOf(
            "ZcashMemoJournalSource.kt", "ZcashRequestUri.kt", "AddressUriParser.kt", "Aq1DonationMemo.kt",
            "FallbackFiatRates.kt", "ReceiveRequestMemoFields.kt", "AddressUriService.kt",
        )
        val NETWORK_PACKAGES = listOf(
            "java.net", "javax.net", "okhttp3", "retrofit2", "io.ktor", "io.grpc", "android.webkit", "android.net.http",
        )
        val NETWORK_CALLS = listOf("openConnection", "HttpURLConnection", "Socket(", "URL(")
        val PRINT_CALL = Regex("""(^|[^.\w])(println|print)\s*\(|System\.(out|err)""")
        val TIMBER_CALL = Regex("""\bTimber\s*\.\s*\w+\s*\([^)]*\)""")
        val FIXED_TIMBER_CALL = Regex("""Timber\.[a-z]+\(\s*e\s*,\s*"[^"$\\]*"\s*\)""")
        const val WRITE_EXPORT = "MemoJournalCsvShare.write("
        val FUNCTION = Regex("""\bfun\s+(?:[\w.<>]+\.)?(\w+)\s*\(""")
        val FILE_WRITES = listOf("writeBytes(", "writeText(", "FileOutputStream", "outputStream(", "bufferedWriter(", "appendText(")

        // `SomeTest.method` in the threat model
        val TEST_REFERENCE = Regex("""`(\w+Test)\.(\w+)`""")
        val PROJECT_ROOT = File("..")

        val KoFileDeclaration.modulePath: String
            get() = projectPath.replace('\\', '/')
    }
}
