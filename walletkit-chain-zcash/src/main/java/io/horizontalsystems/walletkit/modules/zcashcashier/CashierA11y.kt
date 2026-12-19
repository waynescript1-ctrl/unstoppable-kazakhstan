package io.horizontalsystems.walletkit.modules.zcashcashier

/**
 * What TalkBack reads on the cashier screen, decided apart from Compose so it is tested on the
 * JVM, as the memo journal does it. The words come from the screen's string resources.
 */
object CashierA11y {
    class Words(
        /** "Order 42" */
        val order: (Int) -> String,
        val status: (OrderStatus) -> String,
        val unconfirmed: String,
        val late: String,
        val paidTwice: String,
        /** "Received 0.05 ZEC" for an amount already formatted. */
        val received: (String) -> String,
    )

    /**
     * An order row as one sentence: number, tenge, ZEC, status, then what the cashier must know
     * before handing over the goods: unconfirmed, late, paid twice, and what was received when it
     * differs from the invoice.
     */
    fun orderLabel(state: OrderState, kzt: String, zec: String, paid: String, words: Words): String {
        val parts = listOf(words.order(state.order.number), kzt, zec, words.status(state.status)) +
            listOfNotNull(
                words.unconfirmed.takeIf { state.payments.isNotEmpty() && !state.confirmed },
                words.late.takeIf { state.late },
                words.paidTwice.takeIf { state.paidTwice },
                words.received(paid).takeIf { state.status == OrderStatus.Underpaid || state.status == OrderStatus.Overpaid },
            )
        return parts.joinToString(", ")
    }
}
