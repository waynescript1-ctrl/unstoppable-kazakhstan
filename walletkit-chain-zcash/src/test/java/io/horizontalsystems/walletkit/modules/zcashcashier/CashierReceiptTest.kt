package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId
import java.util.Locale

class CashierReceiptTest {
    private val address = "u1shopaddressthatmustneverbeonareceipt0000000000000000000000000000"
    private val order = ShopOrder(
        42, "dukeni-almaty", "7KQ2M9XD", BigDecimal("1500"), BigDecimal("250000"), BigDecimal("0.006"),
        issuedAt = 0, expiresAt = 900, issuedHeight = 100, item = "Шұбат 1 л",
    )
    private val txId = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90"
    private val words = CashierReceipt.Words(
        title = "Receipt",
        order = { "Order #$it" },
        paid = { "Paid: $it" },
        transaction = { "Transaction: $it" },
        mined = { "Mined: $it" },
    )
    private val utc = ZoneId.of("UTC")

    private fun payment(confirmed: Boolean = true, id: String = txId, amount: String = "0.006", shared: Boolean = false) =
        OrderPayment(id, order.shop, order.code, BigDecimal(amount), confirmed, if (confirmed) 1_766_131_500L else 0, if (confirmed) 105L else null, shared)

    private fun text(state: OrderState) = CashierReceipt.text(state, words, { "${it.toPlainString()} ₸" }, { "${it.toPlainString()} ZEC" }, utc)

    @Test
    fun aMinedPaymentGivesTheBuyerAReceipt() {
        val state = CashierMatch.state(order, listOf(payment()), 0, tipHeight = 105)
        assertEquals(
            listOf(
                "Receipt · dukeni-almaty",
                "Order #42 · Шұбат 1 л",
                "1500 ₸ · 0.006 ZEC",
                "Paid: 0.006 ZEC",
                "Transaction: a1b2c3d4…6d7e8f90",
                "Mined: 19.12.2025 08:05",
            ).joinToString("\n"),
            text(state),
        )
    }

    @Test
    fun anOrderWithoutAProductHasNoEmptyProductPart() {
        // a typed amount: the order line is the number alone, with no dangling separator
        val typed = order.copy(item = null)
        val lines = text(CashierMatch.state(typed, listOf(payment()), 0, tipHeight = 105))!!.lines()
        assertEquals("Order #42", lines[1])
        assertTrue(lines.none { it.endsWith(" · ") || it.endsWith("·") })
    }

    @Test
    fun eachTransactionIsFollowedByTheBlockThatMinedIt() {
        val withBlock = CashierReceipt.Words(
            title = "Receipt",
            order = { "Order #$it" },
            paid = { "Paid: $it" },
            transaction = { "Transaction: $it" },
            mined = { "Mined: $it" },
            block = { "Block: $it" },
        )
        val second = "ffeeddccbbaa99887766554433221100ffeeddccbbaa99887766554433221100"
        val later = payment(id = second).copy(minedHeight = 107L)
        val state = CashierMatch.state(order, listOf(payment(), later), 0, tipHeight = 107)
        val lines = CashierReceipt.text(state, withBlock, { "${it.toPlainString()} ₸" }, { "${it.toPlainString()} ZEC" }, utc)!!.lines()
        assertEquals(
            listOf("Transaction: a1b2c3d4…6d7e8f90", "Block: 105", "Transaction: ffeeddcc…33221100", "Block: 107"),
            lines.filter { it.startsWith("Transaction") || it.startsWith("Block") },
        )
        // the line of each transaction comes right before its block
        assertEquals(lines.indexOf("Transaction: a1b2c3d4…6d7e8f90") + 1, lines.indexOf("Block: 105"))
    }

    @Test
    fun theReceiptCarriesNoAddressNoMemoAndNoCode() {
        val receipt = text(CashierMatch.state(order, listOf(payment()), 0, tipHeight = 105))!!
        assertFalse(receipt.contains(address))
        assertFalse(receipt.contains("u1"))
        assertFalse(receipt.contains("zcash:"))
        assertFalse(receipt.contains(order.memo))
        assertFalse(receipt.contains("AQ1"))
        assertFalse(receipt.contains(order.code))
        assertFalse(receipt.contains(txId))
    }

    @Test
    fun noReceiptBeforeThePaymentIsMinedOrWhileUnderpaid() {
        assertNull(text(CashierMatch.state(order, emptyList(), 0, tipHeight = 101)))
        assertNull(text(CashierMatch.state(order, listOf(payment(confirmed = false)), 0, tipHeight = 101)))
        assertNull(text(CashierMatch.state(order, listOf(payment(amount = "0.003")), 0, tipHeight = 105)))
    }

