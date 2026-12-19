package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import kotlin.random.Random

/**
 * [CashierMatch.state] over seeded random payment sets: orders with and without an issue height
 * at three rates, up to four payments each mined or not, in blocks before and after expiry, with
 * amounts a few zatoshi either side of the half-tenge tolerance, some shared with another order.
 * Each test runs the same 4000 cases; a failure names its seed so it can be replayed.
 */
class CashierMatchPropertyTest {
    private data class Case(val seed: Int, val order: ShopOrder, val payments: List<OrderPayment>, val tip: Long) {
        val state: OrderState = CashierMatch.state(order, payments, NOW, tip)
        val tolerance: BigDecimal = CashierAmount.tolerance(order.rateKztPerZec)
    }

    private fun zat(n: Long) = BigDecimal.valueOf(n, 8)

    private fun case(seed: Int): Case {
        val random = Random(seed)
        val rate = RATES[random.nextInt(RATES.size)]
        val amountZat = random.nextLong(1_000, 10_000_000)
        val amountZec = zat(amountZat)
        val legacy = random.nextInt(5) == 0
        val order = ShopOrder(
            1, SHOP, "7KQ2M9XD", CashierAmount.kztFor(amountZec, rate), rate, amountZec,
            ISSUED, ISSUED + EXPIRY_SECONDS, if (legacy) null else HEIGHT,
        )
        val toleranceZat = CashierAmount.tolerance(rate).movePointRight(8).toLong()
        val count = random.nextInt(5)
        val payments = (0 until count).map { i -> payment(random, i, amountZat, toleranceZat, count) }
        val tip = HEIGHT + random.nextLong(0, 40)
        return Case(seed, order, payments, maxOf(tip, payments.mapNotNull { it.minedHeight }.maxOrNull() ?: tip))
    }

    // one payment: the whole invoice, a part of it, or the rest, each nudged a few zatoshi around the tolerance
    private fun payment(random: Random, i: Int, amountZat: Long, toleranceZat: Long, count: Int): OrderPayment {
        val base = when (random.nextInt(3)) {
            0 -> amountZat
            1 -> amountZat / count
            else -> random.nextLong(1, amountZat)
        }
        val nudge = listOf(0L, toleranceZat, -toleranceZat, toleranceZat + 1, -toleranceZat - 1, 1L, -1L)[random.nextInt(7)]
        val mined = random.nextInt(4) != 0
        val height = if (mined) HEIGHT + random.nextLong(1, 30) else null
        val time = if (height != null) ISSUED + (height - HEIGHT) * BLOCK_SECONDS else 0L
        return OrderPayment("tx$i", SHOP, "7KQ2M9XD", zat(maxOf(1L, base + nudge)), mined, time, height, shared = random.nextInt(12) == 0)
    }

    private fun forEachCase(check: (Case) -> Unit) = (1..CASES).forEach { check(case(it)) }

    @Test
    fun aMinedPaymentAddedNeverTurnsPaidIntoUnderpaid() = forEachCase { c ->
        if (c.state.status != OrderStatus.Paid && c.state.status != OrderStatus.Overpaid) return@forEachCase
        val extra = OrderPayment("more", SHOP, c.order.code, zat(1 + c.seed % 1000L), true, ISSUED + 10, HEIGHT + 2)
        val after = CashierMatch.state(c.order, c.payments + extra, NOW, c.tip).status
        assertTrue("seed ${c.seed}: $after", after == OrderStatus.Paid || after == OrderStatus.Overpaid)
    }

    @Test
    fun aSettledOrderIsCoveredByMinedPaymentsThatReachTheInvoice() = forEachCase { c ->
        if (!c.state.settled) return@forEachCase
        val covering = CashierMatch.covering(c.order, c.state.payments)
        assertTrue("seed ${c.seed}", covering != null && covering.all { it.confirmed })
        val sum = covering!!.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount }
        assertTrue("seed ${c.seed}", sum >= c.order.amountZec - c.tolerance)
        // an unmined note on top never takes it back
        val unmined = OrderPayment("later", SHOP, c.order.code, zat(7), false, 0, null)
        assertTrue("seed ${c.seed}", CashierMatch.state(c.order, c.payments + unmined, NOW, c.tip).settled)
    }

    @Test
    fun onceCoveredTheOrderIsLateExactlyWhenTheCompletingPaymentCameAfterExpiry() = forEachCase { c ->
        val covering = CashierMatch.covering(c.order, c.state.payments) ?: return@forEachCase
        val expiry = c.order.expiryHeight
        val expected = if (expiry == null) {
            covering.any { it.timestamp > c.order.expiresAt }
        } else {
            covering.last().minedHeight!! > expiry
        }
        assertEquals("seed ${c.seed}", expected, c.state.late)
    }

    @Test
    fun theExtraToGiveBackIsPositiveAndOnlyForASettledOrderWithEveryPaymentMined() = forEachCase { c ->
        val extra = CashierRefund.extra(c.state) ?: return@forEachCase
        assertTrue("seed ${c.seed}", extra.signum() > 0)
        assertTrue("seed ${c.seed}", c.state.settled && c.state.payments.all { it.confirmed } && !c.state.paidTogether)
        assertEquals("seed ${c.seed}", OrderStatus.Overpaid, c.state.status)
        assertEquals("seed ${c.seed}", 0, (c.state.paid - c.order.amountZec).compareTo(extra))
    }

    @Test
    fun theRemainderAndWhatCameInAddUpToTheInvoice() = forEachCase { c ->
        val missing = CashierRemainder.missing(c.state)
        val expectRemainder = c.state.status == OrderStatus.Underpaid && !c.state.paidTogether
        assertEquals("seed ${c.seed}", expectRemainder, missing != null)
        if (missing != null) {
            assertEquals("seed ${c.seed}", 0, (missing + c.state.paid).compareTo(c.order.amountZec))
            assertTrue("seed ${c.seed}", missing > c.tolerance)
        }
    }

    private companion object {
        const val CASES = 4000
        const val SHOP = "dukeni-almaty"
        const val ISSUED = 1_766_000_000L
        const val NOW = ISSUED + 3_600
        const val HEIGHT = 3_000_000L
        const val BLOCK_SECONDS = 75L
        const val EXPIRY_SECONDS = CashierLedger.EXPIRY_BLOCKS * BLOCK_SECONDS
        val RATES = listOf(BigDecimal("250000"), BigDecimal("123456.78"), BigDecimal("310000"))
    }
}
