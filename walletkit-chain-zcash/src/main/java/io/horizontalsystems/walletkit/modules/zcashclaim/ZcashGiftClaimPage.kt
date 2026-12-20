package io.horizontalsystems.walletkit.modules.zcashclaim

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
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
import io.horizontalsystems.walletkit.ui.compose.components.body_leah
import io.horizontalsystems.walletkit.ui.compose.components.caption_grey
import io.horizontalsystems.walletkit.ui.compose.components.caption_lucian
import io.horizontalsystems.walletkit.ui.compose.components.headline2_leah
import io.horizontalsystems.walletkit.uiv3.components.HSScaffold
import io.horizontalsystems.walletkit.chain.zcash.ZnsResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/**
 * "Open a gift link": a pasted link, or the one a deep link brought ([GiftLinkInbox]), is read,
 * its wallet scanned, and what it holds moved to this wallet's own shielded address. The page's
 * saved state holds no link: a link carries the key that spends it.
 */
@Serializable
data class ZcashGiftClaimPage(val input: Input) : HSPage(screenshotEnabled = false) {

    @Composable
    override fun GetContent(navigation: HSNavigation) {
        val context = LocalContext.current.applicationContext
        val viewModel = viewModel<GiftClaimViewModel>(factory = GiftClaimViewModel.Factory(input.wallet, context))
        val state by viewModel.state.collectAsState()
        GiftClaimScreen(
            state = state,
            onBack = navigation::removeLastOrNull,
            onText = viewModel::onText,
            onCheck = viewModel::onCheck,
            onClaim = viewModel::onClaim,
            onDestination = viewModel::onDestination,
        )
    }

    /** [wallet]: the spending Zcash wallet that receives the gift; null when the account has none. */
    @Serializable
    data class Input(val wallet: Wallet?)
}

data class GiftClaimState(
    val text: String = "",
    val step: GiftClaimStep = GiftClaimStep.NoLink,
    val hasWallet: Boolean = true,
    /** The optional "Send to" field: empty for this wallet, else a Zcash name or a shielded address. */
    val destination: String = "",
    val destinationError: GiftDestinationError? = null,
) {
    /** The link's funds can be taken now, so the screen asks where to. */
    val readyToTake: Boolean
        get() = step is GiftClaimStep.Ready || (step is GiftClaimStep.OtherWallet && step.phase is OtherWalletPhase.Ready)

    /** A typed destination needs no wallet of this account; a refused one blocks the claim. */
    val canClaim: Boolean get() = (hasWallet || destination.isNotBlank()) && destinationError == null
}

