package io.horizontalsystems.walletkit.modules.zcashclaim

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.horizontalsystems.designkit.components.ButtonVariant
import io.horizontalsystems.designkit.components.HSButton
import io.horizontalsystems.designkit.components.HSInput
import io.horizontalsystems.designkit.components.InputState
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.core.App
import io.horizontalsystems.walletkit.core.DebugZcashTestnetBadge
import io.horizontalsystems.walletkit.core.adapters.zcash.ZcashAdapter
import io.horizontalsystems.walletkit.entities.Wallet
import io.horizontalsystems.walletkit.modules.nav3.HSNavigation
import io.horizontalsystems.walletkit.modules.nav3.HSPage
import io.horizontalsystems.walletkit.modules.send.v2.SendRecipientPage
import io.horizontalsystems.walletkit.modules.zcashcashier.InvoiceQr
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.caption_lucian
import io.horizontalsystems.walletkit.uiv3.components.HSScaffold
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** "Gift link": an amount and a message become a link and its QR, then the sender funds it. */
@Serializable
data class ZcashGiftCreatePage(val input: Input) : HSPage(screenshotEnabled = false) {

    @Composable
    override fun GetContent(navigation: HSNavigation) {
        val context = LocalContext.current.applicationContext
        val viewModel = viewModel<GiftCreateViewModel>(factory = GiftCreateViewModel.Factory(input.wallet, context))
        val state by viewModel.state.collectAsState()
        GiftCreateScreen(
            state = state,
            onBack = navigation::removeLastOrNull,
            onAmount = viewModel::onAmount,
            onMessage = viewModel::onMessage,
            onCreate = viewModel::onCreate,
            onShare = { link ->
                shareLink(context, link.uri)
                viewModel.onShared()
            },
            onFund = {
                val link = state.link ?: return@GiftCreateScreen
                val address = state.address ?: return@GiftCreateScreen
                navigation.slideFromRight(SendRecipientPage(input.wallet, address, link.fundedAmount, link.desc))
            },
        )
    }

    @Serializable
    data class Input(val wallet: Wallet)
}

data class GiftCreateState(
    val form: GiftForm = GiftForm(),
    val link: ClaimLink? = null,
    val address: String? = null,
    val shared: Boolean = false,
    val failed: String? = null,
) {
    /** Funding is offered only once the link has left the phone: it is kept nowhere else. */
    val canFund: Boolean get() = link != null && address != null && shared
}

class GiftCreateViewModel(private val wallet: Wallet, private val giftWallet: ZcashGiftWallet) : ViewModel() {
    private val _state = MutableStateFlow(GiftCreateState(GiftForm(spendable = spendable())))
    val state: StateFlow<GiftCreateState> = _state

    private fun spendable() = App.adapterManager.getAdapterForWallet<ZcashAdapter>(wallet)?.balanceData?.available

    fun onAmount(text: String) = _state.update { it.copy(form = it.form.copy(amountText = text, spendable = spendable())) }

    fun onMessage(text: String) = _state.update { it.copy(form = it.form.copy(messageText = text)) }

    fun onCreate() {
        val link = _state.value.form.create(GiftNetwork.current()) ?: return
        _state.update { it.copy(link = link, address = null, shared = false, failed = null) }
        viewModelScope.launch {
            val address = runCatching { giftWallet.address(link.key) }
            _state.update { s ->
                if (s.link !== link) s else s.copy(address = address.getOrNull(), failed = address.exceptionOrNull()?.message)
            }
        }
    }

    fun onShared() = _state.update { it.copy(shared = true) }

    class Factory(private val wallet: Wallet, private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            GiftCreateViewModel(wallet, GiftNetwork.giftWallet(context)) as T
    }
}

@Composable
private fun GiftCreateScreen(
    state: GiftCreateState,
    onBack: () -> Unit,
    onAmount: (String) -> Unit,
    onMessage: (String) -> Unit,
    onCreate: () -> Unit,
    onShare: (ClaimLink) -> Unit,
    onFund: () -> Unit,
) {
    HSScaffold(title = DebugZcashTestnetBadge.titled(stringResource(R.string.Zcash_Gift_Title)), onBack = onBack) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val form = state.form
            HSInput(
                value = form.amountText,
                onValueChange = onAmount,
                hint = stringResource(R.string.Zcash_Gift_AmountHint),
                state = if (form.amountError != null) InputState.Error else InputState.Default,
                description = when (form.amountError) {
                    null -> null
                    GiftAmountError.MoreThanBalance -> stringResource(R.string.Zcash_Gift_ErrorBalance)
                    else -> stringResource(R.string.Zcash_Gift_ErrorAmount)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            HSInput(
                value = form.messageText,
                onValueChange = onMessage,
                hint = stringResource(R.string.Zcash_Gift_MessageHint),
                state = if (form.messageError != null) InputState.Error else InputState.Default,
                description = form.messageError?.let { stringResource(R.string.Zcash_Gift_ErrorMessage) },
            )
            HSButton(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.Zcash_Gift_Create),
                enabled = form.canCreate,
                onClick = onCreate,
            )
            state.link?.let { link -> CreatedLink(state, link, onShare, onFund) }
        }
    }
}

@Composable
private fun CreatedLink(state: GiftCreateState, link: ClaimLink, onShare: (ClaimLink) -> Unit, onFund: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        InvoiceQr(link.uri, stringResource(R.string.Zcash_Gift_QrDescription))
        // the screen shows the link without its key; the QR and the share sheet carry the whole link
        caption_grey(text = link.redacted)
        body_leah(text = stringResource(R.string.Zcash_Gift_Holds, link.fundedAmount.stripTrailingZeros().toPlainString()))
        caption_lucian(text = stringResource(R.string.Zcash_Gift_Warning))
        state.failed?.let { caption_lucian(text = stringResource(R.string.Zcash_GiftClaim_Failed, it)) }
        HSButton(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.Zcash_Gift_Share),
            variant = ButtonVariant.Secondary,
            onClick = { onShare(link) },
        )
        HSButton(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.Zcash_Gift_Fund),
            enabled = state.canFund,
            onClick = onFund,
        )
        if (!state.shared) caption_grey(text = stringResource(R.string.Zcash_Gift_ShareFirst))
    }
}

// ZIP 324 asks for the platform's share sheet rather than the clipboard
private fun shareLink(context: Context, uri: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, uri)
    }
    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
