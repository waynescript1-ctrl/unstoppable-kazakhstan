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
        val text = input.trim().replace(',', '.')
        val match = amountRegex.matchEntire(text) ?: return null
        val whole = match.groupValues[1]
        val hasSeparator = match.groups[2] != null
        val fraction = match.groupValues[3]
        if (maxDecimals != null && fraction.length > maxDecimals) return null

        val wholeShown = whole.trimStart('0').ifEmpty { if (whole.isNotEmpty() || hasSeparator) "0" else "" }
        return if (hasSeparator) "$wholeShown.$fraction" else wholeShown
    }
}
