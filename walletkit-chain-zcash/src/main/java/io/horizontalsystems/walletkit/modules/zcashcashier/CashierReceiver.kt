package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import kotlin.coroutines.cancellation.CancellationException

/**
 * Whether the address the cashier issues invoices to is paid privately. A payment to a
 * transparent address, or to a Unified Address whose only receiver is transparent, is public on
 * the chain (sender, amount, the shop's whole history) and carries no memo, so no invoice is
 * matched either: such an address gets no invoice at all. Fail closed: an address that cannot be
 * told shielded (unknown form, a check that fails) counts as public.
 */
object CashierReceiver {
    private val saplingPrefixes = listOf("zs1", "ztestsapling1")
    private val unifiedPrefixes = listOf("u1", "utest1")

    /**
     * True only for a Sapling address or a Unified Address with an Orchard or Sapling receiver
     * ([unifiedHasShielded] reads the Unified Address's receivers).
     */
    suspend fun isShielded(address: String, unifiedHasShielded: suspend (String) -> Boolean): Boolean = when {
        address.isBlank() || ZcashRequestUri.isTransparent(address) -> false
        saplingPrefixes.any { address.startsWith(it) } -> true
        unifiedPrefixes.any { address.startsWith(it) } -> try {
            unifiedHasShielded(address)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        else -> false
    }
}
