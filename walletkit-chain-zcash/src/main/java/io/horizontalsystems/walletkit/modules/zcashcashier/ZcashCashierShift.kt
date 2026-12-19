package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSButton
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey

/** Where the invoice rate comes from and how old it is, with a refresh through the wallet's usual price path. */
@Composable
internal fun RateSourceLine(priceTime: Long?, rateLoadedAtMs: Long?, canRefresh: Boolean, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val words = CashierRateSource.Words(
        line = { age, date -> context.getString(R.string.Zcash_Cashier_RateSource, age, date) },
        justNow = stringResource(R.string.Zcash_Cashier_PriceAgeNow),
        minutes = { context.getString(R.string.Zcash_Cashier_PriceAgeMinutes, it) },
        hours = { context.getString(R.string.Zcash_Cashier_PriceAgeHours, it) },
        ahead = stringResource(R.string.Zcash_Cashier_PriceAgeAhead),
        noPrice = stringResource(R.string.Zcash_Cashier_PriceNone),
        noRate = stringResource(R.string.Zcash_Cashier_TengeRateNone),
    )
    // recomposed with every state the screen gets (at least every 15 seconds), so the age moves on
    val text = CashierRateSource.text(priceTime, System.currentTimeMillis() / 1000, rateLoadedAtMs, words)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        caption_grey(text = text, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        HSButton(
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
            title = stringResource(R.string.Button_Refresh),
            enabled = canRefresh,
            onClick = onRefresh,
        )
    }
}
