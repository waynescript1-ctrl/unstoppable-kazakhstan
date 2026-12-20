package io.horizontalsystems.walletkit.modules.zcashclaim

/**
 * The life of one claim link as its sender's wallet sees it. Pure: the wallet feeds in what the
 * Zcash SDK reports ([ClaimEvent]) and shows the [ClaimStatus] that comes out.
 *
 * Created → Funding → Funded → Claiming → Claimed, or Funded → Reclaiming → Reclaimed. A link has
 * no expiry on chain: anyone with the key can claim it until the note is spent. [ClaimStatus.Expired]
 * is the sender's own deadline (ZIP 324 asks to alert after about a week): the link is still
 * claimable, and the wallet offers to sweep it back. Whichever spend of the note is mined first
 * wins; a spend whose transaction expires unmined puts the link back to Funded.
 */
enum class ClaimStatus { Created, Funding, Funded, Expired, Claiming, Claimed, Reclaiming, Reclaimed, Cancelled }

sealed class ClaimEvent {
    /** The funding transaction was sent; it is not mined yet. */
    data class FundingSent(val txid: String) : ClaimEvent()

    /** The note of the link was mined with [zatoshi] in it. */
    data class FundingMined(val height: Long, val zatoshi: Long) : ClaimEvent()

    /** The funding transaction expired unmined or a reorg removed it. */
    object FundingDropped : ClaimEvent()

    /** A transaction spending the link's note was seen; [bySender] when it is the sender's own sweep. */
    data class SpendSeen(val txid: String, val bySender: Boolean) : ClaimEvent()

    /** That spend reached [confirmations]. */
    data class SpendConfirmed(val txid: String, val confirmations: Int) : ClaimEvent()

    /** That spend expired unmined or was reorged out. */
    data class SpendDropped(val txid: String) : ClaimEvent()

    /** The chain tip moved. */
    data class Tip(val height: Long) : ClaimEvent()

    /** The sender gave up on a link that was never funded. */
    object Cancel : ClaimEvent()
}

data class ClaimState(
    val status: ClaimStatus = ClaimStatus.Created,
    val fundingTxid: String? = null,
    val fundedHeight: Long? = null,
    val fundedZatoshi: Long? = null,
    val spendTxid: String? = null,
    val spendBySender: Boolean = false,
    /** The sender's deadline: blocks after funding before the wallet calls the link expired. */
    val expiryBlocks: Long = DEFAULT_EXPIRY_BLOCKS,
) {
    /** The key may be dropped from the wallet only once the note is spent for good. */
    val keyCanBeForgotten: Boolean get() = status == ClaimStatus.Claimed || status == ClaimStatus.Reclaimed ||
        status == ClaimStatus.Cancelled

    /** Offer "Take it back": a funded link nobody has spent yet. */
    val canReclaim: Boolean get() = status == ClaimStatus.Funded || status == ClaimStatus.Expired

    companion object {
        /** About one week at 75 s per block (ZIP 324: alert after a reasonable period, e.g. a week). */
        const val DEFAULT_EXPIRY_BLOCKS = 8064L

        /** ZIP 324: show a claim as final after 10 confirmations. */
        const val FINAL_CONFIRMATIONS = 10
    }
}

object ClaimLinkMachine {
    private val unspent = setOf(ClaimStatus.Funded, ClaimStatus.Expired)
    private val spending = setOf(ClaimStatus.Claiming, ClaimStatus.Reclaiming)

    fun next(state: ClaimState, event: ClaimEvent): ClaimState = when (event) {
        is ClaimEvent.FundingSent -> fundingSent(state, event)
        is ClaimEvent.FundingMined -> fundingMined(state, event)
        ClaimEvent.FundingDropped -> fundingDropped(state)
        is ClaimEvent.SpendSeen -> spendSeen(state, event)
        is ClaimEvent.SpendConfirmed -> spendConfirmed(state, event)
        is ClaimEvent.SpendDropped -> spendDropped(state, event)
        is ClaimEvent.Tip -> tip(state, event)
        ClaimEvent.Cancel -> if (state.status == ClaimStatus.Created) state.copy(status = ClaimStatus.Cancelled) else state
    }

