package io.horizontalsystems.walletkit.modules.zcashcashier

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSButton
import io.horizontalsystems.designkit.theme.ComposeAppTheme
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.ui.compose.components.HsSwitch
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.subhead2_grey
import java.math.BigDecimal

/** No tip, +5 %, +10 %: chosen before the invoice is issued; the line under it tells the tip and the total. */
@Composable
internal fun TipRow(percent: Int, tipKzt: BigDecimal?, totalKzt: BigDecimal?, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            subhead2_grey(stringResource(R.string.Zcash_Cashier_Tip))
            CashierTip.PERCENTS.forEach { option ->
                HSButton(
                    modifier = Modifier.semantics { selected = option == percent },
                    variant = if (option == percent) ButtonVariant.Primary else ButtonVariant.Secondary,
                    size = ButtonSize.Small,
                    title = if (option == 0) {
                        stringResource(R.string.Zcash_Cashier_TipNone)
                    } else {
                        stringResource(R.string.Zcash_Cashier_TipPercent, option)
                    },
                    onClick = { onChange(option) },
                )
            }
        }
        if (tipKzt != null && totalKzt != null) {
            caption_grey(stringResource(R.string.Zcash_Cashier_TipTotal, formatKzt(tipKzt), formatKzt(totalKzt)))
        }
    }
}

/** "Quiet signal": vibration and a green flash when an order is paid; apart from the voice switch. */
@Composable
internal fun SignalSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            body_leah(stringResource(R.string.Zcash_Cashier_Signal))
            caption_grey(stringResource(R.string.Zcash_Cashier_SignalDescription))
        }
        Spacer(Modifier.width(12.dp))
        HsSwitch(checked = on, onCheckedChange = null)
    }
}

/**
 * Plays the quiet signal for each order in [toSignal], one after the other, over whichever cashier
 * screen is shown (the cashier or the customer display): a short vibration
 * and one green flash over [content] (a single soft flash, never a strobe), then reports it to
 * [onSignal].
 * Nothing else is shown or said: no amount, no order.
 */
@Composable
internal fun SignalFlash(toSignal: List<OrderState>, onSignal: (String) -> Unit, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val flash = remember { Animatable(0f) }
    val done by rememberUpdatedState(onSignal)
    LaunchedEffect(toSignal) {
        toSignal.forEach { state ->
            vibrate(context)
            flash.animateTo(FLASH_ALPHA, tween(FLASH_IN_MS))
            flash.animateTo(0f, tween(FLASH_OUT_MS))
            done(state.order.code)
        }
    }
    Box {
        content()
        if (flash.value > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .alpha(flash.value)
                    .background(ComposeAppTheme.colors.remus)
            )
        }
    }
}

// the app already holds the VIBRATE permission; a phone without a vibrator only flashes
private fun vibrate(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }
    if (vibrator?.hasVibrator() == true) vibrator.vibrate(VibrationEffect.createWaveform(VIBRATION, -1))
}

private val VIBRATION = longArrayOf(0, 180, 120, 180)
private const val FLASH_ALPHA = 0.45f
private const val FLASH_IN_MS = 150
private const val FLASH_OUT_MS = 550
