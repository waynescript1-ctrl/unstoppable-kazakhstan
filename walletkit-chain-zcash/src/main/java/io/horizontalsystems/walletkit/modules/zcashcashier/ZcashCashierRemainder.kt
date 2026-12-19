package io.horizontalsystems.walletkit.modules.zcashcashier

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSButton
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.modules.zcashmemojournal.formatZec
import io.horizontalsystems.walletkit.ui.compose.components.caption_lucian
import java.util.Locale

/**
 * What an Underpaid order still misses, and on request the QR of a link for exactly that, with
 * the order's own memo: the second payment is added to the first. Nothing when nothing is missing
 * or the link did not read back as that remainder.
 */
@Composable
internal fun RemainderNote(state: OrderState, remainderUri: String?) {
    val missing = CashierRemainder.missing(state) ?: return
    var qrShown by rememberSaveable(state.order.number) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        caption_lucian(stringResource(R.string.Zcash_Cashier_ShortBy, formatZec(missing), formatKzt(CashierRemainder.missingKzt(state) ?: return@Column)))
        if (remainderUri == null) return@Column
        HSButton(
            variant = ButtonVariant.Secondary,
            size = ButtonSize.Small,
            title = stringResource(if (qrShown) R.string.Zcash_Cashier_Receipt_HideQr else R.string.Zcash_Cashier_RemainderQr),
            onClick = { qrShown = !qrShown },
        )
        if (qrShown) {
            KeepScreenOn()
            InvoiceQr(remainderUri, stringResource(R.string.Zcash_Cashier_RemainderQrDescription, state.order.number))
            LinkButtons(remainderUri)
        }
    }
}

/**
 * Keeps the screen on while it is in the composition: an invoice QR or the customer display must
 * not go dark while the buyer scans. A window flag through the view, no permission; the screens
 * that use it are never shown together, so one turning it off does not cut another short.
 */
@Composable
internal fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

/** The string [id] in Kazakh, then in Russian ([CashierCustomerDisplay.LANGUAGES]), whatever the app's language. */
@Composable
internal fun bilingual(@StringRes id: Int, vararg args: Any): List<String> {
    val context = LocalContext.current
    val localized = remember(context) { CashierCustomerDisplay.LANGUAGES.associateWith { localized(context, it) } }
    return CashierCustomerDisplay.lines { tag -> localized.getValue(tag).getString(id, *args) }
}

private fun localized(context: Context, tag: String): Context =
    context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) })
