package io.horizontalsystems.walletkit.modules.zcashclaim

import android.content.Context
import cash.z.ecc.android.sdk.GiftCardRedeemer
import cash.z.ecc.android.sdk.model.GiftCard
import cash.z.ecc.android.sdk.model.RecipientAddress
import cash.z.ecc.android.sdk.model.TransactionSubmitResult
import co.electriccoin.lightwallet.client.model.LightWalletEndpoint
import io.horizontalsystems.walletkit.chain.zcash.ZcashNetworkSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Checks and sweeps a prepaid link of another wallet with the Zcash SDK's own gift-card code:
 * `GiftCard.parse` reads the link (ZIP 324 or a legacy payment link), `GiftCardRedeemer` opens
 * the link's one-account wallet from its birthday, and its `redeem` moves the funds to this
 * wallet's shielded address. One redeemer is kept per link while the screen shows it.
 *
 * Needs the Zcash SDK on Android: nothing here runs on the JVM tests.
 */
class OtherWalletRedeemer(
    private val context: Context,
    private val endpoint: LightWalletEndpoint,
    private val torEnabled: Boolean,
) {
    private val network get() = ZcashNetworkSelector.network
    private var current: Pair<OtherWalletLink, GiftCardRedeemer>? = null

    suspend fun check(link: OtherWalletLink): OtherWalletPhase {
        val status = withContext(Dispatchers.IO) { open(link).check() }
        return when (status) {
            is GiftCardRedeemer.Status.Ready -> GiftClaimFlow.otherChecked(status.redeemable.value, status.fee.value, null)
            is GiftCardRedeemer.Status.Pending -> GiftClaimFlow.otherChecked(null, 0, status.balance.pending.value)
            else -> OtherWalletPhase.Empty
        }
    }

    /** Sweeps the link to [recipient]; returns the txid of the first transaction sent. */
    suspend fun redeem(link: OtherWalletLink, recipient: String): String = withContext(Dispatchers.IO) {
        val redemption = open(link).redeem(RecipientAddress.new(recipient, network))
        val sent = redemption.results.filterIsInstance<TransactionSubmitResult.Success>()
        check(redemption.isSubmitted && sent.isNotEmpty()) { "the claim was not sent" }
        sent.first().txIdString()
    }

    suspend fun close() {
        current?.second?.let { withContext(Dispatchers.IO) { it.close() } }
        current = null
    }

    private suspend fun open(link: OtherWalletLink): GiftCardRedeemer {
        current?.takeIf { it.first == link }?.let { return it.second }
        close()
        val card = withContext(Dispatchers.IO) { GiftCard.parse(link.sdkLink()) }
        val redeemer = GiftCardRedeemer.new(context, card, network, endpoint, torEnabled)
        current = link to redeemer
        return redeemer
    }
}
