package io.horizontalsystems.walletkit.modules.zcashcashier

/**
 * The block line of an order row: how deep a settled order's payment is buried, or how long a
 * waiting invoice still holds its rate. Counted from the chain tip the wallet knows; while the tip
 * is unknown nothing is said (the phone's clock is no measure of blocks).
 */
object CashierBlocks {
    sealed interface Progress {
        /** Settled: the newest payment's block [block] has [confirmations] blocks on and including it. */
        data class Confirmed(val confirmations: Long, val block: Long) : Progress

        /** Waiting: about [blocks] blocks, [minutes] minutes at 75 s a block, before it expires. */
        data class Left(val blocks: Long, val minutes: Long) : Progress
    }

    private const val SECONDS_PER_MINUTE = 60

    /**
     * The progress of [state] at [tipHeight]; null with no tip, for an order neither settled nor
     * waiting, for one without an issue height, or when the tip is below the payment's block (a
     * reorg the wallet has not caught up with). After a reorg below the issue height an invoice
     * never shows more than its [CashierLedger.EXPIRY_BLOCKS] blocks.
     */
    fun progress(state: OrderState, tipHeight: Long?): Progress? {
        val tip = tipHeight ?: return null
        return when {
            state.settled -> confirmed(state, tip)
            state.status == OrderStatus.Waiting -> left(state.order, tip)
            else -> null
        }
    }

    /**
     * How long the open invoice of [state] still holds its rate at [tipHeight], for the line under
     * its QR: the same count as its row ([progress]), and null for anything that is not a waiting
     * invoice with blocks left, or while the tip is unknown.
     */
    // stub: the rule comes with the next commit
    fun holding(state: OrderState, tipHeight: Long?): Progress.Left? = if (tipHeight == 0L) Progress.Left(0, 0) else null

    private fun confirmed(state: OrderState, tip: Long): Progress? {
        val block = state.payments.mapNotNull { it.minedHeight }.maxOrNull() ?: return null
        return if (tip >= block) Progress.Confirmed(tip - block + 1, block) else null
    }

    private fun left(order: ShopOrder, tip: Long): Progress? {
        val expiry = order.expiryHeight ?: return null
        val blocks = (expiry - tip).coerceAtMost(CashierLedger.EXPIRY_BLOCKS)
        return if (blocks > 0) {
            Progress.Left(blocks, (blocks * CashierShiftCheck.BLOCK_SECONDS + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE)
        } else {
            null
        }
    }
}
