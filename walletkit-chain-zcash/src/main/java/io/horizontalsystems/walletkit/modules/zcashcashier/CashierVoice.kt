package io.horizontalsystems.walletkit.modules.zcashcashier

import java.math.BigDecimal
import java.math.RoundingMode

/** The languages the cashier's voice speaks, in the order it looks for an installed voice. */
enum class VoiceLanguage(val tag: String, private val received: String, private val tenge: String) {
    Kk("kk", "Төлем қабылданды.", "теңге"),
    Ru("ru", "Оплата получена.", "тенге"),
    En("en", "Payment received.", "tenge");

    /** "Payment received. One thousand five hundred tenge." for a whole number of tenge. */
    fun sentence(tenge: Long): String {
        val words = CashierNumberWords.words(this, tenge)
        return "$received ${words.replaceFirstChar(Char::uppercaseChar)} ${this.tenge}."
    }
}

/** A text-to-speech voice of the phone as the cashier sees it. */
data class VoiceOption(val language: String, val needsNetwork: Boolean, val installed: Boolean)

/**
 * What the cashier's voice says when an order is paid, decided apart from Android so it is
 * tested on the JVM. It says "payment received" and the tenge amount of the invoice, nothing
 * else: never the address, the memo, the invoice code, the order number or a txid. It says it
 * only once the payment is mined: an unmined payment may still drop out.
 */
object CashierVoice {

    /**
     * The language to speak: the app's language when it is Kazakh, Russian or English and a voice
     * for it is installed, otherwise Kazakh, Russian, English, the first with such a voice; null
     * when there is none. A voice that needs the network does not count: the cashier speaks
     * offline only.
     */
    fun pick(appLanguage: String, voices: List<VoiceOption>): VoiceLanguage? {
        val usable = voices.filter { it.installed && !it.needsNetwork }.map { it.language.lowercase() }.toSet()
        val preferred = VoiceLanguage.entries.firstOrNull { it.tag == appLanguage.lowercase() }
        return preferred?.takeIf { it.tag in usable } ?: VoiceLanguage.entries.firstOrNull { it.tag in usable }
    }

    /**
     * The sentence for [state], or null when the order is not paid in full (or more) with every payment mined, or its
     * amount cannot be said. The amount is the invoice's, in tenge as the cashier typed it: *Paid*
     * means what came in is within half a tenge of it, so the ZEC received is not turned back into
     * a slightly different number.
     */
    fun forOrder(state: OrderState, language: VoiceLanguage): String? {
        if (!state.settled) return null
        return sentence(state.order.amountKzt, language)
    }

    /** [kzt] rounded to the whole tenge, in words; null below one tenge or above what the words cover. */
    fun sentence(kzt: BigDecimal, language: VoiceLanguage): String? {
        val tenge = kzt.setScale(0, RoundingMode.HALF_UP)
        // "payment received, zero tenge" would be read as nothing paid: rather say nothing
        if (tenge.signum() <= 0 || tenge > BigDecimal.valueOf(CashierNumberWords.MAX)) return null
        return language.sentence(tenge.toLong())
    }
}

/**
 * Decides which orders to announce. It speaks only of a change it saw itself: an order it first
 * saw not settled (waiting, expired, underpaid, overpaid, or paid by a payment not mined yet) and
 * now sees *Paid* or *Overpaid* by mined payments that reach the invoice ([OrderState.settled]), a late payment included. An
 * order already settled the first time it is seen, as when the screen opens, is never announced.
 * Orders are told apart by their invoice code.
 *
 * An order is announced once while it stays settled. A second payment on top, mined or not, keeps
 * it settled and says nothing. If it stops being settled (its payment dropped out: an unmined
 * transaction expired, or a block was undone), also while a second payment makes it *Overpaid*,
 * it is watched again and announced again once it is settled again.
 *
 * An order paid together with others by one transaction whose split is not known
 * ([OrderState.paidTogether]) is never announced: which order took the payment depends only on
 * the order of the memos, a guess the cashier checks by hand before handing over anything.
 *
 * Nothing is watched until the ledger and the wallet's journal have both been read
 * ([dataRead]): before that an order paid long ago shows as waiting for a moment, and would
 * seem to turn Paid when the journal arrives.
 */