class GiftClaimViewModel(
    private val wallet: Wallet?,
    private val giftWallet: ZcashGiftWallet,
    private val claimed: ClaimedLinksStore,
    private val otherWallets: OtherWalletRedeemer,
    private val recipients: GiftRecipients,
) : ViewModel() {
    private val _state = MutableStateFlow(GiftClaimState(hasWallet = wallet != null))
    val state: StateFlow<GiftClaimState> = _state

    private var claimJob: Job? = null

    init {
        GiftLinkInbox.take()?.let(::onText)
    }

    fun onText(text: String) {
        _state.update { it.copy(text = text, step = GiftClaimFlow.open(text, GiftNetwork.current(), claimed.load())) }
    }

    fun onDestination(text: String) {
        _state.update { it.copy(destination = text, destinationError = GiftDestinations.error(text, GiftNetwork.isTestnet())) }
    }

    fun onCheck() {
        (_state.value.step as? GiftClaimStep.OtherWallet)?.let { checkOther(it.link); return }
        val link = checkableLinkOf(_state.value.step) ?: return
        _state.update { it.copy(step = GiftClaimStep.Checking(link, null)) }
        viewModelScope.launch {
            val scan = runCatching { giftWallet.spendable(link.key) { p -> progress(link, p) } }
            scan.exceptionOrNull()?.let { if (it is CancellationException) throw it }
            val step = scan.fold({ GiftClaimFlow.scanned(link, it) }, { GiftClaimStep.Failed(link, it.message) })
            _state.update { it.copy(step = GiftClaimFlow.afterScan(it.step, link, step)) }
        }
    }

    fun onClaim() {
        // a second tap while a Zcash name is resolved must not send the claim twice
        if (claimJob?.isActive == true) return
        claimJob = when (val step = _state.value.step) {
            is GiftClaimStep.OtherWallet -> if (step.phase is OtherWalletPhase.Ready) {
                viewModelScope.launch { claimOther(step.link) }
            } else {
                null
            }
            is GiftClaimStep.Ready -> viewModelScope.launch { claimOwn(step) }
            else -> null
        }
    }

    /** The address the claim goes to, or null with the reason shown: no wallet, or a name that leads nowhere. */
    private suspend fun recipient(noWallet: GiftClaimStep): String? =
        when (val found = recipients.find(_state.value.destination, GiftNetwork.isTestnet())) {
            is GiftRecipients.Found.To -> found.address
            GiftRecipients.Found.NoWallet -> null.also { _state.update { it.copy(step = noWallet, hasWallet = false) } }
            GiftRecipients.Found.NameNotFound ->
                null.also { _state.update { it.copy(destinationError = GiftDestinationError.NameNotFound) } }
            GiftRecipients.Found.Refused -> null
        }

    private suspend fun claimOwn(ready: GiftClaimStep.Ready) {
        val link = ready.link
        val recipient = recipient(GiftClaimStep.Failed(link, null)) ?: return
        _state.update { it.copy(step = GiftClaimStep.Claiming(link)) }
        val sweep = runCatching { giftWallet.sweep(link.key, recipient) { } }
        val error = sweep.exceptionOrNull()
        if (error is CancellationException) throw error
        // an unanswered claim may still be mined: the link is marked taken so it is not sent twice
        val txid = sweep.getOrNull() ?: (error as? GiftClaimUnanswered)?.txid
        if (txid != null) claimed.add(link)
        val step = if (txid != null) GiftClaimStep.Claimed(link, txid) else GiftClaimStep.Failed(link, error?.message)
        _state.update { it.copy(step = step) }
    }

    private fun checkOther(link: OtherWalletLink) {
        setOther(link, OtherWalletPhase.Checking)
        viewModelScope.launch {
            val check = runCatching { otherWallets.check(link) }
            check.exceptionOrNull()?.let { if (it is CancellationException) throw it }
            setOther(link, check.getOrElse { OtherWalletPhase.Failed(it.message) })
        }
    }

    private suspend fun claimOther(link: OtherWalletLink) {
        val recipient = recipient(GiftClaimStep.OtherWallet(link, OtherWalletPhase.Failed(null))) ?: return
        setOther(link, OtherWalletPhase.Claiming)
        val sweep = runCatching { otherWallets.redeem(link, recipient) }
        sweep.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        setOther(link, sweep.fold({ OtherWalletPhase.Claimed(it) }, { OtherWalletPhase.Failed(it.message) }))
    }

    private fun setOther(link: OtherWalletLink, phase: OtherWalletPhase) {
        _state.update { it.copy(step = GiftClaimFlow.afterOther(it.step, link, phase)) }
    }

    override fun onCleared() {
        // the SDK's redeemer closes its wallet on its own scope; the screen's scope is gone by now
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { otherWallets.close() }
    }

    private fun progress(link: ClaimLink, percent: Int) {
        _state.update { it.copy(step = GiftClaimFlow.afterProgress(it.step, link, percent)) }
    }


    class Factory(private val wallet: Wallet?, private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            GiftClaimViewModel(
                wallet,
                GiftNetwork.giftWallet(context),
                ClaimedLinksStore(context),
                GiftNetwork.otherWalletRedeemer(context),
                GiftRecipients(wallet, ZnsResolver()),
            ) as T
    }
}

