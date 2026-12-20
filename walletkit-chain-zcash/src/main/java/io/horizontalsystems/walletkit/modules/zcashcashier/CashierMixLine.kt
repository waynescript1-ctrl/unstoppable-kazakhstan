package io.horizontalsystems.walletkit.modules.zcashcashier

/**
 * How the day's paid orders were paid ([CashierPaymentMix]), as the shift screen and the shift QR
 * show it. Orders paid together with others by one transaction are the ones to check by hand:
 * how that transaction splits among them is not known.
 */
object CashierMixLine {
    /** Whether the shift screen shows the line: once an order of the day is paid. */
    fun shown(mix: CashierPaymentMix): Boolean = mix.total > 0

    /**
     * The shift QR's `paid_by:` line, or null when every paid order came in one payment of its
     * own: then `paid:` already says it all, and the QR stays as it was.
     */
    fun qr(mix: CashierPaymentMix): String? =
        if (mix.inParts == 0 && mix.together == 0) null else "paid_by: one ${mix.onePayment}, parts ${mix.inParts}, together ${mix.together}"
}
