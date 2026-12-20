package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Every cashier and memo journal string with arguments, formatted in all 11 languages with sample
 * values like the screen's: no placeholder is left over, no argument shows as "null", and no
 * part of the sentence is left empty (two separators in a row, empty brackets, a separator at an
 * end). The strings are read from the resource files as `CashierStringFormatTest` reads them.
 */
class CashierStringSamplesTest {
    private val res = File("../walletkit/src/main/res")
    private val locales = listOf("values", "values-ru", "values-kk", "values-de", "values-es", "values-fr", "values-pt-rBR", "values-tr", "values-fa", "values-zh", "values-ko")
    private val placeholder = Regex("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[a-zA-Z%]")
    private val leftover = Regex("%\\d+\\$|%[sdf]")
    private val empty = listOf(Regex("·\\s*·"), Regex("\\(\\s*\\)"), Regex(":\\s*[,·]"), Regex("^\\s*[·,]"), Regex("[·,]\\s*$"))

    private fun strings(dir: String): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(res, "$dir/strings.xml"))
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) }
            .filter { it.attributes.getNamedItem("translatable")?.nodeValue != "false" }
            .associate { it.attributes.getNamedItem("name").nodeValue to it.textContent }
            .filterKeys { it.startsWith("Zcash_Cashier_") || it.startsWith("Zcash_MemoJournal_") }
    }

    // sample values as the screen passes them: a count for %d, an amount, a time or a name for %s
    private fun samples(english: String): List<Any> = placeholder.findAll(english)
        .filter { it.value != "%%" }
        .sortedBy { it.groupValues[1].removeSuffix("$").toIntOrNull() ?: 0 }
        .mapIndexed { i, match -> if (match.value.endsWith("d")) 3 + i else SAMPLES[i % SAMPLES.size] }
        .toList()

    @Test
    fun everyStringWithArgumentsReadsWholeInEveryLanguage() {
        val english = strings("values").filterValues { text -> placeholder.findAll(text).any { it.value != "%%" } }
        assertTrue("strings with arguments were found", english.size > 30)
        locales.forEach { dir ->
            val translated = strings(dir)
            english.forEach { (name, text) ->
                val shown = String.format(Locale.ROOT, translated.getValue(name), *samples(text).toTypedArray())
                assertFalse("$dir $name: $shown", leftover.containsMatchIn(shown))
                assertFalse("$dir $name: $shown", shown.contains("null"))
                empty.forEach { pattern -> assertFalse("$dir $name: $shown (${pattern.pattern})", pattern.containsMatchIn(shown)) }
            }
        }
    }

    private companion object {
        val SAMPLES = listOf("1 500 ₸", "0.006 ZEC", "14:05", "dukeni-almaty", "19.12.2026")
    }
}
