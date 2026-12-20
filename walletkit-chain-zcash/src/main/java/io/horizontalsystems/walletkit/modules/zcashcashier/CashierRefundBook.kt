package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.ZcashRequestUri
import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import java.math.BigDecimal
import java.util.Locale

/** Where a refund is: asked for (a ZIP-321 request made), sent (its txid known), mined. */
enum class RefundStage { Requested, Sent, Confirmed }

/**
 * One refund of a paid order, made by its receipt. The cashier phone holds only a viewing key and
 * never sends: [CashierRefundBook.request] makes a ZIP-321 request that the owner opens in the
 * shop's spending wallet; the txid that wallet gives is then recorded ([CashierRefundBook.markSent])
 * and the refund is confirmed once the wallet sees that transaction mined
 * ([CashierRefundBook.confirm]).
 *
 * [sourceTxIds] are the order's mined payments: what is refunded. [rateKztPerZec] is the order's
 * rate of issue, so a refund takes back the tenge the sale was booked at. [feeZec] is what the
 * refund transaction cost the shop on top of [amountZec] (the ZIP-317 fee), known once mined.
 */
data class CashierRefundEntry(
    val id: Int,
    val orderNumber: Int,
    val shop: String,
    val code: String,
    val sourceTxIds: List<String>,
    val address: String,
    val amountZec: BigDecimal,
    val rateKztPerZec: BigDecimal,
    val requestedAt: Long,
    val stage: RefundStage = RefundStage.Requested,
    val sentTxId: String? = null,
    val minedHeight: Long? = null,
    val minedAt: Long? = null,
    val feeZec: BigDecimal? = null,
) {
    /** The refund in tenge at the order's rate of issue, to the tiyn. */
    val amountKzt: BigDecimal get() = CashierAmount.kztFor(amountZec, rateKztPerZec)
}

/** How much of an order has been refunded. */
enum class OrderRefund { None, Partial, Full }

/**
 * The shop's refunds. Every refund names its order and the order's payments; together the refunds
 * of an order never pass what its mined payments brought, so an order is never refunded twice,
 * and a transaction recorded as one refund's is never another's.
 */
data class CashierRefundBook(val nextId: Int = 1, val refunds: List<CashierRefundEntry> = emptyList()) {

    sealed class Result {
        data class Ok(val book: CashierRefundBook, val refund: CashierRefundEntry, val uri: String) : Result()

        /** Nothing mined pays the order yet, or a payment of it also paid other orders (the split is a guess). */
        object NotRefundable : Result()

        /** The address is not one a refund can go to (or not of the shop's network). */
        object BadAddress : Result()

        /** Zero, negative, more than 8 decimals. */
        object BadAmount : Result()

        /** More than what is left of the order's payments after its earlier refunds. */
        data class TooMuch(val left: BigDecimal) : Result()
    }

    /** What the refunds of [order] (any status) took so far, in ZEC. */
    fun refunded(order: ShopOrder): BigDecimal = of(order).fold(BigDecimal.ZERO) { acc, r -> acc + r.amountZec }

    /** The refunds of [order], oldest first. */
    fun of(order: ShopOrder): List<CashierRefundEntry> =
        refunds.filter { it.shop == order.shop && it.code == order.code }.sortedBy { it.id }

