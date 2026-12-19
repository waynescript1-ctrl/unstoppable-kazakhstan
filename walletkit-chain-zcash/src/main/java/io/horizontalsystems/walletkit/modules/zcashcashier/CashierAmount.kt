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

    /** Whether [kzt] is whole tiyn: at most two decimals once trailing zeros are dropped, as a typed amount. */
    fun isTiyn(kzt: BigDecimal): Boolean = kzt.stripTrailingZeros().scale() <= 2

    /**
     * [kzt] in ZEC at [rateKztPerZec] (tenge for one ZEC), rounded up to the next zatoshi, so the
     * shop is never paid less than it asked because of rounding; null when the rate is not
     * positive, when [kzt] is worth less than one zatoshi (it is refused, not rounded up to one),
     * or when the result is no valid ZIP-321 amount.
     */
    fun zecFor(kzt: BigDecimal, rateKztPerZec: BigDecimal): BigDecimal? {
        if (rateKztPerZec.signum() <= 0 || kzt.signum() <= 0 || kzt < rateKztPerZec.multiply(ZATOSHI)) return null
        val zec = kzt.divide(rateKztPerZec, ZcashRequestUri.MAX_AMOUNT_DECIMALS, RoundingMode.UP)
        return zec.takeIf { ZcashRequestUri.isValidAmount(it) }
    }

    /** Whether [zec], the ZEC amount of [kzt] at [rateKztPerZec], was rounded up: it is worth more than [kzt]. */
    fun roundedUp(kzt: BigDecimal, rateKztPerZec: BigDecimal, zec: BigDecimal): Boolean =
        zec.multiply(rateKztPerZec).compareTo(kzt) != 0

    /** The typed amount with its tip, its ZEC at the rate (rounded up?), and what the line under it says. */
    data class Preview(
        val amountKzt: BigDecimal?,
        val tipKzt: BigDecimal?,
        val totalKzt: BigDecimal?,
        val zec: BigDecimal?,
        val roundedUp: Boolean,
        val check: Check,
    )

    /**
     * [text] with a tip of [tipPercent] at [rateKztPerZec] (null while there is no usable rate).
     * An amount whose tip would pass [MAX_KZT] is [Check.Invalid], one below the shop's [minKzt]
     * [Check.BelowMinimum]; the check is that of the total.
     */
    fun preview(text: String, tipPercent: Int, rateKztPerZec: BigDecimal?, minKzt: BigDecimal? = null): Preview {
        val amount = parseKzt(text)
        val total = amount?.let { CashierTip.total(it, tipPercent) }
        val zec = if (total != null && rateKztPerZec != null) zecFor(total, rateKztPerZec) else null
        val roundedUp = zec != null && total != null && rateKztPerZec != null && roundedUp(total, rateKztPerZec, zec)
        return Preview(amount, amount?.let { CashierTip.of(it, tipPercent) }, total, zec, roundedUp, checkOf(text, total, rateKztPerZec, minKzt))
    }

    // the check of the total: past the limit with its tip, below the shop's minimum, else that of the text
    private fun checkOf(text: String, total: BigDecimal?, rateKztPerZec: BigDecimal?, minKzt: BigDecimal?): Check = when {
        parseKzt(text) != null && total == null -> Check.Invalid
        total != null && minKzt != null && total < minKzt -> Check.BelowMinimum
        total != null && rateKztPerZec != null && zecFor(total, rateKztPerZec) == null -> Check.TooSmall
        else -> check(text, rateKztPerZec)
    }

    /**
     * Whether a product at [priceKzt] can be sold with a tip of [tipPercent]: its total is valid,
     * not below [minKzt] and, at [rateKztPerZec] when known, worth at least one zatoshi, as a typed
     * amount must be to be issued.
     */
    fun sellable(priceKzt: BigDecimal, tipPercent: Int, minKzt: BigDecimal?, rateKztPerZec: BigDecimal? = null): Boolean {
        val total = CashierTip.total(priceKzt, tipPercent) ?: return false
        val aboveMinimum = minKzt == null || total >= minKzt
        return aboveMinimum && (rateKztPerZec == null || zecFor(total, rateKztPerZec) != null)
    }

    /** What the typed amount allows, for the line under it. */
    enum class Check { Empty, Invalid, TooSmall, BelowMinimum, Ok }

    /**
     * [text] as typed, at [rateKztPerZec] when known: [Check.Invalid] for anything [parseKzt]
     * refuses (zero, a sign, three decimals, above [MAX_KZT]), [Check.TooSmall] for an amount worth
     * less than one zatoshi at the rate.
     */
    fun check(text: String, rateKztPerZec: BigDecimal?): Check {
        val kzt = parseKzt(text)
        return when {
            text.isBlank() -> Check.Empty
            kzt == null -> Check.Invalid
            rateKztPerZec != null && zecFor(kzt, rateKztPerZec) == null -> Check.TooSmall
            else -> Check.Ok
        }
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
