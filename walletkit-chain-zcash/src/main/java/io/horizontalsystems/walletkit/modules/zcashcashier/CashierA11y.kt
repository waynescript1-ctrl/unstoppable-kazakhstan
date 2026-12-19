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
        /** "Waiting for confirmation": said instead of "Paid" while a payment is not mined. */
        val awaitingConfirmation: String,
        val unconfirmed: String,
        val late: String,
        val paidTwice: String,
        /** "Received 0.05 ZEC" for an amount already formatted. */
        val received: (String) -> String,
        /** "Paid together with other orders: check by hand" */
        val paidTogether: String = "",
        /** "Paid in parts" */
        val paidInParts: String = "",
    )

    /**
     * An order row as one sentence: number, tenge, ZEC, status, then what the cashier must know
     * before handing over the goods: unconfirmed, late, paid twice, and what was received when it
     * differs from the invoice. An order paid by a payment not mined yet is *waiting for
     * confirmation*, never *Paid*.
     */
    fun orderLabel(state: OrderState, kzt: String, zec: String, paid: String, words: Words): String {
        val parts = listOfNotNull(words.order(state.order.number), state.order.item, kzt, zec, statusWord(state, words)) +
            listOfNotNull(
                words.unconfirmed.takeIf { state.payments.isNotEmpty() && !state.confirmed && !state.awaitingConfirmation },
                words.late.takeIf { state.late },
                words.paidTwice.takeIf { state.paidTwice },
                words.paidInParts.takeIf { state.paidInParts && it.isNotEmpty() },
                words.paidTogether.takeIf { state.paidTogether && it.isNotEmpty() },
                words.received(paid).takeIf { state.status == OrderStatus.Underpaid || state.status == OrderStatus.Overpaid },
            )
        return parts.joinToString(", ")
    }

    /** The status as the badge and TalkBack say it. */
    fun statusWord(state: OrderState, words: Words): String =
        if (state.awaitingConfirmation) words.awaitingConfirmation else words.status(state.status)
}