    /**
     * What may still be refunded of [state]'s order: its mined payments less its earlier refunds;
     * zero when nothing mined pays it, or when a payment of it also paid other orders.
     */
    fun left(state: OrderState): BigDecimal {
        if (state.paidTogether) return BigDecimal.ZERO
        val mined = state.payments.filter { it.confirmed }.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount }
        return (mined - refunded(state.order)).max(BigDecimal.ZERO).stripTrailingZeros()
    }

    /** [OrderRefund.Full] once nothing is [left], [OrderRefund.Partial] after a first refund. */
    fun refundOf(state: OrderState): OrderRefund = when {
        of(state.order).isEmpty() -> OrderRefund.None
        left(state).signum() == 0 -> OrderRefund.Full
        else -> OrderRefund.Partial
    }

    /**
     * A refund of [amountZec] of [state]'s order to [address] ([CashierRefundAddress.read] it from
     * what the buyer gave), with the ZIP-321 request to open in the shop's spending wallet. The
     * request carries a memo naming the order and its first payment, unless the address is
     * transparent (which cannot carry one). [ownAddress], the shop's own, decides the network.
     */
    fun request(state: OrderState, address: String, amountZec: BigDecimal, now: Long, ownAddress: String): Result {
        val payments = state.payments.filter { it.confirmed }
        val to = CashierRefundAddress.read(address, ownAddress)
        val left = left(state)
        return when {
            state.paidTogether || payments.isEmpty() -> Result.NotRefundable
            to == null -> Result.BadAddress
            amountZec.signum() <= 0 || !ZcashRequestUri.isValidAmount(amountZec) -> Result.BadAmount
            amountZec > left -> Result.TooMuch(left)
            else -> {
                val order = state.order
                val refund = CashierRefundEntry(
                    id = nextId,
                    orderNumber = order.number,
                    shop = order.shop,
                    code = order.code,
                    sourceTxIds = payments.map { it.txId }.distinct(),
                    address = to,
                    amountZec = amountZec.stripTrailingZeros(),
                    rateKztPerZec = order.rateKztPerZec,
                    requestedAt = now,
                )
                val built = ZcashRequestUri.build(to, refund.amountZec, memo(refund).takeUnless { ZcashRequestUri.isTransparent(to) }, label(refund))
                val uri = (built as? ZcashRequestUri.Result.Success)?.uri
                if (uri == null) Result.BadAddress else Result.Ok(copy(nextId = nextId + 1, refunds = refunds + refund), refund, uri)
            }
        }
    }

    /** The book with the requested refund [id] dropped; a refund already sent stays. Null when there is none to drop. */
    fun cancel(id: Int): CashierRefundBook? =
        refunds.find { it.id == id && it.stage == RefundStage.Requested }?.let { r -> copy(refunds = refunds - r) }

    /**
     * The book with refund [id] sent as [txId]; null when it is not a requested refund, [txId] is
     * not a txid, is one of the refunded payments, or is already another refund's.
     */
    fun markSent(id: Int, txId: String): CashierRefundBook? {
        val tx = txId.trim().lowercase(Locale.ROOT)
        val refund = refunds.find { it.id == id && it.stage == RefundStage.Requested }
        val taken = refunds.any { it.sentTxId == tx } || refunds.any { tx in it.sourceTxIds }
        if (refund == null || !TXID.matches(tx) || taken) return null
        return replace(refund.copy(stage = RefundStage.Sent, sentTxId = tx))
    }

    /**
     * The book with every sent refund whose transaction [entries] show outgoing and mined marked
     * [RefundStage.Confirmed], with its block, its time and its fee (what left the wallet beyond
     * the refund). A transaction that took less out than the refund does not confirm it.
     */
    fun confirm(entries: List<MemoJournalEntry>): CashierRefundBook {
        val mined = entries.filter { !it.incoming && it.minedHeight != null }.associateBy { it.txId.lowercase(Locale.ROOT) }
        return copy(
            refunds = refunds.map { r ->
                val tx = r.sentTxId?.let { mined[it] }
                if (r.stage != RefundStage.Sent || tx == null || tx.amount < r.amountZec) {
                    r
                } else {
                    r.copy(stage = RefundStage.Confirmed, minedHeight = tx.minedHeight, minedAt = tx.timestamp, feeZec = (tx.amount - r.amountZec).stripTrailingZeros())
                }
            },
        )
    }

    private fun replace(refund: CashierRefundEntry) = copy(refunds = refunds.map { if (it.id == refund.id) refund else it })

    companion object {
        private val TXID = Regex("^[0-9a-f]{64}$")

        /** The memo of a refund: it names the shop, the order and the payment refunded, and nothing about the buyer. */
        fun memo(refund: CashierRefundEntry): String =
            "Refund ${refund.shop} #${refund.orderNumber} R${refund.id} of tx ${refund.sourceTxIds.first()}"

        fun label(refund: CashierRefundEntry): String = "${refund.shop} refund #${refund.orderNumber}"
    }
}

/**
 * The address a refund goes to, read from what the buyer gave: the address typed or pasted, their
 * own `zcash:` request link, or a memo of theirs that names a reply address (a shielded payment
 * carries no sender address, so only the buyer can give one). Only an address of the shop's own
 * network ([CashierRefundAddress.read]'s `ownAddress`) is accepted.
 */
object CashierRefundAddress {
    private const val BECH32 = "[02-9ac-hj-np-z]"
    private val shielded = Regex("^(u1|utest1|zs1|ztestsapling1)$BECH32{20,}$")
    private val tex = Regex("^(tex1|textest1)$BECH32{20,}$")
    private val transparent = Regex("^(t1|t3|tm|t2)[1-9A-HJ-NP-Za-km-z]{33}$")
    private val inMemo = Regex("(?<![0-9a-z])(u1|utest1|zs1|ztestsapling1)$BECH32{20,}")

    private val testnetPrefixes = listOf("utest1", "ztestsapling1", "textest1", "tm", "t2")

    fun isTestnet(address: String): Boolean = testnetPrefixes.any { address.startsWith(it) }

    /** The address [text] gives, in its canonical (lower-case for bech32) form; null when none of [ownAddress]'s network. */
    fun read(text: String, ownAddress: String): String? {
        val trimmed = text.trim()
        val bare = if (trimmed.startsWith("zcash:", ignoreCase = true)) trimmed.substring(SCHEME.length).substringBefore('?') else trimmed
        val address = if (bare == bare.uppercase(Locale.ROOT) && !transparent.matches(bare)) bare.lowercase(Locale.ROOT) else bare
        val valid = shielded.matches(address) || tex.matches(address) || transparent.matches(address)
        return address.takeIf { valid && isTestnet(it) == isTestnet(ownAddress) }
    }

    /** The first shielded address a memo names, as a reply address; null when it names none of [ownAddress]'s network. */
    fun fromMemo(memo: String, ownAddress: String): String? =
        inMemo.findAll(memo.lowercase(Locale.ROOT)).map { it.value }.firstNotNullOfOrNull { read(it, ownAddress) }

    private const val SCHEME = "zcash:"
}
