package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournalEntry
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

/**
 * The shift reconciliation of one day: counts and ZEC amounts only, never an address, a memo or
 * a txid. [orders] paid orders of the day's book whose every payment the wallet sees, with
 * [ordersZec] received for them that day (each order's own share of a transaction that paid
 * several); [other] payments received that day that pay no order (or the parts of one that the
 * book lists as unmatched: another shop's share, or what its order memos leave unnamed),
 * with [otherZec]; [missing] paid orders with a payment the wallet no longer sees (none expected).
 */
data class CashierReconciliation(
    val orders: Int = 0,
    val ordersZec: BigDecimal = BigDecimal.ZERO,
    val other: Int = 0,
    val otherZec: BigDecimal = BigDecimal.ZERO,
    val missing: Int = 0,
)

object CashierReconcile {
    /**
     * [book], the day's book of [date] ([CashierDay.book]), against [entries], what the viewing key
     * sees. A payment is the day's when it was mined between that local midnight and the next in
     * [zone]; an unmined one is left out until it is mined. A transaction listed twice counts once.
     * An order paid in parts (its remainder included) is one paid order.
     */
    fun of(book: CashierBook, entries: List<MemoJournalEntry>, date: LocalDate, zone: ZoneId): CashierReconciliation {
        val seen = minedIncoming(entries)
        val from = CashierDay.start(date, zone)
        val to = CashierDay.end(date, zone)
        val today = seen.values.filter { it.timestamp in from until to }
        val paid = book.orders.filter { it.settled }
        // an extra note still unmined next to the mined payments that paid an order is not counted yet
        val (complete, missing) = paid.partition { state -> state.payments.filter { it.confirmed }.all { it.txId in seen } }
        // a mined payment whose block time is not known yet (0) is the day's, as the day's totals
        // count it (CashierZReport), so the paid orders and their ZEC agree with those totals
        val todayTx = seen.values.filter { it.timestamp <= 0 || it.timestamp in from until to }.map { it.txId }.toSet()
        val orderTx = book.orders.flatMap { state -> state.payments.map { it.txId } }.toSet()
        // each paid order's own share of the day's transactions: a transaction that also pays an
        // order still short counts only with what it brought the paid ones
        val forOrders = complete.flatMap { state -> state.payments.filter { it.confirmed && it.txId in todayTx } }
        // a transaction that pays no order of the book counts whole; one that does, only with the
        // parts the book lists as unmatched: another shop's or an unknown code's share, and what
        // its order memos left unnamed ([CashierMatch.unnamed])
        val unmatchedOf = book.unmatched.groupBy { it.txId }
            .mapValues { (_, parts) -> parts.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount } }
        val other = today.mapNotNull { entry ->
            if (entry.txId !in orderTx) entry.amount else unmatchedOf[entry.txId]?.takeIf { it.signum() > 0 }
        }
        val ordersZec = forOrders.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount }
        val otherZec = other.fold(BigDecimal.ZERO) { acc, zec -> acc + zec }
        return CashierReconciliation(complete.size, ordersZec, other.size, otherZec, missing.size)
    }

    // each incoming transaction once, by txid, only once mined: one listed unmined in any copy is
    // not counted yet, as the cashier does not call it paid ([CashierMatch])
    private fun minedIncoming(entries: List<MemoJournalEntry>): Map<String, MemoJournalEntry> =
        entries.filter { it.incoming }
            .groupBy { it.txId }
            .filterValues { copies -> copies.all { it.minedHeight != null } }
            .mapValues { (_, copies) -> copies.maxBy { it.minedHeight ?: 0L } }

}
