package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * The hour of the price-jump rule ends at the same second for every caller. The cashier screen
 * takes one rate for the amount line (preview), the product buttons and the issue itself: the
 * price when [CashierRate.usable], unless [CashierRateJump.jumped] against the ledger's orders
 * (`usableRate` in the view model, read, not run here). Up to and including one hour after the
 * last order a thousandfold price gives no ZEC amount, no product sale and no invoice, and the
 * screen says the price jumped; a second later all three take it alike.
 */
class CashierRateJumpCallersTest {
    private val rate = BigDecimal("250000")
    private val jumped = rate * BigDecimal(1000)
    private val issued = CashierLedger(shop = "dukeni-almaty").issue(BigDecimal("5000"), rate, "7KQ2M9XD", LAST, HEIGHT)!!.first

    // the rate the view model uses at [now] for a price dated [now]
    private fun rateAt(now: Long): BigDecimal? =
        CashierRate.usable(jumped, now, now, tengeRateUsable = true)?.takeUnless { CashierRateJump.jumped(it, issued.orders, now) }

    private fun screenSaysJumped(now: Long) =
        CashierRate.usable(jumped, now, now, tengeRateUsable = true)?.let { CashierRateJump.jumped(it, issued.orders, now) } == true

    @Test
    fun withinTheHourEveryCallerRefusesTheJumpedPrice() {
        for (now in listOf(LAST + 1, LAST + CashierRateJump.WINDOW_SECONDS - 1, LAST + CashierRateJump.WINDOW_SECONDS)) {
            // no rate: the product buttons and the issue need one
            val used = rateAt(now)
            assertNull("$now", used)
            assertTrue("$now", screenSaysJumped(now))
            // the amount line: no ZEC amount, so no issue button
            assertNull("$now", CashierAmount.preview("5000", 0, used).zec)
        }
    }

    @Test
    fun aSecondAfterTheHourEveryCallerTakesItAlike() {
        val now = LAST + CashierRateJump.WINDOW_SECONDS + 1
        val used = rateAt(now)
        assertNotNull(used)
        assertFalse(screenSaysJumped(now))
        val zec = CashierAmount.preview("5000", 0, used).zec
        assertNotNull(zec)
        assertTrue(CashierAmount.sellable(BigDecimal("5000"), 0, null, used))
        val order = issued.issue(BigDecimal("5000"), used!!, "05VA0QHP", now, HEIGHT + 50)!!.second
        // the invoice is for the ZEC amount the amount line showed
        assertEquals(0, zec!!.compareTo(order.amountZec))
    }

    @Test
    fun theNewOrderIsTheNextHoursReference() {
        val now = LAST + CashierRateJump.WINDOW_SECONDS + 1
        val next = issued.issue(BigDecimal("5000"), rateAt(now)!!, "05VA0QHP", now, HEIGHT + 50)!!.first
        // the old rate is now a thousandfold fall from the newest order: refused for the next hour
        assertTrue(CashierRateJump.jumped(rate, next.orders, now + 60))
        assertFalse(CashierRateJump.jumped(rate, next.orders, now + CashierRateJump.WINDOW_SECONDS + 1))
    }

    private companion object {
        const val LAST = 1_766_000_000L
        const val HEIGHT = 3_000_000L
    }
}
