package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.modules.zcashmemojournal.formatZec
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.caption_lucian

/**
 * The shift reconciliation under the day's figures ([CashierReconcile]): paid orders and payments
 * without an order, as counts and ZEC only. The amounts are masked with the other totals; a paid
 * order whose payment is no longer seen is a red line, shown even then. Nothing on an empty day.
 */
@Composable
internal fun CashierReconcileLine(reconciliation: CashierReconciliation, hidden: Boolean) {
    val r = reconciliation
    if (r.orders == 0 && r.other == 0 && r.missing == 0) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        caption_grey(
            CashierTotals.shown(
                stringResource(R.string.Zcash_Cashier_Reconcile, r.orders, formatZec(r.ordersZec), r.other, formatZec(r.otherZec)),
                hidden,
            ),
        )
        if (r.missing > 0) {
            caption_lucian(
                text = stringResource(R.string.Zcash_Cashier_ReconcileMissing, r.missing),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
    }
}
