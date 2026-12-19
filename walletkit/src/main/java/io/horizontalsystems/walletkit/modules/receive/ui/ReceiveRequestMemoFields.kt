package io.horizontalsystems.walletkit.modules.receive.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.theme.ColoredTextStyle
import io.horizontalsystems.designkit.theme.ComposeAppTheme
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import io.horizontalsystems.walletkit.ui.compose.components.body_grey50
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.caption_lucian

/**
 * The memo of a Zcash request: an optional fund campaign, then the memo text. With a campaign the
 * memo is an AQ1 donation with a new donor code, the text its note, and the code is shown so the
 * donor can find the payment in the fund's memo journal.
 */
@Composable
internal fun RequestMemoFields(
    campaign: String,
    onCampaignChange: (String) -> Unit,
    text: String,
    onTextChange: (String) -> Unit,
    donorCode: String,
    memo: String?,
) {
    Column {
        val isDonation = memo != null && Aq1DonationMemo.normalizeCampaign(campaign).isNotEmpty()
        RequestTextField(
            value = campaign,
            hint = stringResource(R.string.Balance_Receive_CampaignHint),
            onValueChange = onCampaignChange,
        )
        when {
            memo == null -> caption_lucian(
                modifier = Modifier.padding(horizontal = 24.dp).announced(),
                text = stringResource(R.string.Balance_Receive_CampaignInvalid),
            )

            isDonation -> caption_grey(
                modifier = Modifier.padding(horizontal = 24.dp),
                text = stringResource(R.string.Balance_Receive_DonorCode, Aq1DonationMemo.displayCode(donorCode)),
            )
        }
        RequestTextField(
            value = text,
            hint = stringResource(if (isDonation) R.string.Balance_Receive_NoteHint else R.string.Send_DialogMemoHint),
            onValueChange = onTextChange,
        )
        val memoBytes = ZcashRequestUri.memoBytes(memo ?: text)
        if (memoBytes > ZcashRequestUri.MAX_MEMO_BYTES) {
            caption_lucian(
                modifier = Modifier.padding(horizontal = 24.dp).announced(),
                text = stringResource(R.string.Balance_Receive_MemoTooLong, ZcashRequestUri.MAX_MEMO_BYTES),
            )
        } else {
            caption_grey(
                modifier = Modifier.padding(horizontal = 24.dp),
                text = stringResource(R.string.Balance_Receive_MemoBytes, memoBytes, ZcashRequestUri.MAX_MEMO_BYTES),
            )
        }
    }
}

/** An error under a field is read out when it appears, without moving TalkBack's focus from the field. */
private fun Modifier.announced() = semantics { liveRegion = LiveRegionMode.Polite }

@Composable
internal fun RequestTextField(value: String, hint: String, onValueChange: (String) -> Unit) {
    BasicTextField(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            // no min height: it would make the dialog taller.
            // Compose still extends its touch target to 48 dp without changing
            // its layout (ViewConfiguration.minimumTouchTargetSize)
            .padding(vertical = 12.dp)
            // the hint disappears once text is typed; TalkBack keeps naming the field by it
            .semantics { contentDescription = hint },
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        textStyle = ColoredTextStyle(
            color = ComposeAppTheme.colors.leah,
            textStyle = ComposeAppTheme.typography.body
        ),
        decorationBox = { innerTextField ->
            if (value.isEmpty()) {
                body_grey50(hint)
            }
            innerTextField()
        },
        cursorBrush = SolidColor(ComposeAppTheme.colors.leah),
    )
}
