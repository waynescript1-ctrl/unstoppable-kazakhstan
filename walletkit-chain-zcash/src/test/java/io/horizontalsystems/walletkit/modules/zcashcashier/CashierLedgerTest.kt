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
        val (one, first) = ledger.issue(BigDecimal("1250.5"), rate, "7KQ2M9XD", NOW, HEIGHT)!!
        val (two, second) = one.issue(BigDecimal("100"), rate, "05VA0QHP", NOW + 5, HEIGHT)!!
        assertEquals(listOf(1, 2), listOf(first.number, second.number))
        assertEquals(3, two.nextNumber)
        assertEquals(0, BigDecimal("0.00513515").compareTo(first.amountZec))
        assertEquals(NOW + CashierLedger.TTL_SECONDS, first.expiresAt)
        assertEquals("AQ1|dukeni-almaty|7KQ2M9XD|#1 1250.5 KZT", first.memo)
    }

    @Test
    fun noOrderWithoutAShopARateOrAnAmount() {
        assertNull(CashierLedger().issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT))
        assertNull(CashierLedger().withShop("Bad Shop").issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT))
        assertNull(ledger.issue(BigDecimal("100"), BigDecimal.ZERO, "7KQ2M9XD", NOW, HEIGHT))
        assertNull(ledger.issue(BigDecimal.ZERO, rate, "7KQ2M9XD", NOW, HEIGHT))
        assertNull(ledger.issue(BigDecimal("100000000.01"), rate, "7KQ2M9XD", NOW, HEIGHT))
        assertNull(ledger.issue(BigDecimal("100"), rate, "not-a-code", NOW, HEIGHT))
    }

    @Test
    fun anOrderKeepsTheBlockHeightOfIssueAndExpiresTwelveBlocksLater() {
        val (_, order) = ledger.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT)!!
        assertEquals(HEIGHT, order.issuedHeight)
        assertEquals(HEIGHT + 12, order.expiryHeight)
        // 12 blocks at Zcash's 75-second target are the 15 minutes the clock estimate says
        assertEquals(CashierLedger.TTL_SECONDS, CashierLedger.EXPIRY_BLOCKS * 75)
    }

    @Test
    fun noOrderWithoutABlockHeight() {
        assertNull(ledger.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, 0))
        assertNull(ledger.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, -1))
    }

    @Test
    fun aCodeIsNeverUsedTwice() {
        val (one, _) = ledger.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT)!!
        assertNull(one.issue(BigDecimal("200"), rate, "7KQ2M9XD", NOW, HEIGHT))
    }

    @Test
    fun pruningKeepsTheCounter() {
        val (one, _) = ledger.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT)!!
        val pruned = one.prune(NOW + 1)
        assertEquals(0, pruned.orders.size)
        assertEquals(2, pruned.nextNumber)
    }

    @Test
    fun jsonRoundTripKeepsEveryDigit() {
        val (one, _) = ledger.issue(BigDecimal("99999999.99"), rate, "7KQ2M9XD", NOW, HEIGHT)!!
        val decoded = CashierLedgerJson.decode(CashierLedgerJson.encode(one))
        assertEquals(one, decoded)
    }

    @Test
    fun aLedgerSavedBeforeHeightsWereKeptIsStillRead() {
        val old = """{"version":1,"shop":"a","nextNumber":2,"orders":[{"number":1,"shop":"a","code":"7KQ2M9XD",""" +
            """"amountKzt":"100","rateKztPerZec":"250000","amountZec":"0.0004","issuedAt":$NOW,"expiresAt":${NOW + 900}}]}"""
        val order = CashierLedgerJson.decode(old)!!.orders.single()
        assertNull(order.issuedHeight)
        assertNull(order.expiryHeight)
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
        const val HEIGHT = 3_000_000L
    }
}
