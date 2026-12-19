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
 * tested on the JVM. It says "payment received" and the tenge amount, nothing else: never the
 * address, the memo, the invoice code, the order number or a txid.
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

    /** The sentence for [state], or null when the order is not paid or its amount cannot be said. */
    fun forOrder(state: OrderState, language: VoiceLanguage): String? {
        if (state.status != OrderStatus.Paid) return null
        return sentence(state.paidKzt, language)
    }

    /** [kzt] rounded to the whole tenge, in words; null outside what the words cover. */
    fun sentence(kzt: BigDecimal, language: VoiceLanguage): String? {
        val tenge = kzt.setScale(0, RoundingMode.HALF_UP)
        if (tenge.signum() < 0 || tenge > BigDecimal.valueOf(CashierNumberWords.MAX)) return null
        return language.sentence(tenge.toLong())
    }
}

/**
 * Decides which orders to announce. It speaks only of a change it saw itself: an order it first
 * saw waiting (or expired, underpaid, overpaid) and now sees *Paid*, a late payment included.
 * An order that is already paid the first time it is seen, as when the screen opens, is never
 * announced, and no order is announced twice. Orders are told apart by their invoice code.
 *
 * Nothing is watched until the ledger and the wallet's journal have both been read
 * ([dataRead]): before that an order paid long ago shows as waiting for a moment, and would
 * seem to turn Paid when the journal arrives.
 */
class CashierAnnouncer {
    private val seenUnpaid = mutableSetOf<String>()
    private val done = mutableSetOf<String>()

    /** The orders of [orders] that just turned Paid. */
    fun onOrders(orders: List<OrderState>, dataRead: Boolean = true): List<OrderState> {
        if (!dataRead) return emptyList()
        val newlyPaid = mutableListOf<OrderState>()
        orders.forEach { state ->
            val code = state.order.code
            when {
                code in done -> Unit
                state.status != OrderStatus.Paid -> seenUnpaid += code
                code in seenUnpaid -> newlyPaid += state
                // paid the first time it was seen: settled before this screen watched it
                else -> Unit
            }
            if (state.status == OrderStatus.Paid) done += code
        }
        return newlyPaid
    }
}
