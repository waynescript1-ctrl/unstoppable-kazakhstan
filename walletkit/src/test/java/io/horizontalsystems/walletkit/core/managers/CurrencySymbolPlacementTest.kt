package io.horizontalsystems.walletkit.core.managers

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

class CurrencySymbolPlacementTest {

    private val nbsp = '\u00A0'
    private fun kk(value: String) = NumberFormat.getInstance(Locale.forLanguageTag("kk")).apply { maximumFractionDigits = 2 }.format(BigDecimal(value))

    @Test
    fun tengeGoesAfterTheAmountWithANoBreakSpace() {
        assertEquals("1${nbsp}234,56${nbsp}₸", CurrencySymbolPlacement.decorate(kk("1234.56"), "₸", lessThan = false))
        assertEquals("5${nbsp}000${nbsp}₸", CurrencySymbolPlacement.decorate(kk("5000"), "₸", lessThan = false))
    }

    @Test
    fun otherSymbolsStayInFront() {
        assertEquals("$1,234.56", CurrencySymbolPlacement.decorate("1,234.56", "$", lessThan = false))
        assertEquals("€27,1", CurrencySymbolPlacement.decorate("27,1", "€", lessThan = false))
        assertEquals("₽100", CurrencySymbolPlacement.decorate("100", "₽", lessThan = false))
    }

    @Test
    fun lessThanComesFirstOnBothSides() {
        assertEquals("< $0.01", CurrencySymbolPlacement.decorate("0.01", "$", lessThan = true))
        assertEquals("< 0,01${nbsp}₸", CurrencySymbolPlacement.decorate("0,01", "₸", lessThan = true))
    }

    @Test
    fun aLargeAmountKeepsItsWordBeforeTheTenge() {
        // LargeNumberFormat in Kazakh: number, no-break space, "млрд"
        assertEquals("1,43${nbsp}млрд${nbsp}₸", CurrencySymbolPlacement.decorate("1,43${nbsp}млрд", "₸", lessThan = false))
        assertEquals("$1,43${nbsp}млрд", CurrencySymbolPlacement.decorate("1,43${nbsp}млрд", "$", lessThan = false))
    }

    @Test
    fun noSymbolLeavesTheNumber() {
        assertEquals("0,05", CurrencySymbolPlacement.decorate("0,05", null, lessThan = false))
        assertEquals("< 0,05", CurrencySymbolPlacement.decorate("0,05", null, lessThan = true))
    }

    @Test
    fun kazakhLargeNumbersDoNotBreakBeforeTheWord() {
        val kk = File("src/main/res/values-kk/strings.xml").readText()
        val format = Regex("<string name=\"LargeNumberFormat\">([^<]*)</string>").find(kk)!!.groupValues[1]
        assertEquals("%1\$s\\u00A0%2\$s", format)
    }
}
