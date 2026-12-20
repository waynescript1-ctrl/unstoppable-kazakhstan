package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.HSInput
import io.horizontalsystems.designkit.components.InputState
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.modules.zcashmemojournal.formatZec
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_lucian
import io.horizontalsystems.walletkit.ui.compose.components.subhead2_grey

/**
 * The pickup check: the cashier types the order number the buyer names, or pastes the buyer's
 * receipt, and sees whether this phone's book lets the goods be handed over ([CashierPickup]).
 */
@Composable
internal fun PickupCheck(orders: List<OrderState>) {
    var text by rememberSaveable { mutableStateOf("") }
    val result = CashierPickup.check(text, orders)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        body_leah(stringResource(R.string.Zcash_Cashier_Pickup_Title))
        HSInput(
            value = text,
            onValueChange = { text = it },
            hint = stringResource(R.string.Zcash_Cashier_Pickup_Hint),
            state = if (result != null && result !is CashierPickup.Result.HandOver) InputState.Error else InputState.Default,
            description = stringResource(R.string.Zcash_Cashier_Pickup_Description),
            singleLine = true,
        )
        result?.let { PickupResult(it) }
    }
}

@Composable
private fun PickupResult(result: CashierPickup.Result) {
    val text = when (result) {
        CashierPickup.Result.NotAnOrder -> stringResource(R.string.Zcash_Cashier_Pickup_NotAnOrder)
        is CashierPickup.Result.NoOrder -> stringResource(R.string.Zcash_Cashier_Pickup_NoOrder, result.number)
        is CashierPickup.Result.HandOver -> stringResource(R.string.Zcash_Cashier_Pickup_HandOver, result.number)
        is CashierPickup.Result.ReceiptMismatch -> stringResource(R.string.Zcash_Cashier_Pickup_ReceiptMismatch, result.number)
        is CashierPickup.Result.NotMined -> stringResource(R.string.Zcash_Cashier_Pickup_NotMined, result.number)
        is CashierPickup.Result.Underpaid -> stringResource(
            R.string.Zcash_Cashier_Pickup_Underpaid,
            result.number,
            formatZec(result.missingZec),
            formatKzt(result.missingKzt),
        )
        is CashierPickup.Result.NotPaid -> stringResource(R.string.Zcash_Cashier_Pickup_NotPaid, result.number)
        is CashierPickup.Result.CheckByHand -> stringResource(R.string.Zcash_Cashier_Pickup_CheckByHand, result.number)
    }
    val live = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
    if (result is CashierPickup.Result.HandOver) {
        subhead2_grey(text = text, modifier = live)
    } else {
        caption_lucian(text = text, modifier = live)
    }
}