    @Test
    fun noReceiptForAPaymentSharedWithOtherOrders() {
        val state = CashierMatch.state(order, listOf(payment(shared = true)), 0, tipHeight = 105)
        assertFalse(CashierReceipt.available(state))
        assertNull(text(state))
    }

    @Test
    fun anOverpaidOrderListsEveryTransactionAndWhatWasPaid() {
        val second = "ffeeddccbbaa99887766554433221100ffeeddccbbaa99887766554433221100"
        val state = CashierMatch.state(order, listOf(payment(), payment(id = second)), 0, tipHeight = 105)
        assertTrue(CashierReceipt.available(state))
        val lines = text(state)!!.lines()
        assertTrue("Paid: 0.012 ZEC" in lines)
        assertTrue("Transaction: a1b2c3d4…6d7e8f90" in lines)
        assertTrue("Transaction: ffeeddcc…33221100" in lines)
    }

    @Test
    fun anOrderPaidInPartsListsBothPartsAndTheirSum() {
        val second = "ffeeddccbbaa99887766554433221100ffeeddccbbaa99887766554433221100"
        val state = CashierMatch.state(order, listOf(payment(amount = "0.004"), payment(id = second, amount = "0.002")), 0, tipHeight = 105)
        assertTrue(state.paidInParts)
        val lines = text(state)!!.lines()
        assertTrue("Paid: 0.006 ZEC" in lines)
        assertEquals(listOf("Transaction: a1b2c3d4…6d7e8f90", "Transaction: ffeeddcc…33221100"), lines.filter { it.startsWith("Transaction: ") })
    }

    @Test
    fun theTimeIsTheNewestPaymentsBlockTimeInTheGivenZone() {
        val second = "ffeeddccbbaa99887766554433221100ffeeddccbbaa99887766554433221100"
        // 08:05 UTC, then a payment mined two hours later
        val later = payment(id = second).copy(timestamp = 1_766_131_500L + 7_200, minedHeight = 107L)
        val state = CashierMatch.state(order, listOf(later, payment()), 0, tipHeight = 107)
        assertTrue("Mined: 19.12.2025 10:05" in text(state)!!.lines())
        val almaty = CashierReceipt.text(state, words, { "${it.toPlainString()} ₸" }, { "${it.toPlainString()} ZEC" }, ZoneId.of("Asia/Almaty"))!!
        assertEquals(1, almaty.lines().count { it.startsWith("Mined: ") })
        assertTrue("Mined: 19.12.2025 15:05" in almaty.lines())
    }

    @Test
    fun theMinedTimeIsInWesternDigitsWhateverThePhonesLanguage() {
        // a phone in Arabic or Persian has its own digits; the receipt's time stays as the QR reader expects
        val default = Locale.getDefault()
        try {
            for (language in listOf("ar", "fa", "kk")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                val lines = text(CashierMatch.state(order, listOf(payment()), 0, tipHeight = 105))!!.lines()
                assertTrue(language, "Mined: 19.12.2025 08:05" in lines)
            }
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test
    fun anExtraNoteNotMinedYetIsNotOnTheReceipt() {
        // it may still drop out: the receipt states only what is mined
        val extra = payment(confirmed = false, id = "ffeeddccbbaa99887766554433221100ffeeddccbbaa99887766554433221100", amount = "0.001")
        val state = CashierMatch.state(order, listOf(payment(), extra), 0, tipHeight = 105)
        assertTrue(CashierReceipt.available(state))
        val lines = text(state)!!.lines()
        assertTrue("Paid: 0.006 ZEC" in lines)
        assertEquals(listOf("Transaction: a1b2c3d4…6d7e8f90"), lines.filter { it.startsWith("Transaction") })
    }

    @Test
    fun aMinedPaymentWithoutABlockTimeGivesNoMinedLine() {
        // no "Mined: 01.01.1970": the time is left out rather than made up
        val state = CashierMatch.state(order, listOf(payment().copy(timestamp = 0)), 0, tipHeight = 105)
        val lines = text(state)!!.lines()
        assertTrue(lines.none { it.startsWith("Mined: ") })
        assertEquals("Transaction: a1b2c3d4…6d7e8f90", lines.last())
    }

    @Test
    fun aShortIdIsKeptWhole() {
        assertEquals("abc", CashierReceipt.shortTxId("abc"))
        assertEquals("0123456789abcdefg", CashierReceipt.shortTxId("0123456789abcdefg"))
        assertEquals("01234567…abcdefgh", CashierReceipt.shortTxId("0123456789abcdefgh"))
    }
}
