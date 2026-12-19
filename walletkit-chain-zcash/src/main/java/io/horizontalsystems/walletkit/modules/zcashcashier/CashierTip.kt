package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * A tip the customer adds before the QR is shown: none, 5 % or 10 % of the price. The invoice is
 * for the price and the tip together: its tenge amount, ZEC amount and memo (`#n <total> KZT`,
 * the memo's shape unchanged) all carry the total, so the matching and the voice work on the
 * total as for any invoice. The tip is kept apart on the order only for the Z-report and receipt.
 */
object CashierTip {
    /** The choices offered, in percent; 0 is no tip. */
    val PERCENTS = listOf(0, 5, 10)

    private val HUNDRED = BigDecimal(100)

    /** The tip on [priceKzt] at [percent], to the tiyn; null for no tip or a percent not offered. */
    fun of(priceKzt: BigDecimal, percent: Int): BigDecimal? =
        if (percent == 0 || percent !in PERCENTS || priceKzt.signum() <= 0) {
            null
        } else {
            priceKzt.multiply(BigDecimal(percent)).divide(HUNDRED, 2, RoundingMode.HALF_UP).takeIf { it.signum() > 0 }
        }

    /** The price with its tip at [percent]; null for a percent not offered or a total above [CashierAmount.MAX_KZT]. */
    fun total(priceKzt: BigDecimal, percent: Int): BigDecimal? =
        if (percent !in PERCENTS) {
            null
        } else {
            (priceKzt + (of(priceKzt, percent) ?: BigDecimal.ZERO)).takeIf { it <= CashierAmount.MAX_KZT }
        }

    /**
     * Whether [tipKzt] can be the tip in an invoice of [totalKzt]: positive and at most a tenth of
     * the total, give or take the tiyn the tip was rounded to.
     */
    fun fits(tipKzt: BigDecimal, totalKzt: BigDecimal): Boolean =
        tipKzt.signum() > 0 && tipKzt.multiply(BigDecimal.TEN) <= totalKzt + ROUNDING

    // ten times the tiyn a tip is rounded to
    private val ROUNDING = BigDecimal("0.1")
}
