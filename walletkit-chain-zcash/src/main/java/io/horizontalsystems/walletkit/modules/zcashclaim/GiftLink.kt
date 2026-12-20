package io.horizontalsystems.walletkit.modules.zcashclaim

import io.horizontalsystems.walletkit.chain.zcash.ZnsName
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

    /** A prepaid link of another wallet ([OtherWalletLink]); the Zcash SDK checks and sweeps it. */
    data class OtherWallet(val link: OtherWalletLink, val phase: OtherWalletPhase) : GiftClaimStep()
}

/** Where a link of another wallet is: the same steps as this fork's own links, as the SDK reports them. */
sealed class OtherWalletPhase {
    object Opened : OtherWalletPhase()
    object Checking : OtherWalletPhase()

    /** Nothing in the link's wallet: never funded, or someone already took it. */
    object Empty : OtherWalletPhase()

    /** Funds seen but not spendable yet (waiting for confirmations). */
    data class Pending(val amount: BigDecimal) : OtherWalletPhase()

    /** [receivable] can be moved to this wallet after the claim's [fee]. */
    data class Ready(val receivable: BigDecimal, val fee: BigDecimal) : OtherWalletPhase()
    object Claiming : OtherWalletPhase()
    data class Claimed(val txid: String) : OtherWalletPhase()
    data class Failed(val reason: String?) : OtherWalletPhase()
}

/** The pure steps of claiming: what a pasted or opened text becomes, and what a scan found. */
object GiftClaimFlow {
    /** The fee the claim transaction pays, which the link's note carries on top of its amount. */
    val CLAIM_FEE: BigDecimal = ClaimLink.FEE

    fun open(text: String?, network: ClaimNetwork, claimed: ClaimedLinks): GiftClaimStep {
        val trimmed = text?.trim().orEmpty()
        val link = ClaimLink.parse(trimmed)
        val other = if (link == null && trimmed.isNotEmpty()) OtherWalletLink.find(trimmed) else null
        return when {
            trimmed.isEmpty() -> GiftClaimStep.NoLink
            other != null -> GiftClaimStep.OtherWallet(other, OtherWalletPhase.Opened)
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

    /**
     * What the SDK's check of another wallet's link found, in zatoshi: [readyZatoshi] spendable
     * after [feeZatoshi], or only [pendingZatoshi] still waiting for confirmations, or neither.
     */
    fun otherChecked(readyZatoshi: Long?, feeZatoshi: Long, pendingZatoshi: Long?): OtherWalletPhase = when {
        readyZatoshi != null && readyZatoshi > 0 -> OtherWalletPhase.Ready(zec(readyZatoshi), zec(feeZatoshi))
        pendingZatoshi != null && pendingZatoshi > 0 -> OtherWalletPhase.Pending(zec(pendingZatoshi))
        else -> OtherWalletPhase.Empty
    }

    /** [phase] for [link] while the screen still shows that link, else [current] unchanged. */
    fun afterOther(current: GiftClaimStep, link: OtherWalletLink, phase: OtherWalletPhase): GiftClaimStep =
        if (current is GiftClaimStep.OtherWallet && current.link == link) GiftClaimStep.OtherWallet(link, phase) else current

    private fun zec(zatoshi: Long): BigDecimal = BigDecimal(zatoshi).movePointLeft(8).stripTrailingZeros()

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

/** Where a claim goes: this wallet, a Zcash name (ZNS) or a shielded address typed in. */
sealed class GiftDestination {
    object Own : GiftDestination()

    /** [name] as ZNS stores it (`alice` for `Alice.zec`); it is resolved only when the claim is made. */
    data class Name(val name: String) : GiftDestination()
    data class Address(val address: String) : GiftDestination()
}

/** Why the "Send to" field of the claim screen is refused. */
enum class GiftDestinationError { NotShielded, NameOnTestnet, NameNotFound }

/**
 * Reads the optional "Send to" field of the claim screen. Empty means this wallet. A claim only
 * goes to a shielded address, typed in or the one a Zcash name resolves to, like every link of
 * this fork; ZNS names exist on mainnet only.
 */
object GiftDestinations {
    private val mainnetPrefixes = listOf("u1", "zs1")
    private val testnetPrefixes = listOf("utest1", "ztestsapling1")
    private val addressChars = Regex("^[a-z0-9]+$")
    private const val MIN_ADDRESS_LENGTH = 60

    fun read(text: String, testnet: Boolean): GiftDestination? = if (error(text, testnet) == null) parse(text) else null

    fun error(text: String, testnet: Boolean): GiftDestinationError? = when (val destination = parse(text)) {
        GiftDestination.Own -> null
        is GiftDestination.Name -> if (testnet) GiftDestinationError.NameOnTestnet else null
        is GiftDestination.Address -> if (isShielded(destination.address, testnet)) null else GiftDestinationError.NotShielded
    }

    /** Whether [address] is a unified or Sapling address of the network; the SDK checks the rest. */
    fun isShielded(address: String, testnet: Boolean): Boolean {
        val lower = address.trim().lowercase()
        val prefixes = if (testnet) testnetPrefixes else mainnetPrefixes
        return addressChars.matches(lower) && lower.length >= MIN_ADDRESS_LENGTH && prefixes.any { lower.startsWith(it) }
    }

    private fun parse(text: String): GiftDestination {
        val trimmed = text.trim()
        val name = ZnsName.normalize(trimmed)
        return when {
            trimmed.isEmpty() -> GiftDestination.Own
            name != null -> GiftDestination.Name(name)
            else -> GiftDestination.Address(trimmed.lowercase())
        }
    }
}
