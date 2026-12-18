package io.horizontalsystems.walletkit.core.utils

/**
 * The amount field of a payment request: what a keystroke may turn the text into. Only ASCII
 * digits and one decimal separator (`.` or `,`, kept as `.`) are accepted, with at most
 * `maxDecimals` digits after it; leading zeros collapse and a leading separator gets its `0`.
 */
object RequestAmountInput {
    private val amountRegex = Regex("([0-9]*)(\\.([0-9]*))?")

    /** The text to show for [input], or null when the keystroke is refused and the old text stays. */
    fun accept(input: String, maxDecimals: Int?): String? {
        val match = amountRegex.matchEntire(input.trim().replace(',', '.'))
        val fraction = match?.groupValues?.get(3).orEmpty()
        val tooPrecise = maxDecimals != null && fraction.length > maxDecimals
        return if (match == null || tooPrecise) null else shown(match)
    }

    private fun shown(match: MatchResult): String {
        val whole = match.groupValues[1]
        val hasSeparator = match.groups[2] != null
        val wholeShown = whole.trimStart('0').ifEmpty { if (whole.isNotEmpty() || hasSeparator) "0" else "" }
        return if (hasSeparator) "$wholeShown.${match.groupValues[3]}" else wholeShown
    }
}