@Composable
private fun GiftClaimScreen(
    state: GiftClaimState,
    onBack: () -> Unit,
    onText: (String) -> Unit,
    onCheck: () -> Unit,
    onClaim: () -> Unit,
    onDestination: (String) -> Unit,
) {
    HSScaffold(title = DebugZcashTestnetBadge.titled(stringResource(R.string.Zcash_GiftClaim_Title)), onBack = onBack) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val step = state.step
            HSInput(
                // the key is never shown: once a link is read, the field shows it redacted
                value = linkOf(step)?.redacted ?: (step as? GiftClaimStep.OtherWallet)?.link?.redacted ?: state.text,
                onValueChange = onText,
                hint = stringResource(R.string.Zcash_GiftClaim_PasteHint),
                state = if (step is GiftClaimStep.NotALink) InputState.Error else InputState.Default,
                description = when (step) {
                    GiftClaimStep.NotALink -> stringResource(R.string.Zcash_GiftClaim_NotALink)
                    is GiftClaimStep.OtherNetwork -> stringResource(R.string.Zcash_GiftClaim_OtherNetwork)
                    else -> null
                },
                singleLine = true,
            )
            linkOf(step)?.let { link ->
                headline2_leah(text = stringResource(R.string.Zcash_GiftClaim_Amount, link.amount.stripTrailingZeros().toPlainString()))
                link.desc?.let { caption_grey(text = stringResource(R.string.Zcash_GiftClaim_Message, it)) }
            }
            if (!state.hasWallet) caption_lucian(text = stringResource(R.string.Zcash_GiftClaim_NoWallet))
            if (state.readyToTake) DestinationInput(state, onDestination)
            StepBody(step, state.canClaim, onCheck, onClaim)
        }
    }
}

@Composable
private fun StepBody(step: GiftClaimStep, hasWallet: Boolean, onCheck: () -> Unit, onClaim: () -> Unit) {
    when (step) {
        is GiftClaimStep.AlreadyClaimed -> body_leah(text = stringResource(R.string.Zcash_GiftClaim_AlreadyClaimed))
        is GiftClaimStep.Opened -> CheckButton(onCheck)
        is GiftClaimStep.Checking -> body_leah(text = stringResource(R.string.Zcash_GiftClaim_Checking, step.percent ?: 0))
        is GiftClaimStep.Empty -> {
            body_leah(text = stringResource(R.string.Zcash_GiftClaim_Empty))
            CheckButton(onCheck)
        }
        is GiftClaimStep.Ready -> {
            body_leah(text = stringResource(R.string.Zcash_GiftClaim_Ready, step.receivable.toPlainString()))
            HSButton(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.Zcash_GiftClaim_Claim),
                enabled = hasWallet,
                onClick = onClaim,
            )
        }
        is GiftClaimStep.Claiming -> body_leah(text = stringResource(R.string.Zcash_GiftClaim_Claiming))
        is GiftClaimStep.Claimed -> body_leah(text = stringResource(R.string.Zcash_GiftClaim_Claimed, step.txid))
        is GiftClaimStep.Failed -> {
            caption_lucian(text = stringResource(R.string.Zcash_GiftClaim_Failed, step.reason.orEmpty()))
            if (step.link != null) CheckButton(onCheck)
        }
        is GiftClaimStep.OtherWallet -> OtherWalletBody(step.phase, hasWallet, onCheck, onClaim)
        GiftClaimStep.NoLink, GiftClaimStep.NotALink, is GiftClaimStep.OtherNetwork -> Unit
    }
}

@Composable
private fun DestinationInput(state: GiftClaimState, onDestination: (String) -> Unit) {
    HSInput(
        value = state.destination,
        onValueChange = onDestination,
        hint = stringResource(R.string.Zcash_GiftClaim_SendToHint),
        state = if (state.destinationError != null) InputState.Error else InputState.Default,
        description = when (state.destinationError) {
            GiftDestinationError.NotShielded -> stringResource(R.string.Zcash_GiftClaim_SendToNotShielded)
            GiftDestinationError.NameOnTestnet -> stringResource(R.string.Zcash_GiftClaim_SendToNameOnTestnet)
            GiftDestinationError.NameNotFound -> stringResource(R.string.Zcash_GiftClaim_SendToNameNotFound)
            null -> null
        },
        singleLine = true,
    )
}

