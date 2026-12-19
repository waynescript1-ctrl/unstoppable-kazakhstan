package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** docs/CASHIER.md#matching: the cashier reads every incoming payment since its oldest order, not the journal's newest 1 000 rows. */
class CashierJournalTest {
    private fun order(issuedAt: Long) =
        ShopOrder(1, "dukeni-almaty", "7KQ2M9XD", BigDecimal("100"), BigDecimal("250000"), BigDecimal("0.0004"), issuedAt, issuedAt + 900, 3_000_000)

    @Test
    fun paymentsAreReadFromBeforeTheOldestOrder() {
        val oldest = NOW - 30 * DAY
        assertEquals(oldest - CashierJournal.MARGIN_SECONDS, CashierJournal.since(listOf(order(NOW - DAY), order(oldest)), NOW))
        // no order: today's payments without an order are still read
        assertEquals(NOW - CashierJournal.MARGIN_SECONDS, CashierJournal.since(emptyList(), NOW))
        // a clock moved back before the orders: read from the clock's day too
        assertEquals(NOW - 10 * DAY - CashierJournal.MARGIN_SECONDS, CashierJournal.since(listOf(order(NOW)), NOW - 10 * DAY))
    }

    @Test
    fun anIncomingPaymentIsReadHoweverManyRowsTheWalletHas() {
        val since = NOW - 30 * DAY
        assertTrue(CashierJournal.wanted(incoming = true, minedHeight = 100, timestamp = since, since = since))
        assertTrue(CashierJournal.wanted(incoming = true, minedHeight = 100, timestamp = NOW, since = since))
        // unmined, or a mined one whose time is unknown: read, never dropped by its time
        assertTrue(CashierJournal.wanted(incoming = true, minedHeight = null, timestamp = 0, since = since))
        assertTrue(CashierJournal.wanted(incoming = true, minedHeight = 100, timestamp = 0, since = since))
    }

    @Test
    fun outgoingAndOlderTransactionsAreNotRead() {
        val since = NOW - 30 * DAY
        assertFalse(CashierJournal.wanted(incoming = false, minedHeight = 100, timestamp = NOW, since = since))
        assertFalse(CashierJournal.wanted(incoming = false, minedHeight = null, timestamp = NOW, since = since))
        assertFalse(CashierJournal.wanted(incoming = true, minedHeight = 100, timestamp = since - 1, since = since))
    }

    private companion object {
        const val NOW = 1_766_000_000L
        const val DAY = 86_400L
    }
}
