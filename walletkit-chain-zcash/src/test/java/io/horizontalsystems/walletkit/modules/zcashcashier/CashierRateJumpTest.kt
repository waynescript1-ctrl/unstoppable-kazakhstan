package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

class CashierRateJumpTest {
    private val rate = BigDecimal("250000")

    private fun order(number: Int, rate: BigDecimal, issuedAt: Long) = ShopOrder(
        number = number,
        shop = "dukeni-almaty",
        code = "05VA0QHP",
        amountKzt = BigDecimal("2500"),
        rateKztPerZec = rate,
        amountZec = BigDecimal("0.01"),
        issuedAt = issuedAt,
        expiresAt = issuedAt + 900,
    )

    private val recent = listOf(order(1, rate, NOW - 600))

    @Test
    fun aThousandfoldRiseWithinAnHourOfAnOrderIsRefused() {
        assertTrue(CashierRateJump.jumped(rate * BigDecimal(1000), recent, NOW))
    }

    @Test
    fun aThousandfoldFallWithinAnHourOfAnOrderIsRefused() {
        assertTrue(CashierRateJump.jumped(rate.divide(BigDecimal(1000)), recent, NOW))
    }

    @Test
    fun aChangeOfUpToTwofoldEitherWayIsUsed() {
        assertFalse(CashierRateJump.jumped(rate * BigDecimal("1.9"), recent, NOW))
        assertFalse(CashierRateJump.jumped(rate.divide(BigDecimal("1.9"), 8, RoundingMode.HALF_UP), recent, NOW))
        assertFalse(CashierRateJump.jumped(rate * BigDecimal(2), recent, NOW))
        assertFalse(CashierRateJump.jumped(rate.divide(BigDecimal(2)), recent, NOW))
        assertTrue(CashierRateJump.jumped(rate * BigDecimal("2.01"), recent, NOW))
        assertTrue(CashierRateJump.jumped(rate.divide(BigDecimal("2.01"), 8, RoundingMode.HALF_UP), recent, NOW))
    }

    @Test
    fun withoutAnOrderAnyPriceIsUsedAsBefore() {
        assertFalse(CashierRateJump.jumped(rate * BigDecimal(1000), emptyList(), NOW))
    }

    @Test
    fun anOrderOlderThanAnHourIsNotAReference() {
        val old = listOf(order(1, rate, NOW - CashierRateJump.WINDOW_SECONDS - 1))
        assertFalse(CashierRateJump.jumped(rate * BigDecimal(1000), old, NOW))
        // the hour's last second still counts
        val edge = listOf(order(1, rate, NOW - CashierRateJump.WINDOW_SECONDS))
        assertTrue(CashierRateJump.jumped(rate * BigDecimal(1000), edge, NOW))
    }

    @Test
    fun theNewestOrderOfTheHourIsTheReference() {
        // the price fell to under a third over the hour, in two orders: the newest one counts
        val lower = BigDecimal("75000")
        val orders = listOf(order(1, rate, NOW - 3000), order(2, lower, NOW - 60))
        assertFalse(CashierRateJump.jumped(lower, orders, NOW))
        assertTrue(CashierRateJump.jumped(rate, orders, NOW))
    }

    private companion object {
        const val NOW = 1_766_200_000L
    }
}
