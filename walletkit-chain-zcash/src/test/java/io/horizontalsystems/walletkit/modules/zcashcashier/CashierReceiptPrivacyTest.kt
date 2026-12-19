package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier
import java.math.BigDecimal
import java.time.ZoneId

/**
 * What the buyer's receipt may say, field by field. The receipt is shown on the order card, shared
 * as text and shown as a QR code of that same text, so this one builder decides all three. Allowed:
 * the shop's name and the product the shop typed, the order number, the invoice in tenge and ZEC,
 * the tip, what was paid, each transaction id as its first and last 8 characters, with the screen's
 * words the height of the block that mined it, and the block time. Nothing else of the order or its
 * payments reaches it: no memo, invoice code, rate, the order's own heights (issue, expiry), the
 * payment's own shop and code, or the rest of a transaction id. The builder is given no
 * address or key at all, and the classes it reads have none.
 */
class CashierReceiptPrivacyTest {
    private val txA = "370056eb6f69982de8c9bcd8a1bc68fa9a04a678ace6eabbf1c423064464b370"
    private val txB = "ffeeddccbbaa99887766554433221100ffeeddccbbaa99887766554433221100"
    private val minedAt = 1_797_710_280L // 19.12.2026 19:58 UTC
    private val tip = 4_763_300L

    private val order = ShopOrder(
        10, "dukeni-almaty", "VHCV4E44", BigDecimal("150"), BigDecimal("307914"), BigDecimal("0.00048715"),
        issuedAt = 1_797_710_000L, expiresAt = 1_797_710_900L, issuedHeight = 4_763_200L,
    )
    private val words = CashierReceipt.Words(
        title = "Receipt",
        order = { "Order #$it" },
        paid = { "Paid: $it" },
        transaction = { "Transaction: $it" },
        mined = { "Mined: $it" },
        tip = { "Tip: $it" },
    )
    private val utc = ZoneId.of("UTC")

    private fun payment(order: ShopOrder, txId: String = txA, height: Long = 4_763_205L) =
        OrderPayment(txId, order.shop, order.code, order.amountZec, true, minedAt, height)

    private fun receipt(order: ShopOrder, payments: List<OrderPayment>): List<String> {
        val state = CashierMatch.state(order, payments, order.issuedAt, tipHeight = tip)
        val text = CashierReceipt.text(state, words, { "${it.toPlainString()} ₸" }, { "${it.toPlainString()} ZEC" }, utc)
        assertNotNull(text)
        return text!!.lines()
    }

    @Test
    fun aPaidOrdersReceiptHasExactlyTheAllowedLines() {
        assertEquals(
            listOf(
                "Receipt · dukeni-almaty",
                "Order #10",
                "150 ₸ · 0.00048715 ZEC",
                "Paid: 0.00048715 ZEC",
                "Transaction: 370056eb…4464b370",
                "Mined: 19.12.2026 19:58",
            ),
            receipt(order, listOf(payment(order))),
        )
    }

    @Test
    fun anOrderPaidAfterExpiryGetsTheSameLinesAndNoMore() {
        val late = payment(order, height = order.expiryHeight!! + 5)
        assertTrue(CashierMatch.state(order, listOf(late), order.issuedAt, tipHeight = tip).late)
        assertEquals(receipt(order, listOf(payment(order))), receipt(order, listOf(late)))
    }

    @Test
    fun anOverpaidOrderWithATipAndAProductListsEachTransactionShortened() {
        val tipped = order.copy(amountKzt = BigDecimal("165"), item = "Шұбат 1 л", tipKzt = BigDecimal("15"))
        val state = CashierMatch.state(tipped, listOf(payment(tipped), payment(tipped, txId = txB)), tipped.issuedAt, tipHeight = tip)
        assertEquals(OrderStatus.Overpaid, state.status)
        assertEquals(
            listOf(
                "Receipt · dukeni-almaty",
                "Order #10 · Шұбат 1 л",
                "165 ₸ · 0.00048715 ZEC",
                "Tip: 15 ₸",
                "Paid: 0.00097430 ZEC",
                "Transaction: 370056eb…4464b370",
                "Transaction: ffeeddcc…33221100",
                "Mined: 19.12.2026 19:58",
            ),
            receipt(tipped, listOf(payment(tipped), payment(tipped, txId = txB))),
        )
    }