class CashierAnnouncer {
    private val seenUnsettled = mutableSetOf<String>()
    private val done = mutableSetOf<String>()

    /** The orders of [orders] that just became settled. */
    fun onOrders(orders: List<OrderState>, dataRead: Boolean = true): List<OrderState> {
        if (!dataRead) return emptyList()
        val newlyPaid = mutableListOf<OrderState>()
        orders.forEach { state ->
            val code = state.order.code
            when {
                announceable(state) -> {
                    // settled the first time it was seen: settled before this screen watched it
                    if (code !in done && code in seenUnsettled) newlyPaid += state
                    done += code
                }
                else -> {
                    done -= code
                    seenUnsettled += code
                }
            }
        }
        return newlyPaid
    }

    companion object {
        /** Settled, and not by a payment whose split among several orders is a guess. */
        fun announceable(state: OrderState): Boolean = state.settled && !state.paidTogether
    }
}

/**
 * The announcements not said yet. An order the announcer gives is kept here until the speaker
 * reports it said ([spoken]), so one that settles while the speech engine is still starting, or
 * while another screen covers the cashier, is said when the cashier screen can speak again.
 *
 * It is said only while it is still settled (and not paid together with other orders), and only within [MAX_WAIT_SECONDS] of settling:
 * after that the badge has told the cashier, and a late "payment received" could be taken for
 * the payment of the customer now at the till. Each order is queued once.
 */
class CashierAnnounceQueue {
    private val queuedAt = linkedMapOf<String, Long>()

    /** Queues [orders], each once, at time [now]. */
    fun add(orders: List<OrderState>, now: Long) {
        orders.forEach { queuedAt.putIfAbsent(it.order.code, now) }
    }

    /**
     * The queued orders to say now, as they are in [orders], in the order they settled. An order no
     * longer settled, no longer listed, or queued more than [MAX_WAIT_SECONDS] before [now] is
     * dropped.
     */
    fun pending(orders: List<OrderState>, now: Long): List<OrderState> {
        val byCode = orders.associateBy { it.order.code }
        queuedAt.entries.removeAll { (code, at) -> byCode[code]?.let(CashierAnnouncer::announceable) != true || now - at !in 0..MAX_WAIT_SECONDS }
        return queuedAt.keys.mapNotNull { byCode[it] }
    }

    /** The order with invoice [code] was said, or cannot be said on this phone. */
    fun spoken(code: String) {
        queuedAt.remove(code)
    }

    fun clear() = queuedAt.clear()

    companion object {
        const val MAX_WAIT_SECONDS = 120L
    }
}

/**
 * The two ways the cashier is told an order was paid, each with its own queue: the voice, and the
 * quiet signal (vibration and a flash). Either, both or none may be on; telling one never takes
 * an order off the other's queue. A way that is off keeps nothing queued, so turning it on later
 * does not replay old payments.
 */
class CashierAlerts {
    private val voice = CashierAnnounceQueue()
    private val signal = CashierAnnounceQueue()

    /** Queues [settled], the orders that just became settled, for each way that is on. */
    fun add(settled: List<OrderState>, now: Long, voiceOn: Boolean, signalOn: Boolean) {
        if (voiceOn) voice.add(settled, now) else voice.clear()
        if (signalOn) signal.add(settled, now) else signal.clear()
    }

    fun toSay(orders: List<OrderState>, now: Long, voiceOn: Boolean): List<OrderState> =
        if (voiceOn) voice.pending(orders, now) else emptyList()

    fun toSignal(orders: List<OrderState>, now: Long, signalOn: Boolean): List<OrderState> =
        if (signalOn) signal.pending(orders, now) else emptyList()

    fun said(code: String) = voice.spoken(code)

    fun signaled(code: String) = signal.spoken(code)
}
