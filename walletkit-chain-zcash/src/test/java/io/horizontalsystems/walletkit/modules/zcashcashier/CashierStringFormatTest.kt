package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.util.IllegalFormatException
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Every string of the cashier and the memo journal formats in all 11 languages with the arguments
 * the code gives the English one: the same placeholders, and no stray `%` that would make
 * `getString(id, args)` throw on the screen in one language only.
 */
class CashierStringFormatTest {
    private val res = File("../walletkit/src/main/res")
    private val locales = listOf("values", "values-ru", "values-kk", "values-de", "values-es", "values-fr", "values-pt-rBR", "values-tr", "values-fa", "values-zh", "values-ko")
    private val placeholder = Regex("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[a-zA-Z%]")

    private fun strings(dir: String): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(res, "$dir/strings.xml"))
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) }
            .filter { it.attributes.getNamedItem("translatable")?.nodeValue != "false" }
            .associate { it.attributes.getNamedItem("name").nodeValue to it.textContent }
            .filterKeys { it.startsWith("Zcash_Cashier_") || it.startsWith("Zcash_MemoJournal_") }
    }

    private fun placeholders(text: String) = placeholder.findAll(text).map { it.value }.sorted().toList()

    // what the code passes for each placeholder of the English string: a number for %d, text for %s
    private fun arguments(english: String): List<Any> = placeholder.findAll(english)
        .filter { it.value != "%%" }
        .sortedBy { it.groupValues[1].removeSuffix("$").toIntOrNull() ?: 0 }
        .map { match ->
            val arg: Any = if (match.value.endsWith("d")) 1234 else "x"
            arg
        }
        .toList()

    @Test
    fun everyLanguageHasEachStringWithTheEnglishPlaceholders() {
        assertEquals(11, locales.size)
        val english = strings("values")
        assertTrue("the cashier and journal strings were found", english.size > 100)
        locales.drop(1).forEach { dir ->
            val translated = strings(dir)
            english.forEach { (name, text) ->
                val other = translated[name] ?: return@forEach fail("$dir has no $name")
                assertEquals("$dir $name", placeholders(text), placeholders(other))
            }
        }
    }

    @Test
    fun everyStringWithArgumentsFormatsInEveryLanguage() {
        val english = strings("values").filterValues { text -> placeholder.findAll(text).any { it.value != "%%" } }
        assertTrue("strings with arguments were found", english.size > 30)
        locales.forEach { dir ->
            val translated = strings(dir)
            english.forEach { (name, text) ->
                val args = arguments(text)
                try {
                    val shown = String.format(Locale.ROOT, translated.getValue(name), *args.toTypedArray())
                    // every argument reached the text: a number shows as its digits, text as x
                    args.forEach { arg -> assertTrue("$dir $name: $shown", shown.contains(arg.toString())) }
                } catch (e: IllegalFormatException) {
                    fail("$dir $name does not format: ${e.message}")
                }
            }
        }
    }
}
