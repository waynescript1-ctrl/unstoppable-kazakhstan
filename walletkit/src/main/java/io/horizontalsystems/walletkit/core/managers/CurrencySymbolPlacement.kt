package io.horizontalsystems.walletkit.core.managers

/**
 * Where a currency symbol goes around a formatted amount. The tenge is written after the number,
 * as in Kazakhstan (`5 000 ₸`), joined by a no-break space so the two never wrap apart; other
 * symbols stay in front of the number, as upstream shows them (`$27.1`).
 */
object CurrencySymbolPlacement {
    private const val NO_BREAK_SPACE = '\u00A0'
    private val symbolsAfter = setOf("₸")

    fun isAfter(symbol: String): Boolean = symbol in symbolsAfter

    /** [number] with [symbol] on its side, and "< " in front when the amount is below what is shown. */
    fun decorate(number: String, symbol: String?, lessThan: Boolean): String {
        val withSymbol = when {
            symbol == null -> number
            isAfter(symbol) -> "$number$NO_BREAK_SPACE$symbol"
            else -> "$symbol$number"
        }
        return if (lessThan) "< $withSymbol" else withSymbol
    }
}
