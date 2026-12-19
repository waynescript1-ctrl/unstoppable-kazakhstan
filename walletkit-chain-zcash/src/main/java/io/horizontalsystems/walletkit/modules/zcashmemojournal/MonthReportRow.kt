package io.horizontalsystems.walletkit.modules.zcashmemojournal

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.horizontalsystems.designkit.components.ButtonSize
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSIconButton
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.subhead1_leah
import kotlinx.coroutines.launch

/**
 * The monthly report line of the memo journal: the month, arrows to pick another, and a share
 * button that exports that month's report as CSV, the same way as the journal's own export.
 */
@Composable
internal fun MonthReportRow(
    uiState: ZcashMemoJournalUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    monthCsv: suspend () -> Pair<String, String>,
    onExport: (sha256: String) -> Unit,
) {
    val exportTitle = stringResource(R.string.Zcash_MemoJournal_Export)
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    // the app's language, as the rest of the screen, in its own order of month and year
    val locale = LocalConfiguration.current.locales[0]
    val monthPattern = remember(locale) { DateFormat.getBestDateTimePattern(locale, "yMMMM") }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            body_leah(stringResource(R.string.Zcash_MemoJournal_MonthReport), modifier = Modifier.weight(1f))
            HSIconButton(
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                icon = painterResource(R.drawable.arrow_m_left_24),
                contentDescription = stringResource(R.string.Zcash_MemoJournal_PreviousMonth),
                onClick = onPrevious,
            )
            subhead1_leah(MemoJournalMonth.label(uiState.reportMonth, locale, monthPattern))
            HSIconButton(
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                icon = painterResource(R.drawable.arrow_m_right_24),
                contentDescription = stringResource(R.string.Zcash_MemoJournal_NextMonth),
                enabled = uiState.reportCanGoNext,
                onClick = onNext,
            )
            HSIconButton(
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Small,
                icon = painterResource(R.drawable.share_24),
                contentDescription = stringResource(R.string.Zcash_MemoJournal_MonthReportExport),
                onClick = {
                    scope.launch {
                        val (csv, name) = monthCsv()
                        exportCsv(context, view, csv, exportTitle, name)?.let(onExport)
                    }
                },
            )
        }
        caption_grey(stringResource(R.string.Zcash_MemoJournal_MonthReportDescription))
    }
}