@Composable
private fun OtherWalletBody(phase: OtherWalletPhase, hasWallet: Boolean, onCheck: () -> Unit, onClaim: () -> Unit) {
    caption_grey(text = stringResource(R.string.Zcash_GiftClaim_OtherWallet))
    when (phase) {
        OtherWalletPhase.Opened -> CheckButton(onCheck)
        OtherWalletPhase.Checking -> body_leah(text = stringResource(R.string.Zcash_GiftClaim_CheckingOther))
        OtherWalletPhase.Empty -> {
            body_leah(text = stringResource(R.string.Zcash_GiftClaim_Empty))
            CheckButton(onCheck)
        }
        is OtherWalletPhase.Pending -> {
            body_leah(text = stringResource(R.string.Zcash_GiftClaim_Pending, phase.amount.toPlainString()))
            CheckButton(onCheck)
        }
        is OtherWalletPhase.Ready -> {
            body_leah(text = stringResource(R.string.Zcash_GiftClaim_Ready, phase.receivable.toPlainString()))
            HSButton(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.Zcash_GiftClaim_Claim),
                enabled = hasWallet,
                onClick = onClaim,
            )
        }
        OtherWalletPhase.Claiming -> body_leah(text = stringResource(R.string.Zcash_GiftClaim_Claiming))
        is OtherWalletPhase.Claimed -> body_leah(text = stringResource(R.string.Zcash_GiftClaim_Claimed, phase.txid))
        is OtherWalletPhase.Failed -> {
            caption_lucian(text = stringResource(R.string.Zcash_GiftClaim_Failed, phase.reason.orEmpty()))
            CheckButton(onCheck)
        }
    }
}

@Composable
private fun CheckButton(onCheck: () -> Unit) {
    HSButton(modifier = Modifier.fillMaxWidth(), title = stringResource(R.string.Zcash_GiftClaim_Check), onClick = onCheck)
}

private fun linkOf(step: GiftClaimStep): ClaimLink? = when (step) {
    is GiftClaimStep.Opened -> step.link
    is GiftClaimStep.Checking -> step.link
    is GiftClaimStep.Empty -> step.link
    is GiftClaimStep.Ready -> step.link
    is GiftClaimStep.Claiming -> step.link
    is GiftClaimStep.Claimed -> step.link
    is GiftClaimStep.AlreadyClaimed -> step.link
    is GiftClaimStep.OtherNetwork -> step.link
    is GiftClaimStep.Failed -> step.link
    GiftClaimStep.NoLink, GiftClaimStep.NotALink, is GiftClaimStep.OtherWallet -> null
}

/** The link a tap on "Check" scans again: one opened, found empty, or failed. */
private fun checkableLinkOf(step: GiftClaimStep): ClaimLink? = when (step) {
    is GiftClaimStep.Opened -> step.link
    is GiftClaimStep.Empty -> step.link
    is GiftClaimStep.Failed -> step.link
    else -> null
}

/** Finds the address a claim goes to from the "Send to" field ([GiftDestinations]). */
class GiftRecipients(private val wallet: Wallet?, private val zns: ZnsResolver) {
    sealed class Found {
        data class To(val address: String) : Found()
        object NoWallet : Found()
        object NameNotFound : Found()
        object Refused : Found()
    }

    suspend fun find(destination: String, testnet: Boolean): Found =
        when (val read = GiftDestinations.read(destination, testnet)) {
            GiftDestination.Own -> wallet?.let { App.adapterManager.getAdapterForWallet<ZcashAdapter>(it)?.receiveAddress }
                ?.let { Found.To(it) } ?: Found.NoWallet
            is GiftDestination.Address -> Found.To(read.address)
            is GiftDestination.Name -> resolve(read.name)?.takeIf { GiftDestinations.isShielded(it, testnet) }
                ?.let { Found.To(it) } ?: Found.NameNotFound
            null -> Found.Refused
        }

    private suspend fun resolve(name: String): String? {
        val answer = runCatching { withContext(Dispatchers.IO) { zns.resolve(name) } }
        answer.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        return answer.getOrNull()
    }
}
