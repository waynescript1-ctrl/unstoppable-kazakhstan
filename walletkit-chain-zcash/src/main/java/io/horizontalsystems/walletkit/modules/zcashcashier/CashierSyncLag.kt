package io.horizontalsystems.walletkit.modules.zcashcashier

/**
 * How far the wallet's scan lags behind the network, and whether that is too far to issue an
 * invoice. An invoice holds its rate for [CashierLedger.EXPIRY_BLOCKS] blocks; a wallet that many
 * blocks behind sees a payment only after the invoice it pays has already expired, so the cashier
 * could not tell the customer at the till that it arrived. Fails closed: an unknown height on
 * either side counts as too far behind.
 *
 * [blocksBehind] is null when either height is unknown, and never negative (a wallet that already
 * scanned past the tip it last heard of is not behind).
 */
data class CashierSyncLag(val blocksBehind: Long?, val tooFarBehind: Boolean) {
    companion object {
        /** Behind by this many blocks or more, no invoice: the whole time an invoice holds its rate. */
        const val MAX_BLOCKS_BEHIND = CashierLedger.EXPIRY_BLOCKS

        fun of(walletHeight: Long?, networkTip: Long?): CashierSyncLag {
            val wallet = walletHeight?.takeIf { it > 0 }
            val tip = networkTip?.takeIf { it > 0 }
            if (wallet == null || tip == null) return CashierSyncLag(null, tooFarBehind = true)
            val behind = (tip - wallet).coerceAtLeast(0)
            return CashierSyncLag(behind, tooFarBehind = behind >= MAX_BLOCKS_BEHIND)
        }
    }
}
