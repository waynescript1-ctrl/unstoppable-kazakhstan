package io.horizontalsystems.walletkit.uiv3.components.controls

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import io.horizontalsystems.walletkit.core.managers.CurrencySymbolPlacement

/**
 * The currency symbol around the fiat amount being typed. With [followsPlacement] it goes where
 * [CurrencySymbolPlacement] puts it (the tenge after the number); without it, in front, as the
 * fields that do not opt in show it.
 */
object FiatAmountSymbol {

    /** The grey text of the empty field. */
    fun hint(symbol: String, followsPlacement: Boolean): String = decorate("0", symbol, followsPlacement)

    /**
     * The typed [text] with the symbol, shown but not edited. The cursor stays inside the typed
     * digits: offsets past them, on a suffix, map to the end of the amount.
     */
    fun transform(text: String, symbol: String, followsPlacement: Boolean): TransformedText {
        if (text.isEmpty()) return TransformedText(AnnotatedString(text), OffsetMapping.Identity)
        val start = if (after(symbol, followsPlacement)) 0 else symbol.length
        return TransformedText(
            text = AnnotatedString(decorate(text, symbol, followsPlacement)),
            offsetMapping = object : OffsetMapping {
                override fun originalToTransformed(offset: Int) = offset + start
                override fun transformedToOriginal(offset: Int) = (offset - start).coerceIn(0, text.length)
            },
        )
    }

    private fun after(symbol: String, followsPlacement: Boolean) =
        followsPlacement && CurrencySymbolPlacement.isAfter(symbol)

    private fun decorate(number: String, symbol: String, followsPlacement: Boolean) =
        if (after(symbol, followsPlacement)) {
            CurrencySymbolPlacement.decorate(number, symbol, lessThan = false)
        } else {
            "$symbol$number"
        }
}
