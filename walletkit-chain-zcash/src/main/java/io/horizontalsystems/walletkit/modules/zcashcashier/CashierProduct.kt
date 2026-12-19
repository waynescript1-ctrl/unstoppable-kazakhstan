package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.AddressUriParser
import java.math.BigDecimal

/**
 * A product of the shop's short list: a name and a price in tenge. A tap on it issues an order for
 * that price. The name goes into the payment request's label (shown to the customer by their
 * wallet), never into the memo: the memo stays the invoice memo the matching reads.
 */
data class CashierProduct(val name: String, val priceKzt: BigDecimal)

object CashierProducts {
    /** At most 20 products: a short list for a till, not a catalogue. */
    const val MAX = 20

    /** At most 40 characters of name. */
    const val MAX_NAME = 40

    /** At most 3 combining marks on one letter: more pile up over the lines around the name. */
    const val MAX_MARKS = 3

    /**
     * [input] as a product name: trimmed, inner runs of spaces made one; null when empty, longer
     * than [MAX_NAME], or holding a control character, one that hides or reorders text, half of a
     * surrogate pair alone, or more than [MAX_MARKS] combining marks on one letter.
     */
    fun name(input: String): String? {
        val name = input.trim().replace(Regex("\\s+"), " ")
        val clean = name.none { it.isISOControl() } && !AddressUriParser.hasHiddenControl(name)
        return name.takeIf { it.isNotEmpty() && it.length <= MAX_NAME && clean && wellFormed(it) }
    }

    // no lone surrogate half (it is no character and breaks UTF-8), and no pile of combining
    // marks, which draws over the lines above and below
    private fun wellFormed(name: String): Boolean {
        var marks = 0
        return name.codePoints().allMatch { cp ->
            val type = Character.getType(cp)
            marks = if (type == Character.NON_SPACING_MARK.toInt() || type == Character.ENCLOSING_MARK.toInt()) marks + 1 else 0
            type != Character.SURROGATE.toInt() && marks <= MAX_MARKS
        }
    }

    /** Whether [product], as read from the saved file, could have been added. */
    fun isValid(product: CashierProduct): Boolean =
        name(product.name) == product.name && product.priceKzt.signum() > 0 && product.priceKzt <= CashierAmount.MAX_KZT &&
            CashierAmount.isTiyn(product.priceKzt)

    /** [products] with a product named [nameInput] at [priceText] tenge added; null when either is not valid, the name is taken or the list is full. */
    fun add(products: List<CashierProduct>, nameInput: String, priceText: String): List<CashierProduct>? {
        val name = name(nameInput)
        val price = CashierAmount.parseKzt(priceText)
        val valid = name != null && price != null && products.size < MAX && products.none { it.name.equals(name, ignoreCase = true) }
        return if (valid && name != null && price != null) products + CashierProduct(name, price) else null
    }
}
