package io.horizontalsystems.walletkit.modules.zcashclaim

import android.content.Context
import cash.z.ecc.android.sdk.CloseableSynchronizer
import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.WalletInitMode
import cash.z.ecc.android.sdk.model.Account
import cash.z.ecc.android.sdk.model.AccountCreateSetup
import cash.z.ecc.android.sdk.model.BlockHeight
import cash.z.ecc.android.sdk.model.FirstClassByteArray
import cash.z.ecc.android.sdk.model.Zatoshi
import cash.z.ecc.android.sdk.model.Zip32AccountIndex
import cash.z.ecc.android.sdk.tool.DerivationTool
import co.electriccoin.lightwallet.client.model.LightWalletEndpoint
import com.zodl.slipstream.SlipstreamSynchronizer
import io.horizontalsystems.walletkit.chain.zcash.ZcashNetworkSelector
import io.horizontalsystems.walletkit.core.adapters.zcash.Submission
import io.horizontalsystems.walletkit.core.adapters.zcash.ZcashNu8
import io.horizontalsystems.walletkit.core.adapters.zcash.available
import io.horizontalsystems.walletkit.core.adapters.zcash.toSubmission
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout

/**
 * The one-account wallet behind a gift link, opened only for as long as the screen needs it.
 *
 * The link's 32-byte key is used as the ZIP 32 seed of that wallet (account 0): its address is
 * where the sender's funding goes, and whoever holds the link can rebuild the same wallet,
 * scan it and spend its note. ZIP 324 derives a single Sapling note from the key instead
 * (`DerivePaymentNote`), which the draft leaves unfinished; this fork's links therefore open
 * only in this fork until the draft is settled.
 *
 * Needs the Zcash SDK on Android: nothing here runs on the JVM tests.
 */
/** The claim was handed to the server without an answer: it may still be mined as [txid]. */
class GiftClaimUnanswered(val txid: String, message: String) : Exception(message)

class ZcashGiftWallet(
    private val context: Context,
    private val endpoint: LightWalletEndpoint,
    private val torEnabled: Boolean,
) {
    private val network get() = ZcashNetworkSelector.network

    /**
     * The address the sender funds for [key], reduced to its Orchard receiver as the wallet's own
     * address is: NU8 closes Sapling to new value (ZIP 219).
     */
    suspend fun address(key: ClaimKey): String =
        ZcashNu8.orchardOnly(DerivationTool.getInstance().deriveUnifiedAddress(key.bytes(), network, Zip32AccountIndex.new(0)))

    /** Scans the link's wallet to the tip and returns what it can spend now, in zatoshi. */
    suspend fun spendable(key: ClaimKey, onProgress: (Int) -> Unit): Long = open(key) { synchronizer, account ->
        awaitSynced(synchronizer, onProgress)
        synchronizer.walletBalances.map { it?.get(account.accountUuid) }.filterNotNull().first().available.value
    }

    /**
     * Moves everything the link holds to [recipient] (the recipient's own shielded address), less
     * the claim fee; returns the txid. The link's wallet is erased from the phone afterwards.
     */
    suspend fun sweep(key: ClaimKey, recipient: String, onProgress: (Int) -> Unit): String {
        val txid = open(key) { synchronizer, account ->
            awaitSynced(synchronizer, onProgress)
            val balance = synchronizer.walletBalances.map { it?.get(account.accountUuid) }.filterNotNull().first().available
            val amount = balance.value - ClaimLink.FEE.movePointRight(8).toLong()
            check(amount > 0) { "nothing to claim" }
            val proposal = synchronizer.proposeTransfer(account, recipient, Zatoshi(amount), "")
            val spendingKey = DerivationTool.getInstance().deriveUnifiedSpendingKey(key.bytes(), network, Zip32AccountIndex.new(0))
            val created = synchronizer.broadcaster.createProposedTransactions(proposal, spendingKey)
            created.forEach { transaction ->
                when (val answer = synchronizer.broadcaster.submit(transaction, endpoint).toSubmission()) {
                    Submission.Taken -> Unit
                    is Submission.Refused -> error(answer.message)
                    // the server may have it: the link's wallet is kept so a second try sees the spend
                    is Submission.Unanswered -> throw GiftClaimUnanswered(transaction.txIdString(), answer.message)
                }
            }
            created.first().txIdString()
        }
        forget(key)
        return txid
    }

    /** Deletes the link's wallet database from the phone; the key itself is never stored. */
    suspend fun forget(key: ClaimKey) {
        SlipstreamSynchronizer.erase(context, network, alias(key))
    }

    private suspend fun <T> open(key: ClaimKey, block: suspend (Synchronizer, Account) -> T): T {
        val synchronizer: CloseableSynchronizer = SlipstreamSynchronizer.new(
            alias = alias(key),
            // the note can only be newer than the newest checkpoint this build carries
            birthday = BlockHeight.ofLatestCheckpoint(context, network),
            context = context,
            lightWalletEndpoint = endpoint,
            setup = AccountCreateSetup(accountName = "gift", keySource = null, seed = FirstClassByteArray(key.bytes())),
            walletInitMode = WalletInitMode.RestoreWallet,
            zcashNetwork = network,
            isTorEnabled = torEnabled,
            isExchangeRateEnabled = false,
        )
        return synchronizer.use {
            val account = withTimeout(ACCOUNT_TIMEOUT_MS) { it.accountsFlow.filterNotNull().first { list -> list.isNotEmpty() }.first() }
            block(it, account)
        }
    }

    private suspend fun awaitSynced(synchronizer: Synchronizer, onProgress: (Int) -> Unit) {
        withTimeout(SYNC_TIMEOUT_MS) {
            synchronizer.progress.map { (it.decimal * 100).toInt() }.first { percent ->
                onProgress(percent)
                percent >= 100
            }
            synchronizer.status.first { it == Synchronizer.Status.SYNCED }
        }
    }

    // one database per link, named by the key's fingerprint, never by the key
    private fun alias(key: ClaimKey) = (if (ZcashNetworkSelector.isTestnet) "zcash_testnet_gift_" else "zcash_gift_") + key.fingerprint

    companion object {
        private const val ACCOUNT_TIMEOUT_MS = 60_000L
        private const val SYNC_TIMEOUT_MS = 15 * 60_000L
    }
}
