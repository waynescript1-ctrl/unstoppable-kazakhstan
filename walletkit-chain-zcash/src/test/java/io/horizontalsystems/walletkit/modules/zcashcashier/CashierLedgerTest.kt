package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashmemojournal.MemoJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class CashierLedgerTest {
    private val rate = BigDecimal("243517.89")
    private val ledger = CashierLedger().withShop("  Dukeni-Almaty ")

    @Test
    fun theShopIsKeptAsTheMemoNeedsIt() {
        assertEquals("dukeni-almaty", ledger.shop)
    }

    @Test
    fun renamingTheShopKeepsOlderOrdersPaidUnderTheirOwnName() {
        val (one, before) = ledger.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT)!!
        val (renamed, after) = one.withShop("dukeni-astana").issue(BigDecimal("200"), rate, "05VA0QHP", NOW + 5, HEIGHT)!!
        assertEquals(listOf("dukeni-almaty", "dukeni-astana"), listOf(before.shop, after.shop))
        // the customer still pays the QR shown before the rename: it pays that order, not "another shop"
        val entry = MemoJournal.entry("tx", HEIGHT + 1, NOW + 30, before.amountZec, listOf(before.memo))
        val book = CashierMatch.book(renamed.orders, listOf(entry), renamed.shop, NOW + 60, since = NOW, tipHeight = HEIGHT + 2)
        assertEquals(OrderStatus.Paid, book.orders.single { it.order.number == 1 }.status)
        assertTrue(book.unmatched.isEmpty())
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
    fun ordersOlderThan35DaysAreDroppedAsBefore() {
        val (one, _) = ledger.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT)!!
        val (two, _) = one.issue(BigDecimal("100"), rate, "05VA0QHP", NOW + 40 * DAY, HEIGHT)!!
        assertEquals(listOf(2), two.pruneAt(NOW + 40 * DAY).orders.map { it.number })
        assertEquals(listOf(1, 2), two.pruneAt(NOW + 30 * DAY).orders.map { it.number })
        assertFalse(two.clockLooksAhead(NOW + 40 * DAY))
    }

    @Test
    fun aClockThatJumpedFarAheadDropsNoOrder() {
        val (one, _) = ledger.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT)!!
        val (two, _) = one.issue(BigDecimal("100"), rate, "05VA0QHP", NOW + DAY, HEIGHT)!!
        // a year ahead: pruning by this clock would drop every order
        assertTrue(two.clockLooksAhead(NOW + 365 * DAY))
        assertEquals(two, two.pruneAt(NOW + 365 * DAY))
        // up to 35 days after the newest order is still trusted
        assertFalse(two.clockLooksAhead(NOW + DAY + CashierLedger.CLOCK_JUMP_SECONDS))
        assertFalse(CashierLedger().clockLooksAhead(NOW + 365 * DAY))
    }

    @Test
    fun aClockFortyDaysAheadDropsNoOrder() {
        // between the 35 days orders are kept and the old 60-day guard: everything used to go
        val (one, _) = ledger.issue(BigDecimal("100"), rate, "7KQ2M9XD", NOW, HEIGHT)!!
        val (two, _) = one.issue(BigDecimal("100"), rate, "05VA0QHP", NOW + DAY, HEIGHT)!!
        assertTrue(two.clockLooksAhead(NOW + DAY + 40 * DAY))
        assertEquals(listOf(1, 2), two.pruneAt(NOW + DAY + 40 * DAY).orders.map { it.number })
        // the newest order is never pruned: at exactly 35 days it is still kept
        assertEquals(listOf(2), two.pruneAt(NOW + DAY + CashierLedger.KEEP_SECONDS).orders.map { it.number })
    }

    @Test
    fun jsonRoundTripKeepsEveryDigit() {
        val (one, _) = ledger.issue(BigDecimal("99999999.99"), rate, "7KQ2M9XD", NOW, HEIGHT)!!
        val decoded = CashierLedgerJson.decode(CashierLedgerJson.encode(one))
        assertEquals(one, decoded)
    }

    @Test
    fun aLedgerSavedInOnePhoneLanguageIsReadTheSameInAnother() {
        // the file outlives a change of the phone's language: amounts must not be written with its decimal comma
        val (one, _) = ledger.withMinimum("100.5")!!.issue(BigDecimal("1250.5"), rate, "7KQ2M9XD", NOW, HEIGHT)!!
        val default = Locale.getDefault()
        val saved = try {
            Locale.setDefault(Locale.forLanguageTag("ru"))
            CashierLedgerJson.encode(one)
        } finally {
            Locale.setDefault(default)
        }
        assertTrue(saved, saved.contains("\"1250.5\""))
        assertEquals(saved, CashierLedgerJson.encode(one))
        val read = try {
            Locale.setDefault(Locale.forLanguageTag("ar"))
            CashierLedgerJson.decode(saved)
        } finally {
            Locale.setDefault(default)
        }
        assertEquals(one, read)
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
        const val DAY = 86_400L
    }
}
