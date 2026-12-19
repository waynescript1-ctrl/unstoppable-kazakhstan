package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import java.math.BigDecimal
import java.math.RoundingMode

/** Tenge amounts typed by the cashier and their ZEC value at the rate of the moment of issue. */
object CashierAmount {
    /** One zatoshi. */
    val ZATOSHI = BigDecimal("0.00000001")

    /** The largest invoice: 100 million tenge. */
    val MAX_KZT = BigDecimal("100000000")

    /** Half a tenge: amounts that differ by less are the same at the rate of issue. */
    private val HALF_TENGE = BigDecimal("0.5")

    private val kztRegex = Regex("^[0-9]{1,9}([.,][0-9]{0,2})?$")

    /**
     * The tenge amount of [text] as typed: digits, a dot or a comma, at most two decimals, spaces
     * (thousand separators) ignored; null for anything else, zero, or above [MAX_KZT].
     */
    fun parseKzt(text: String): BigDecimal? {
        val compact = text.filterNot { it == ' ' || it == '\u00A0' || it == '\u202F' }
        return compact
            .takeIf { kztRegex.matches(it) }
            ?.replace(',', '.')
            ?.trimEnd('.')
            ?.toBigDecimalOrNull()
            ?.takeIf { it.signum() > 0 && it <= MAX_KZT }
    }

    /**
     * [kzt] in ZEC at [rateKztPerZec] (tenge for one ZEC), rounded to the zatoshi; null when the
     * rate is not positive or the result is no valid ZIP-321 amount (below one zatoshi).
     */
    fun zecFor(kzt: BigDecimal, rateKztPerZec: BigDecimal): BigDecimal? {
        if (rateKztPerZec.signum() <= 0 || kzt.signum() <= 0) return null
        val zec = kzt.divide(rateKztPerZec, ZcashRequestUri.MAX_AMOUNT_DECIMALS, RoundingMode.HALF_UP)
        return zec.takeIf { it >= ZATOSHI && ZcashRequestUri.isValidAmount(it) }
    }

    /**
     * How far a payment may be from the invoice and still pay it exactly: the ZEC worth of half a
     * tenge at the rate of issue, rounded up to the zatoshi, and never less than one zatoshi.
     */
    fun tolerance(rateKztPerZec: BigDecimal): BigDecimal {
        if (rateKztPerZec.signum() <= 0) return ZATOSHI
        val half = HALF_TENGE.divide(rateKztPerZec, ZcashRequestUri.MAX_AMOUNT_DECIMALS, RoundingMode.UP)
        return half.max(ZATOSHI)
    }

    /** [zec] in tenge at [rateKztPerZec], to the tiyn. */
    fun kztFor(zec: BigDecimal, rateKztPerZec: BigDecimal): BigDecimal =
        zec.multiply(rateKztPerZec).setScale(2, RoundingMode.HALF_UP)
}
