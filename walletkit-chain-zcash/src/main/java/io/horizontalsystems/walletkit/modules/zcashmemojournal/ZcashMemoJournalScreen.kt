package io.horizontalsystems.walletkit.modules.zcashmemojournal

import android.content.Context
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSIconButton
import io.horizontalsystems.designkit.theme.ComposeAppTheme
import io.horizontalsystems.walletkit.core.DebugZcashTestnetBadge
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.core.App
import io.horizontalsystems.walletkit.helpers.DateHelper
import io.horizontalsystems.walletkit.helpers.HudHelper
import io.horizontalsystems.walletkit.modules.nav3.HSNavigation
import io.horizontalsystems.walletkit.ui.compose.Select
import io.horizontalsystems.walletkit.ui.compose.TranslatableString
import io.horizontalsystems.walletkit.ui.compose.WithTranslatableTitle
import io.horizontalsystems.walletkit.ui.compose.components.ButtonSecondaryToggle
import io.horizontalsystems.walletkit.ui.compose.components.HsDivider
import io.horizontalsystems.walletkit.ui.compose.components.ListEmptyView
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.caption_lucian
import io.horizontalsystems.walletkit.ui.compose.components.captionSB_leah
import io.horizontalsystems.walletkit.ui.compose.components.subhead1_leah
import io.horizontalsystems.walletkit.ui.compose.components.subhead2_grey
import io.horizontalsystems.walletkit.ui.compose.components.subhead2_leah
import io.horizontalsystems.walletkit.ui.helpers.TextHelper
import io.horizontalsystems.walletkit.uiv3.components.HSScaffold
import io.horizontalsystems.walletkit.uiv3.components.bottom.BottomSearchBar
import io.horizontalsystems.walletkit.uiv3.components.bottom.BottomSearchBarSpace
import io.horizontalsystems.walletkit.uiv3.components.tabs.TabsSectionButtons
import kotlinx.coroutines.launch
import java.io.IOException
import java.math.BigDecimal
import java.util.Date