    @Test
    fun fieldsOffTheAllowedListDoNotChangeTheReceipt() {
        val base = receipt(order, listOf(payment(order)))
        val other = order.copy(
            code = "ZZZZ9999", rateKztPerZec = BigDecimal("1"), issuedAt = 1_797_709_000L,
            expiresAt = 1_797_709_900L, issuedHeight = 4_763_190L,
        )
        // the middle of the transaction id and the payment's height
        val middleChanged = txA.take(8) + "0".repeat(txA.length - 16) + txA.takeLast(8)
        assertEquals(base, receipt(other, listOf(payment(other, txId = middleChanged, height = 4_763_196L))))
    }

    @Test
    fun withTheBlockLineTheOnlyHeightsAreThoseOfThePaymentsBlocks() {
        // the words the cashier screen passes: a block line after each transaction
        val screenWords = CashierReceipt.Words(
            title = "Receipt",
            order = { "Order #$it" },
            paid = { "Paid: $it" },
            transaction = { "Transaction: $it" },
            mined = { "Mined: $it" },
            tip = { "Tip: $it" },
            block = { "Block: $it" },
        )
        val payments = listOf(payment(order), payment(order, txId = txB, height = 4_763_207L))
        val state = CashierMatch.state(order, payments, order.issuedAt, tipHeight = tip)
        val text = CashierReceipt.text(state, screenWords, { "${it.toPlainString()} ₸" }, { "${it.toPlainString()} ZEC" }, utc)!!
        assertEquals(
            listOf(
                "Receipt · dukeni-almaty",
                "Order #10",
                "150 ₸ · 0.00048715 ZEC",
                "Paid: 0.00097430 ZEC",
                "Transaction: 370056eb…4464b370",
                "Block: 4763205",
                "Transaction: ffeeddcc…33221100",
                "Block: 4763207",
                "Mined: 19.12.2026 19:58",
            ),
            text.lines(),
        )
        // not the order's issue or expiry height, nor the chain tip
        listOf(order.issuedHeight!!, order.expiryHeight!!, tip).forEach { assertFalse("$it on:\n$text", text.contains(it.toString())) }
    }

    @Test
    fun noMemoCodeFullTxidAddressOrKeyIsOnAnyReceipt() {
        val tipped = order.copy(item = "Шұбат 1 л", tipKzt = BigDecimal("15"))
        val receipts = listOf(
            receipt(order, listOf(payment(order))),
            receipt(order, listOf(payment(order, height = order.expiryHeight!! + 5))),
            receipt(tipped, listOf(payment(tipped), payment(tipped, txId = txB))),
        ).map { it.joinToString("\n") }
        val addressOrKey = Regex("""(u1|utest1|zs1|ztestsapling1|t1|t3|tm|uview1|uviewtest1|zxview|secret-extended-key)[0-9a-z]{6,}""")
        receipts.forEach { text ->
            listOf(order.memo, "AQ1", order.code, txA, txB, "zcash:", "307914", "4763").forEach {
                assertFalse("$it on:\n$text", text.contains(it))
            }
            assertFalse(text, addressOrKey.containsMatchIn(text))
        }
    }

    @Test
    fun theBuilderIsGivenNoAddressOrKey() {
        val fields = listOf(ShopOrder::class.java, OrderPayment::class.java, OrderState::class.java)
            .flatMap { cls ->
                cls.declaredFields.filterNot { it.isSynthetic || Modifier.isStatic(it.modifiers) }.map { "${cls.simpleName}.${it.name}" }
            }
            .toSet()
        assertEquals(
            setOf(
                "ShopOrder.number", "ShopOrder.shop", "ShopOrder.code", "ShopOrder.amountKzt", "ShopOrder.rateKztPerZec",
                "ShopOrder.amountZec", "ShopOrder.issuedAt", "ShopOrder.expiresAt", "ShopOrder.issuedHeight",
                "ShopOrder.item", "ShopOrder.tipKzt",
                "OrderPayment.txId", "OrderPayment.shop", "OrderPayment.code", "OrderPayment.amount",
                "OrderPayment.confirmed", "OrderPayment.timestamp", "OrderPayment.minedHeight", "OrderPayment.shared",
                "OrderState.order", "OrderState.status", "OrderState.paid", "OrderState.payments", "OrderState.late",
            ),
            fields,
        )
        val forbidden = Regex("(?i)address|key|ufvk|seed|spend|viewing|memo")
        assertTrue(fields.none { forbidden.containsMatchIn(it.substringAfter('.')) })
        val parameters = CashierReceipt::class.java.declaredMethods.single { it.name == "text" }.parameterTypes.map { it.simpleName }
        assertEquals(listOf("OrderState", "Words", "Function1", "Function1", "ZoneId"), parameters)
    }
}
