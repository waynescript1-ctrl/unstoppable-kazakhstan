package io.horizontalsystems.walletkit.modules.zcashcashier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSButton
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.modules.zcashcashier.CashierShiftCheck.Item
import io.horizontalsystems.walletkit.modules.zcashcashier.CashierShiftCheck.Mark
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.caption_jacob
import io.horizontalsystems.walletkit.ui.compose.components.caption_lucian
import io.horizontalsystems.walletkit.ui.compose.components.caption_remus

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
    val nowMs = System.currentTimeMillis()
    val text = CashierRateSource.text(priceTime, nowMs / 1000, rateLoadedAtMs, words)
    // a National Bank rate more than a day old: its day, in red, under the sources
    val staleDay = CashierRateAge.of(rateLoadedAtMs, nowMs)
    Column(modifier = Modifier.fillMaxWidth()) {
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
        if (staleDay != null) {
            caption_lucian(text = stringResource(R.string.Zcash_Cashier_RateFrom, staleDay))
        }
    }
}

/**
 * How the day's paid orders were paid, under the paid count: by one payment and in parts in grey,
 * then those paid together with other orders in yellow, as their split has to be checked by hand.
 * Masked like the totals while they are hidden.
 */
@Composable
internal fun PaymentMixLines(mix: CashierPaymentMix, hidden: Boolean) {
    if (!CashierMixLine.shown(mix)) return
    val one = stringResource(R.string.Zcash_Cashier_MixOne, mix.onePayment)
    val parts = stringResource(R.string.Zcash_Cashier_MixParts, mix.inParts)
    val together = stringResource(R.string.Zcash_Cashier_MixTogether, mix.together)
    Column {
        caption_grey(CashierTotals.shown("$one · $parts", hidden))
        if (mix.together > 0) caption_jacob(CashierTotals.shown(together, hidden))
    }
}

/** The shift checklist: one line per check, green, red or grey, each with its own words and a sign. */
@Composable
internal fun ShiftCheck(uiState: ZcashCashierUiState, voiceState: SpeakerState?) {
    val now = System.currentTimeMillis() / 1000
    // a wallet that says it is synced but lags too far to issue is not synced here either
    val synced = CashierShiftCheck.synced(uiState.synced, uiState.syncLag)
    val clockOff = CashierShiftCheck.clockOff(now, uiState.newestBlock, uiState.tipHeight, synced)
    val rows = CashierShiftCheck.rows(
        CashierShiftCheck.Input(
            now = now,
            newestBlock = uiState.newestBlock,
            tipHeight = uiState.tipHeight,
            clockAhead = uiState.clockAhead,
            tengeRateUsable = uiState.tengeRateUsable,
            priceTime = uiState.priceTime,
            voice = if (uiState.announce) voiceState else null,
            synced = synced,
        )
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        body_leah(stringResource(R.string.Zcash_Cashier_Shift_Title), modifier = Modifier.semantics { heading() })
        rows.forEach { row ->
            val text = stringResource(rowText(row))
            when (row.mark) {
                Mark.Ok -> caption_remus("✓ $text")
                Mark.Bad -> caption_lucian("✕ $text")
                Mark.Unknown -> caption_grey("• $text")
            }
        }
        if (clockOff) {
            caption_lucian(
                text = stringResource(R.string.Zcash_Cashier_ClockOff),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

// a check with no grey state (the rate, the price, the sync) is red while not known
private fun rowText(row: CashierShiftCheck.Row): Int =
    ROW_TEXT[row.item to row.mark] ?: ROW_TEXT.getValue(row.item to Mark.Bad)

private val ROW_TEXT = mapOf(
    (Item.Clock to Mark.Ok) to R.string.Zcash_Cashier_Shift_ClockOk,
    (Item.Clock to Mark.Bad) to R.string.Zcash_Cashier_Shift_ClockBad,
    (Item.Clock to Mark.Unknown) to R.string.Zcash_Cashier_Shift_ClockUnknown,
    (Item.TengeRate to Mark.Ok) to R.string.Zcash_Cashier_Shift_TengeRateOk,
    (Item.TengeRate to Mark.Bad) to R.string.Zcash_Cashier_Shift_TengeRateBad,
    (Item.Price to Mark.Ok) to R.string.Zcash_Cashier_Shift_PriceOk,
    (Item.Price to Mark.Bad) to R.string.Zcash_Cashier_Shift_PriceBad,
    (Item.Voice to Mark.Ok) to R.string.Zcash_Cashier_Shift_VoiceOk,
    (Item.Voice to Mark.Bad) to R.string.Zcash_Cashier_Shift_VoiceBad,
    (Item.Voice to Mark.Unknown) to R.string.Zcash_Cashier_Shift_VoiceUnknown,
    (Item.Synced to Mark.Ok) to R.string.Zcash_Cashier_Shift_SyncedOk,
    (Item.Synced to Mark.Bad) to R.string.Zcash_Cashier_Shift_SyncedBad,
)
