package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import kotlin.random.Random

/**
 * docs/CASHIER.md#z-report: product names with quotes, commas, line breaks and a leading `=`, `+`,
 * `-`, `@`, tab or `'` go into the Z-report and come back out: the file parses as RFC 4180 into
 * exactly its records, no product cell starts like a spreadsheet formula, and removing the one
 * `'` the report may put in front gives back the name, so no two names share a cell.
 */
class CashierZReportFuzzTest {
    private val formulaStarts = "=+-@\t\r"
    private val alphabet = "=+-@\t'\",; ab шқ19\r\n"

    private fun order(number: Int, item: String) = ShopOrder(
        number, "dukeni-almaty", "CODE${number.toString().padStart(4, '0')}", BigDecimal("1000"), BigDecimal("250000"),
        BigDecimal("0.004"), 1_766_000_000L + number, 1_766_000_900L + number, item = item,
    )

    private fun report(names: List<String>): String = CashierZReport.build(
        CashierBook(names.mapIndexed { i, name -> CashierMatch.state(order(i + 1, name), emptyList(), 0) }, emptyList()),
    )

    // RFC 4180: fields split on commas and records on CRLF, both outside quotes; "" is a quote
    private fun parse(csv: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var fields = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        while (i < csv.length) {
            val c = csv[i]
            when {
                quoted && c == '"' && csv.getOrNull(i + 1) == '"' -> field.append('"').also { i++ }
                c == '"' -> quoted = !quoted
                !quoted && c == ',' -> fields.add(field.toString()).also { field.clear() }
                !quoted && c == '\r' && csv.getOrNull(i + 1) == '\n' -> {
                    fields.add(field.toString())
                    field.clear()
                    records.add(fields)
                    fields = mutableListOf()
                    i++
                }
                else -> field.append(c)
            }
            i++
        }
        return records
    }

    private fun original(cell: String) = cell.removePrefix("'")

    @Test
    fun everyProductNameComesBackAndNoneStartsAFormula() {
        val random = Random(20261220)
        val names = List(3000) { String(CharArray(random.nextInt(1, 12)) { alphabet[random.nextInt(alphabet.length)] }) }
        val records = parse(report(names))
        assertEquals(names.size + 1, records.size)
        val product = CashierZReport.HEADER.indexOf("product")
        records.drop(1).forEachIndexed { i, record ->
            assertEquals(CashierZReport.HEADER.size, record.size)
            val cell = record[product]
            assertTrue("cell ${i + 1} starts a formula: $cell", cell.isEmpty() || cell[0] !in formulaStarts)
            assertEquals("name ${i + 1}", names[i], original(cell))
        }
    }

    @Test
    fun aNameStartingWithAnApostropheDoesNotShareACellWithAFormulaShapedOne() {
        val product = CashierZReport.HEADER.indexOf("product")
        val cells = parse(report(listOf("=1+1", "'=1+1"))).drop(1).map { it[product] }
        assertNotEquals(cells[0], cells[1])
        assertEquals(listOf("=1+1", "'=1+1"), cells.map(::original))
    }
}
