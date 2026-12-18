package io.horizontalsystems.walletkit.modules.zcashmemojournal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Parses every row of the test vector table in docs/AQ1.md, so the format description and the
 * parser cannot drift apart: a row added to the document is a new test case.
 */
class Aq1VectorsTest {

    private data class Vector(val memo: String, val expected: List<String>)

    private val vectors: List<Vector> by lazy { readVectors(docFile().readText(Charsets.UTF_8)) }

    @Test
    fun everyVectorParsesAsDocumented() {
        vectors.forEach { vector ->
            assertEquals("memo `${vector.memo}`", vector.expected, columns(FundMemo.parse(vector.memo)))
        }
    }

    @Test
    fun tableCoversEveryMemoType() {
        val types = vectors.map { it.expected[0] }.toSet()
        assertEquals(setOf("donation", "spend", "vote", "anchor", "plain", "empty"), types)
        assertTrue("found ${vectors.size} vectors", vectors.size >= 15)
    }

    @Test
    fun rowReaderUnescapesPipes() {
        val row = "| `AQ1\\|a\\|7KQ2M9XD\\|x \\| y` | donation | a | | 7KQ2M9XD | | x \\| y |"
        assertEquals(
            listOf(Vector("AQ1|a|7KQ2M9XD|x | y", listOf("donation", "a", "", "7KQ2M9XD", "", "x | y"))),
            readVectors(row)
        )
    }

    /** The memo as the table shows it: type, slug, proposal, donor code, vote, text. */
    private fun columns(memo: FundMemo): List<String> = when (memo) {
        is FundMemo.Donation -> listOf("donation", memo.slug, "", memo.code, "", memo.note)
        is FundMemo.Spend -> listOf("spend", memo.slug, memo.proposal?.toString() ?: "", "", "", memo.receipt)
        is FundMemo.Vote -> listOf("vote", memo.slug, memo.proposal.toString(), memo.code, if (memo.yes) "yes" else "no", "")
        is FundMemo.Anchor -> listOf("anchor", memo.slug, memo.proposal.toString(), "", "", memo.digest)
        is FundMemo.Plain -> listOf("plain", "", "", "", "", memo.text)
        FundMemo.Empty -> listOf("empty", "", "", "", "", "")
    }

    private fun readVectors(markdown: String): List<Vector> =
        markdown.lines()
            .filter { it.startsWith("| `") }
            .map { line ->
                val cells = splitRow(line)
                require(cells.size == COLUMNS) { "expected $COLUMNS cells in: $line" }
                val memoCell = cells[0].trim()
                require(memoCell.length >= 2 && memoCell.startsWith('`') && memoCell.endsWith('`')) { "memo is not code: $line" }
                Vector(unescape(memoCell.substring(1, memoCell.length - 1)), cells.drop(1).map { unescape(it).trim() })
            }

    // Cells are separated by `|`; a `\|` belongs to the cell
    private fun splitRow(line: String): List<String> {
        val inner = line.trim().removePrefix("|").removeSuffix("|")
        val cells = mutableListOf<String>()
        val cell = StringBuilder()
        var i = 0
        while (i < inner.length) {
            val c = inner[i]
            when {
                c == '\\' && inner.getOrNull(i + 1) == '|' -> {
                    cell.append("\\|")
                    i++
                }

                c == '|' -> {
                    cells.add(cell.toString())
                    cell.clear()
                }

                else -> cell.append(c)
            }
            i++
        }
        cells.add(cell.toString())
        return cells
    }

    private fun unescape(text: String) = text.replace("\\|", "|")

    private fun docFile(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            val doc = File(dir, "docs/AQ1.md")
            if (doc.isFile) return doc
            dir = dir.parentFile
        }
        error("docs/AQ1.md not found above ${System.getProperty("user.dir")}")
    }

    private companion object {
        const val COLUMNS = 7
    }
}
