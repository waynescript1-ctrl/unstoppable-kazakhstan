package io.horizontalsystems.walletkit.modules.zcashcashier

/**
 * "Hide totals": the day's totals (orders paid, tenge, ZEC) and the shift report's QR are masked
 * on the cashier screen while a customer may look at it. Shown by default; the choice is kept per
 * shop ([CashierVoiceSettings.isTotalsHidden]) and forgotten with the wallet. Only the screen is
 * masked: the Z-report file and its hash are as before.
 */
object CashierTotals {
    const val MASK = "•••"

    /** [text] as the day's summary shows it: [MASK] while the totals are hidden. */
    fun shown(text: String, hidden: Boolean): String = if (hidden) MASK else text
}