@Composable
internal fun ZcashMemoJournalScreen(navigation: HSNavigation, viewModel: ZcashMemoJournalViewModel) {
    val uiState = viewModel.uiState
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val exportTitle = stringResource(R.string.Zcash_MemoJournal_Export)

    HSScaffold(
        title = DebugZcashTestnetBadge.titled(stringResource(R.string.Zcash_MemoJournal_Title)),
        onBack = navigation::removeLastOrNull,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column {
                Totals(uiState)
                HsDivider()
                FilterBar(
                    uiState = uiState,
                    onKindChange = viewModel::onKindChange,
                    onExport = {
                        scope.launch {
                            exportCsv(context, view, viewModel.csv(), exportTitle)?.let(viewModel::onExported)
                        }
                    },
                    exportTitle = exportTitle,
                )
                HsDivider()
                if (JournalLayout.of(uiState).checkSymbolHint) {
                    caption_lucian(
                        text = stringResource(R.string.Zcash_MemoJournal_CheckSymbolMismatch),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                JournalList(uiState, viewModel::onCampaignTap, viewModel::onCampaignClear)
            }
            BottomSearchBar(
                searchQuery = searchQuery,
                isSearchActive = isSearchActive,
                onActiveChange = { isSearchActive = it },
                onSearchQueryChange = {
                    searchQuery = it
                    viewModel.onQueryChange(it)
                }
            )
        }
    }
}

@Composable
private fun JournalList(uiState: ZcashMemoJournalUiState, onCampaignTap: (String) -> Unit, onCampaignClear: () -> Unit) {
    val layout = JournalLayout.of(uiState)
    layout.campaignChip?.let { CampaignChip(it, onCampaignClear) }
    val body = layout.body
    if (body !is JournalLayout.Body.Rows) {
        ListEmptyView(
            text = stringResource(
                if (body == JournalLayout.Body.NothingYet) R.string.Zcash_MemoJournal_Empty else R.string.Search_NotFounded
            ),
            icon = R.drawable.warning_filled_24
        )
        return
    }
    LazyColumn {
        if (body.showsCampaigns) {
            item { CampaignsHeader() }
            items(uiState.campaigns, key = { "campaign:" + it.slug }) {
                CampaignRow(it, selected = it.slug == uiState.campaign, onClick = { onCampaignTap(it.slug) })
            }
            item { HsDivider() }
        }
        items(uiState.rows, key = { it.txId }) { entry ->
            EntryRow(entry, uiState.tipHeight)
            HsDivider()
        }
        item { BottomSearchBarSpace() }
    }
}

@Composable
private fun FilterBar(
    uiState: ZcashMemoJournalUiState,
    onKindChange: (MemoJournalKind) -> Unit,
    onExport: () -> Unit,
    exportTitle: String,
) {
    TabsSectionButtons(
        left = {
            ButtonSecondaryToggle(
                select = Select(KindOption.of(uiState.kind), KindOption.entries),
                onSelect = { onKindChange(it.kind) }
            )
        },
        right = {
            HSIconButton(
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                icon = painterResource(R.drawable.share_24),
                contentDescription = exportTitle,
                enabled = uiState.rows.isNotEmpty(),
                onClick = onExport
            )
        }
    )
}

/** Writes and shares the CSV; returns the SHA-256 of the file, or null when it could not be written. */
private suspend fun exportCsv(context: Context, view: View, csv: String, title: String): String? =
    try {
        val export = MemoJournalCsvShare.write(context, csv)
        context.startActivity(MemoJournalCsvShare.chooser(export, title))
        export.sha256
    } catch (_: IOException) {
        HudHelper.showErrorMessage(view, R.string.Zcash_MemoJournal_ExportFailed)
        null
    }

private enum class KindOption(val kind: MemoJournalKind, @StringRes val titleRes: Int) : WithTranslatableTitle {
    All(MemoJournalKind.All, R.string.Zcash_MemoJournal_FilterAll),
    Donations(MemoJournalKind.Donations, R.string.Zcash_MemoJournal_FilterDonations),
    Votes(MemoJournalKind.Votes, R.string.Zcash_MemoJournal_FilterVotes),
    Spends(MemoJournalKind.Spends, R.string.Zcash_MemoJournal_FilterSpends);

    override val title: TranslatableString
        get() = TranslatableString.ResString(titleRes)

    companion object {
        fun of(kind: MemoJournalKind) = entries.first { it.kind == kind }
    }
}

@Composable
private fun EntryRow(entry: MemoJournalEntry, tipHeight: Long?) {
    val view = LocalView.current
    // Tap or long-press copies the donor code (the transaction id when there is none)
    val copy = {
        TextHelper.copyText(MemoJournal.copyValue(entry))
        HudHelper.showSuccessMessage(view, R.string.Hud_Text_Copied)
        Unit
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = copy, onLongClick = copy)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val line = EntryLine.of(entry, tipHeight)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            subhead1_leah((if (line.incoming) "+" else "-") + formatZec(entry.amount))
            val confirmations = line.confirmations
            subhead2_grey(
                if (confirmations == null) stringResource(R.string.Zcash_MemoJournal_Pending)
                else LocalContext.current.resources.getQuantityString(R.plurals.Zcash_MemoJournal_Confirmations, confirmations, confirmations)
            )
        }
        if (line.showsDate) {
            caption_grey(DateHelper.getFullDate(Date(entry.timestamp * 1000)))
        }
        if (line.showsNoMemo) {
            subhead2_grey(stringResource(R.string.Zcash_MemoJournal_NoMemo))
        }
        entry.memos.forEach { MemoView(it) }
    }
}

@Composable
private fun MemoView(memo: JournalMemo) {
    val line = MemoLine.of(memo) ?: return
    val body = line.vote?.let { stringResource(if (it) R.string.Zcash_MemoJournal_VoteYes else R.string.Zcash_MemoJournal_VoteNo) }
        ?: line.text.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        line.badge?.let { badge ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(ComposeAppTheme.colors.blade)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    captionSB_leah(stringResource(badge.titleRes))
                }
                line.head?.let { subhead2_leah(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        if (body.isNotEmpty()) {
            subhead2_grey(body, maxLines = 6, overflow = TextOverflow.Ellipsis)
        }
        if (line.notCounted) {
            caption_grey(stringResource(R.string.Zcash_MemoJournal_NotCounted))
        }
    }
}

private val MemoBadge.titleRes: Int
    get() = when (this) {
        MemoBadge.Donation -> R.string.Zcash_MemoJournal_Donation
        MemoBadge.Spend -> R.string.Zcash_MemoJournal_Spend
        MemoBadge.Vote -> R.string.Zcash_MemoJournal_Vote
        MemoBadge.Anchor -> R.string.Zcash_MemoJournal_Anchor
    }

internal fun formatZec(value: BigDecimal): String = App.numberFormatter.formatCoinFull(value, "ZEC", 8)
