package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal

/**
 * What the screen turned to the customer shows: the current order alone, its tenge amount large,
 * the ZEC below, the order number and the payment QR; then *Paid* once it settled. Nothing else of
 * the wallet: no balance, no history, no other order, no day's total, no shop address in text.
 * Decided apart from Compose so what it carries is tested on the JVM.
 */
object CashierCustomerDisplay {
    /** The display's words come in Kazakh, then Russian, whatever the app's language: the buyer may read either. */
    val LANGUAGES = listOf("kk", "ru")

    /** A line as [say] puts it in each of [LANGUAGES], in that order; said once when both read the same. */
    fun lines(say: (String) -> String): List<String> = LANGUAGES.map(say).distinct()

    data class Display(
        val number: Int,
        val item: String?,
        val amountKzt: BigDecimal,
        val amountZec: BigDecimal,
        /** The verified invoice link for the QR, only while the order waits for its payment. */
        val uri: String?,
        val paid: Boolean,
    )

    /**
     * The display for [current] with its verified link [uri]: while it waits, with the QR; once
     * settled, *Paid* without a QR. Null in every other case (no order, no verified link, expired,
     * underpaid, a payment not mined yet, paid together with other orders by a payment whose split
     * is not known): the cashier's own screen is then the place to look.
     */
    fun of(current: OrderState?, uri: String?): Display? {
        val order = current?.order ?: return null
        val waiting = current.status == OrderStatus.Waiting && uri != null
        // paid together with other orders, split unknown: a guess the cashier checks by hand first
        val paid = CashierAnnouncer.announceable(current)
        return if (waiting || paid) {
            Display(order.number, order.item, order.amountKzt, order.amountZec, uri.takeIf { waiting }, paid)
        } else {
            null
        }
    }
}
