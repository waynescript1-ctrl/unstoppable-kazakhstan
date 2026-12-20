package io.horizontalsystems.walletkit.modules.zcashclaim

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.math.BigDecimal

/** Why the amount of a new gift link is refused. */
enum class GiftAmountError { NotANumber, TooManyDecimals, Zero, TooLarge, MoreThanBalance }

/** Why the message of a new gift link is refused. */
enum class GiftMessageError { TooLong, ControlCharacter }

/**
 * The form of "Create a gift link": an amount the recipient gets and an optional message. The
 * sender's wallet funds [ClaimLink.fundedAmount], the amount plus the claim's fee, which must fit
 * in [spendable] together with the fee of the funding transaction itself ([FUNDING_FEE]).
 */
data class GiftForm(val amountText: String = "", val messageText: String = "", val spendable: BigDecimal? = null) {
    private val amountRegex = Regex("^[0-9]+([.,][0-9]+)?$")

    val amount: BigDecimal? get() = amountText.trim().takeIf { amountRegex.matches(it) }?.replace(',', '.')?.toBigDecimal()

    val amountError: GiftAmountError?
        get() {
            val text = amountText.trim()
            if (text.isEmpty()) return null
            val value = amount ?: return GiftAmountError.NotANumber
            return when {
                value.stripTrailingZeros().scale() > 8 -> GiftAmountError.TooManyDecimals
                value.signum() <= 0 -> GiftAmountError.Zero
                !ClaimLink.validAmount(value) -> GiftAmountError.TooLarge
                spendable != null && value + ClaimLink.FEE + FUNDING_FEE > spendable -> GiftAmountError.MoreThanBalance
                else -> null
            }
        }

    val message: String? get() = messageText.trim().takeIf { it.isNotEmpty() }

    val messageError: GiftMessageError?
        get() {
            val text = message ?: return null
            return when {
                text.toByteArray().size > MESSAGE_MAX_BYTES -> GiftMessageError.TooLong
                text.any { it.isISOControl() } -> GiftMessageError.ControlCharacter
                else -> null
            }
        }

    val canCreate: Boolean get() = amount != null && amountError == null && messageError == null

    /** A new link with a fresh random key; null while the form has an error. */
    fun create(network: ClaimNetwork, key: ClaimKey = ClaimKey.random()): ClaimLink? =
        if (canCreate) ClaimLink.create(network, amount!!, message, key) else null

    companion object {
        /** ZIP 317 fee of the sender's funding transaction (2 logical actions), kept free in the balance. */
        val FUNDING_FEE = BigDecimal("0.0001")
        const val MESSAGE_MAX_BYTES = 512
    }
}

/** What the "Open a gift link" screen shows. */
sealed class GiftClaimStep {
    /** No link yet: the screen asks for one to be pasted. */
    object NoLink : GiftClaimStep()

    /** The text is not a gift link this wallet reads. */
    object NotALink : GiftClaimStep()

    /** A link of the other network (a testnet link in a mainnet wallet or the reverse). */
    data class OtherNetwork(val link: ClaimLink) : GiftClaimStep()

    /** This wallet already took this link. */
    data class AlreadyClaimed(val link: ClaimLink) : GiftClaimStep()

    /** A link read; the chain has not been looked at yet. */
    data class Opened(val link: ClaimLink) : GiftClaimStep()

    /** The link's wallet is being scanned; [percent] when known. */
    data class Checking(val link: ClaimLink, val percent: Int?) : GiftClaimStep()

    /** Nothing to take: the link was never funded, not mined yet, or someone already took it. */
    data class Empty(val link: ClaimLink) : GiftClaimStep()

    /** [receivable] can be moved to this wallet; [differs] when it is not what the link says. */
    data class Ready(val link: ClaimLink, val receivable: BigDecimal) : GiftClaimStep() {
        val differs: Boolean get() = receivable.compareTo(link.amount) != 0
    }

    data class Claiming(val link: ClaimLink) : GiftClaimStep()

    data class Claimed(val link: ClaimLink, val txid: String) : GiftClaimStep()

    data class Failed(val link: ClaimLink?, val reason: String?) : GiftClaimStep()
}

/** The pure steps of claiming: what a pasted or opened text becomes, and what a scan found. */
object GiftClaimFlow {
    /** The fee the claim transaction pays, which the link's note carries on top of its amount. */
    val CLAIM_FEE: BigDecimal = ClaimLink.FEE

    fun open(text: String?, network: ClaimNetwork, claimed: ClaimedLinks): GiftClaimStep {
        val trimmed = text?.trim().orEmpty()
        val link = ClaimLink.parse(trimmed)
        return when {
            trimmed.isEmpty() -> GiftClaimStep.NoLink
            link == null -> GiftClaimStep.NotALink
            link.network != network -> GiftClaimStep.OtherNetwork(link)
            claimed.alreadyClaimed(link) -> GiftClaimStep.AlreadyClaimed(link)
            else -> GiftClaimStep.Opened(link)
        }
    }

    /**
     * What a scan of the link's wallet found: [spendableZatoshi] that can be spent now. What the
     * recipient gets is that less the claim fee; at or below the fee there is nothing to take.
     */
    fun scanned(link: ClaimLink, spendableZatoshi: Long): GiftClaimStep {
        val spendable = BigDecimal(spendableZatoshi).movePointLeft(8)
        val receivable = spendable - CLAIM_FEE
        return if (receivable.signum() > 0) GiftClaimStep.Ready(link, receivable.stripTrailingZeros()) else GiftClaimStep.Empty(link)
    }

    /**
     * The step a finished scan of [link] leaves: [result] while the screen still checks that link,
     * else [current] unchanged, so a scan that ends after another link was pasted never shows the
     * old link as Ready (and a tap on "Take" never sweeps a link no longer on screen).
     */
    fun afterScan(current: GiftClaimStep, link: ClaimLink, result: GiftClaimStep): GiftClaimStep =
        if (current is GiftClaimStep.Checking && current.link.key == link.key) result else current

    fun afterProgress(current: GiftClaimStep, link: ClaimLink, percent: Int): GiftClaimStep =
        afterScan(current, link, GiftClaimStep.Checking(link, percent))
}

/**
 * The gift link a deep link brought, held in memory until the claim screen takes it: the link
 * carries a spending key, so it is never put in the navigation state that Android saves.
 */
object GiftLinkInbox {
    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending

    fun put(link: String) {
        _pending.value = link
    }

    /** Hands the pending link over once; null when there is none. */
    fun take(): String? = _pending.value.also { _pending.value = null }
}