    fun run(events: List<ClaimEvent>, start: ClaimState = ClaimState()): ClaimState = events.fold(start, ::next)

    private fun fundingSent(state: ClaimState, event: ClaimEvent.FundingSent) =
        if (state.status == ClaimStatus.Created) state.copy(status = ClaimStatus.Funding, fundingTxid = event.txid) else state

    private fun fundingMined(state: ClaimState, event: ClaimEvent.FundingMined) =
        if (state.status == ClaimStatus.Funding && event.zatoshi > 0) {
            state.copy(status = ClaimStatus.Funded, fundedHeight = event.height, fundedZatoshi = event.zatoshi)
        } else state

    // a reorg can take the funding away only while nobody has a spend of it
    private fun fundingDropped(state: ClaimState) =
        if (state.status == ClaimStatus.Funding || state.status in unspent) {
            state.copy(status = ClaimStatus.Created, fundingTxid = null, fundedHeight = null, fundedZatoshi = null)
        } else state

    // the race of ZIP 324: the sender's sweep and the recipient's claim spend the same note; the one
    // seen second replaces the first only if the first is later dropped (SpendDropped)
    private fun spendSeen(state: ClaimState, event: ClaimEvent.SpendSeen) =
        if (state.status in unspent) {
            state.copy(
                status = if (event.bySender) ClaimStatus.Reclaiming else ClaimStatus.Claiming,
                spendTxid = event.txid,
                spendBySender = event.bySender,
            )
        } else state

    private fun spendConfirmed(state: ClaimState, event: ClaimEvent.SpendConfirmed): ClaimState {
        val final = event.txid == state.spendTxid && event.confirmations >= ClaimState.FINAL_CONFIRMATIONS
        return when {
            !final -> state
            state.status == ClaimStatus.Claiming -> state.copy(status = ClaimStatus.Claimed)
            state.status == ClaimStatus.Reclaiming -> state.copy(status = ClaimStatus.Reclaimed)
            else -> state
        }
    }

    private fun spendDropped(state: ClaimState, event: ClaimEvent.SpendDropped) =
        if (event.txid == state.spendTxid && state.status in spending) {
            state.copy(status = ClaimStatus.Funded, spendTxid = null, spendBySender = false)
        } else state

    private fun tip(state: ClaimState, event: ClaimEvent.Tip): ClaimState {
        val deadline = state.fundedHeight?.plus(state.expiryBlocks)
        return if (state.status == ClaimStatus.Funded && deadline != null && event.height >= deadline) {
            state.copy(status = ClaimStatus.Expired)
        } else state
    }
}

/**
 * What a recipient's wallet remembers about links it has opened, by fingerprint only: a link
 * already claimed here is shown as such, never claimed twice, and the key is not kept.
 */
class ClaimedLinks(private val claimed: MutableSet<String> = mutableSetOf()) {
    fun alreadyClaimed(link: ClaimLink) = link.key.fingerprint in claimed

    /** Records the claim; false when this wallet already claimed the same link. */
    fun markClaimed(link: ClaimLink): Boolean = claimed.add(link.key.fingerprint)

    fun fingerprints(): Set<String> = claimed.toSet()
}

/**
 * The sender's ZIP 32 `payment_index` values (`m_Sapling/324'/coin_type'/payment_index'`): ZIP 324
 * says never to reuse one. Recovery from the seed scans up to [GAP_LIMIT] unused indexes past the
 * last one known.
 */
class ClaimIndexBook(used: Collection<Int> = emptyList()) {
    private val used = used.toSortedSet()

    fun nextIndex(): Int = (used.lastOrNull() ?: -1) + 1

    fun take(): Int = nextIndex().also { used.add(it) }

    fun isUsed(index: Int) = index in used

    /** The indexes a wallet restored from its seed should check for funded links. */
    fun recoveryScan(foundSoFar: Set<Int>): List<Int> {
        val last = foundSoFar.maxOrNull() ?: -1
        return (0..last + GAP_LIMIT).toList()
    }

    companion object {
        const val GAP_LIMIT = 3
    }
}
