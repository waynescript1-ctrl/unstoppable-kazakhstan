package io.horizontalsystems.walletkit.modules.zcashmemojournal

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.theme.ComposeAppTheme
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.helpers.HudHelper
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.subhead1_leah
import io.horizontalsystems.walletkit.ui.compose.components.subhead2_leah
import io.horizontalsystems.walletkit.ui.helpers.TextHelper
import java.math.BigDecimal

// The journal header: totals of the visible rows, the hash of the last export, the campaign rows

@Composable
internal fun Totals(uiState: ZcashMemoJournalUiState) {
    val totals = uiState.totals
    val layout = JournalLayout.of(uiState)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ComposeAppTheme.colors.lawrence)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TotalsLine(R.string.Zcash_MemoJournal_Transactions, totals.count, R.string.Zcash_MemoJournal_Total, totals.sum)
        // Outgoing rows appear once the fund has spent: the line stays away until then
        if (layout.showsSentTotals) {
            TotalsLine(R.string.Zcash_MemoJournal_OutgoingTransactions, totals.sentCount, R.string.Zcash_MemoJournal_TotalSent, totals.sentSum)
        }
        layout.exportHash?.let { ExportHashLine(it, stringResource(R.string.Zcash_MemoJournal_ExportHash)) }
    }
}

/** The hash of an export under [title]: tap copies all 64 hex digits for an auditor to compare. */
@Composable
internal fun ExportHashLine(sha256: String, title: String) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // no min height: it would grow the header.
            // Compose still extends its touch target to 48 dp without changing
            // its layout (ViewConfiguration.minimumTouchTargetSize)
            .clickable(onClickLabel = stringResource(R.string.Button_Copy), role = Role.Button) {
                TextHelper.copyText(sha256)
                HudHelper.showSuccessMessage(view, R.string.Hud_Text_Copied)
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            caption_grey(title)
            subhead1_leah(MemoJournalExport.shortHash(sha256))
        }
        Icon(
            modifier = Modifier.size(20.dp),
            painter = painterResource(R.drawable.copy_24),
            // the row announces the copy action; the icon would repeat it
            contentDescription = null,
            tint = ComposeAppTheme.colors.grey,
        )
    }
}

@Composable
private fun TotalsLine(@StringRes countTitle: Int, count: Int, @StringRes sumTitle: Int, sum: BigDecimal) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        // each title is read with its value: "Transactions, 4", "Total, 1.25 ZEC"
        Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
            caption_grey(stringResource(countTitle))
            subhead1_leah(count.toString())
        }
        Column(modifier = Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.End) {
            caption_grey(stringResource(sumTitle))
            subhead1_leah(formatZec(sum))
        }
    }
}

@Composable
internal fun CampaignsHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(ComposeAppTheme.colors.lawrence)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
    ) {
        caption_grey(stringResource(R.string.Zcash_MemoJournal_ByCampaign))
    }
}

@Composable
internal fun CampaignRow(campaign: CampaignTotals, selected: Boolean, onClick: () -> Unit) {
    val action = stringResource(
        when (JournalA11y.campaignAction(selected)) {
            JournalA11y.CampaignAction.ShowOnly -> R.string.Zcash_MemoJournal_ShowCampaign
            JournalA11y.CampaignAction.ShowAll -> R.string.Zcash_MemoJournal_ShowAllCampaigns
        }
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // no min height: it would make every campaign row taller.
            // Compose still extends its touch target to 48 dp without changing
            // its layout (ViewConfiguration.minimumTouchTargetSize)
            .background(if (selected) ComposeAppTheme.colors.blade else ComposeAppTheme.colors.lawrence)
            // one TalkBack stop: slug, count and sums, "selected" while the journal is narrowed to it
            .clickable(onClickLabel = action, role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            subhead2_leah(campaign.slug, maxLines = 1, overflow = TextOverflow.Ellipsis)
            caption_grey(
                LocalContext.current.resources.getQuantityString(
                    R.plurals.Zcash_MemoJournal_CampaignCount, campaign.count, campaign.count
                )
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            campaign.amounts().forEachIndexed { index, amount ->
                val text = when (amount) {
                    is CampaignAmount.Received -> formatZec(amount.value)
                    is CampaignAmount.Spent -> stringResource(R.string.Zcash_MemoJournal_CampaignSpent, formatZec(amount.value))
                }
                if (index == 0) subhead2_leah(text) else caption_grey(text)
            }
        }
    }
}

/** The campaign the journal is narrowed to; the cross clears it. */
@Composable
internal fun CampaignChip(slug: String, onClear: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                // no minimumInteractiveComponentSize: it would make the chip's row taller.
                // Compose still extends its touch target to 48 dp without changing
                // its layout (ViewConfiguration.minimumTouchTargetSize)
                .clip(RoundedCornerShape(16.dp))
                .background(ComposeAppTheme.colors.blade)
                .clickable(
                    onClickLabel = stringResource(R.string.Zcash_MemoJournal_ClearCampaign),
                    role = Role.Button,
                    onClick = onClear,
                )
                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            subhead2_leah(
                stringResource(R.string.Zcash_MemoJournal_CampaignFilter, slug),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                modifier = Modifier.size(16.dp),
                painter = painterResource(R.drawable.close_24),
                // the chip announces "Clear campaign filter"; the icon would repeat it
                contentDescription = null,
                tint = ComposeAppTheme.colors.grey,
            )
        }
    }
}
