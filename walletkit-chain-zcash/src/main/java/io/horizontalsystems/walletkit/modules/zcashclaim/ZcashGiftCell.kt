package io.horizontalsystems.walletkit.modules.zcashclaim

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.horizontalsystems.designkit.theme.ComposeAppTheme
import io.horizontalsystems.marketkit.models.BlockchainType
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.chain.zcash.ZcashNetworkSelector
import io.horizontalsystems.walletkit.chain.zcash.toLightWalletEndpoint
import io.horizontalsystems.walletkit.core.App
import io.horizontalsystems.walletkit.entities.Wallet
import io.horizontalsystems.walletkit.modules.nav3.HSNavigation
import io.horizontalsystems.walletkit.uiv3.components.BoxBordered
import io.horizontalsystems.walletkit.uiv3.components.cell.CellMiddleInfo
import io.horizontalsystems.walletkit.uiv3.components.cell.CellPrimary
import io.horizontalsystems.walletkit.uiv3.components.cell.CellRightNavigation
import io.horizontalsystems.walletkit.uiv3.components.cell.hs

/**
 * The two gift-link entries on a Zcash wallet's balance page: make a link, open one. Only a
 * wallet that can spend has them; a viewing-key wallet can neither fund nor sweep a link.
 */
@Composable
fun ZcashGiftCells(wallet: Wallet, navigation: HSNavigation) {
    if (wallet.account.isWatchAccount) return
    GiftCell(R.string.Zcash_Gift_Title, R.string.Zcash_Gift_Subtitle) {
        navigation.slideFromRight(ZcashGiftCreatePage(ZcashGiftCreatePage.Input(wallet)))
    }
    GiftCell(R.string.Zcash_GiftClaim_Title, R.string.Zcash_GiftClaim_Subtitle) {
        navigation.slideFromRight(ZcashGiftClaimPage(ZcashGiftClaimPage.Input(wallet)))
    }
}

@Composable
private fun GiftCell(title: Int, subtitle: Int, onClick: () -> Unit) {
    BoxBordered(bottom = true) {
        CellPrimary(
            middle = { CellMiddleInfo(eyebrow = stringResource(title).hs) },
            right = { CellRightNavigation(subtitle = stringResource(subtitle).hs(color = ComposeAppTheme.colors.leah)) },
            backgroundColor = ComposeAppTheme.colors.lawrence,
            onClick = onClick,
        )
    }
}

/**
 * Opens the claim page when a gift link arrives by deep link ([GiftLinkInbox]), for the active
 * account's Zcash wallet that can spend, or with none so the page can say one is needed.
 */
@Composable
fun GiftLinkEffect(navigation: HSNavigation) {
    val pending by GiftLinkInbox.pending.collectAsState()
    LaunchedEffect(pending) {
        if (pending == null) return@LaunchedEffect
        val wallet = App.walletManager.activeWallets.firstOrNull {
            it.token.blockchainType == BlockchainType.Zcash && !it.account.isWatchAccount
        }
        navigation.slideFromRight(ZcashGiftClaimPage(ZcashGiftClaimPage.Input(wallet)))
    }
}

/** The network the app runs on, and the gift wallet that talks to its server. */
internal object GiftNetwork {
    fun current(): ClaimNetwork = if (ZcashNetworkSelector.isTestnet) ClaimNetwork.Testnet else ClaimNetwork.Mainnet

    fun isTestnet(): Boolean = ZcashNetworkSelector.isTestnet

    fun giftWallet(context: Context) = ZcashGiftWallet(context = context, endpoint = endpoint(), torEnabled = App.localStorage.torEnabled)

    fun otherWalletRedeemer(context: Context) =
        OtherWalletRedeemer(context = context, endpoint = endpoint(), torEnabled = App.localStorage.torEnabled)

    private fun endpoint() = if (ZcashNetworkSelector.isTestnet) ZcashNetworkSelector.testnetEndpoint()
    else App.zcashEndpointManager.currentEndpoint.toLightWalletEndpoint()
}

/** The fingerprints of the links this phone has taken ([ClaimedLinks]); never a key. */
class ClaimedLinksStore(context: Context) {
    private val prefs = context.getSharedPreferences("zcash_gift_links", Context.MODE_PRIVATE)

    fun load() = ClaimedLinks(prefs.getStringSet(KEY, emptySet()).orEmpty().toMutableSet())

    fun add(link: ClaimLink) {
        val links = load()
        if (links.markClaimed(link)) prefs.edit().putStringSet(KEY, links.fingerprints()).apply()
    }

    private companion object {
        const val KEY = "claimed"
    }
}
