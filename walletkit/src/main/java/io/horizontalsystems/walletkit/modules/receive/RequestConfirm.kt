package io.horizontalsystems.walletkit.modules.receive

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri

/**
 * The Confirm button of the Set Amount dialog. It is [enabled] only when the request can be
 * built, and a refused request looks refused: the label is grey instead of orange.
 */
data class RequestConfirm(val enabled: Boolean) {
    val grey: Boolean get() = !enabled

    companion object {
        /**
         * The dialog's state: [showMemoAndLabel] for a Zcash request, whose [memo] (null for a
         * campaign slug that is not valid) must fit, and whose amount, [maxDecimals] being set,
         * cannot pass the supply cap.
         */
        fun of(showMemoAndLabel: Boolean, memo: String?, maxDecimals: Int?, amountText: String): RequestConfirm {
            val memoOk = !showMemoAndLabel ||
                (memo != null && ZcashRequestUri.memoBytes(memo) <= ZcashRequestUri.MAX_MEMO_BYTES)
            return RequestConfirm(memoOk && (maxDecimals == null || ZcashRequestUri.isRequestAmountText(amountText)))
        }
    }
}
