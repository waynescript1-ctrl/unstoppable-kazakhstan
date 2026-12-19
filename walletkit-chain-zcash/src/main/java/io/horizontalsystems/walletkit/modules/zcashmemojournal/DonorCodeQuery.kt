package io.horizontalsystems.walletkit.modules.zcashmemojournal

/**
 * A journal search read as a donor code, so a donor finds a donation by the code on the receipt
 * (`E90Q-WA2D-Q`) however it is typed or pasted: in any case, with or without spaces, dashes and
 * the check symbol, with `I`, `L` and `O` read as the parser reads them (docs/AQ1.md).
 */
object DonorCodeQuery {
    private const val CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private const val CHECK_SYMBOLS = CROCKFORD + "*~\$=U"
    private const val CODE_LENGTH = 8

    /** A group of four, as the receipt prints it, is the shortest part of a code searched for. */
    private const val MIN_PART = 4

    private const val DASHES = "-\u2010\u2011\u2012\u2013\u2014\u2212"

    /** The receipt's shape: two groups of four and a check symbol, split by spaces or dashes. */
    private val receiptShape = Regex("\\S{4}[\\s$DASHES]+\\S{4}[\\s$DASHES]+\\S")

    /**
     * The donor code [query] names, in the journal's form: 4 to 8 code characters, or 9 whose
     * last is the matching check symbol (the eight without it). Null when it names none.
     */
    fun key(query: String): String? {
        val code = clean(query)
        return when {
            code.length in MIN_PART..CODE_LENGTH && code.all { it in CROCKFORD } -> code
            code.length == CODE_LENGTH + 1 -> FundMemo.normalizeCode(code)
            else -> null
        }
    }

    /**
     * True when [query] is a donor code with a check symbol that does not match it. A word of
     * nine letters reads like a code too, so a query counts only with a digit in it or in the
     * receipt's shape.
     */
    fun checkSymbolMismatch(query: String): Boolean {
        val code = clean(query)
        val codeLike = code.length == CODE_LENGTH + 1 &&
            code.take(CODE_LENGTH).all { it in CROCKFORD } &&
            code.last() in CHECK_SYMBOLS
        val typedAsCode = query.any { it in '0'..'9' } || receiptShape.matches(query.trim())
        return codeLike && typedAsCode && FundMemo.normalizeCode(code) == null
    }

    private fun clean(query: String): String =
        query.filterNot { it.isWhitespace() || it in DASHES }
            .uppercase()
            .replace('I', '1').replace('L', '1').replace('O', '0')
}
