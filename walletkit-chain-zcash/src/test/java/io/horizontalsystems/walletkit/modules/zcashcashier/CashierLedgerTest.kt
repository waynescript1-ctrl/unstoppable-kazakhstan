package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class CashierLedgerTest {
    private val rate = BigDecimal("243517.89")
    private val ledger = CashierLedger().withShop("  Dukeni-Almaty ")

    @Test
    fun theShopIsKeptAsTheMemoNeedsIt() {
        assertEquals("dukeni-almaty", ledger.shop)
    }

    @Test
    fun orderNumbersCountUp() {
        val (one, first) = ledger.issue(BigDecimal("1250.5"), rate, "7KQ2M9XD", NOW)!!
        val (two, second) = one.issue(BigDecimal("100"), rate, "05VA0QHP", NOW + 5)!!
        assertEquals(listOf(1, 2), listOf(first.number, second.number))
        assertEquals(3, two.nextNumber)
        assertEquals(0, BigDecimal("0.00513515").compareTo(first.amountZec))
        assertEquals(NOW + CashierLedger.TTL_SECONDS, first.expiresAt)
        assertEquals("AQ1|dukeni-almaty|7KQ2M9XD|#1 1250.5 KZT", first.memo)
    }

    @Test
    fun noOrderWithoutAShopARateOrAnAmount() {
        assertNull(CashierLedger().issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW))
        assertNull(CashierLedger().withShop("Bad Shop").issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW))
        assertNull(ledger.issue(BigDecimal("100"), BigDecimal.ZERO, "7KQ2M9XD", NOW))
        assertNull(ledger.issue(BigDecimal.ZERO, rate, "7KQ2M9XD", NOW))
        assertNull(ledger.issue(BigDecimal("100000000.01"), rate, "7KQ2M9XD", NOW))
        assertNull(ledger.issue(BigDecimal("100"), rate, "not-a-code", NOW))
    }

    @Test
    fun aCodeIsNeverUsedTwice() {
        val (one, _) = ledger.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW)!!
        assertNull(one.issue(BigDecimal("200"), rate, "7KQ2M9XD", NOW))
    }

    @Test
    fun pruningKeepsTheCounter() {
        val (one, _) = ledger.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW)!!
        val pruned = one.prune(NOW + 1)
        assertEquals(0, pruned.orders.size)
        assertEquals(2, pruned.nextNumber)
    }

    @Test
    fun jsonRoundTripKeepsEveryDigit() {
        val (one, _) = ledger.issue(BigDecimal("99999999.99"), rate, "7KQ2M9XD", NOW)!!
        val decoded = CashierLedgerJson.decode(CashierLedgerJson.encode(one))
        assertEquals(one, decoded)
    }

    @Test
    fun aDamagedOrForeignFileIsNotRead() {
        assertNull(CashierLedgerJson.decode(""))
        assertNull(CashierLedgerJson.decode("{"))
        assertNull(CashierLedgerJson.decode("[]"))
        assertNull(CashierLedgerJson.decode("""{"version":2,"shop":"a","nextNumber":1,"orders":[]}"""))
        assertNull(CashierLedgerJson.decode("""{"version":1,"shop":"a","nextNumber":1,"orders":[{"number":1}]}"""))
        assertNotNull(CashierLedgerJson.decode("""{"version":1,"shop":"a","nextNumber":1,"orders":[]}"""))
    }

    private companion object {
        const val NOW = 1_766_000_000L
    }
}
