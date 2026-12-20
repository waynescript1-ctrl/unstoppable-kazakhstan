package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

/**
 * Every link the cashier builds goes only to a shielded address, independently of the screen's
 * own check ([CashierReceiver]): the invoice, the remainder of an Underpaid order and the shop's
 * own link are refused for each transparent address form, and built for a Sapling or Unified one.
 */
class CashierShieldedOnlyTest {
    private val order = ShopOrder(42, SHOP, "7KQ2M9XD", BigDecimal("5000"), BigDecimal("250000"), BigDecimal("0.02"), 0, 900, 3_000_000)
    private val short = CashierMatch.state(
        order,
        listOf(OrderPayment("tx", SHOP, order.code, BigDecimal("0.015"), true, 100, 3_000_002)),
        0,
        3_000_003,
    )

    @Test
    fun noInvoiceRemainderOrShopLinkGoesToATransparentAddress() {
        TRANSPARENT.forEach { address ->
            assertNull(address, CashierInvoice.uri(address, order))
            assertNull(address, CashierRemainder.uri(address, short))
            assertNull(address, CashierShopLink.uri(address, SHOP))
        }
    }

    @Test
    fun aTransparentAddressShowsNoInvoiceAndIsNotCalledAFailedLink() {
        // the screen's public-address notice says why; "did not read back" would point the cashier wrong
        TRANSPARENT.forEach { address ->
            assertEquals(address, CashierInvoice.Shown(null, failed = false), CashierInvoice.shown(address, order))
        }
    }

    @Test
    fun noShopLinkGoesToATexAddressWrittenInCapitals() {
        // the all-capitals form an alphanumeric QR code carries is the same transparent address
        TRANSPARENT.filter { it.startsWith("tex") }.map { it.uppercase() }.forEach { address ->
            assertNull(address, CashierShopLink.uri(address, SHOP))
        }
    }

    @Test
    fun noInvoiceOrRemainderGoesToATexAddressWrittenInCapitals() {
        TRANSPARENT.filter { it.startsWith("tex") }.map { it.uppercase() }.forEach { address ->
            assertNull(address, CashierInvoice.uri(address, order))
            assertNull(address, CashierRemainder.uri(address, short))
            assertEquals(address, CashierInvoice.Shown(null, failed = false), CashierInvoice.shown(address, order))
        }
    }

    @Test
    fun aSaplingOrUnifiedAddressGetsEachLink() {
        listOf(SAPLING, "u1testaddress").forEach { address ->
            assertNotNull(address, CashierInvoice.uri(address, order))
            assertNotNull(address, CashierRemainder.uri(address, short))
            assertNotNull(address, CashierShopLink.uri(address, SHOP))
        }
    }

    private companion object {
        const val SHOP = "dukeni-almaty"
        const val SAPLING = "ztestsapling10yy2ex5dcqkclhc7z7yrnjq2z6feyjad56ptwlfgmy77dmaqqrl9gyhprdx59qgmsnyfska2kez"
        val TRANSPARENT = listOf(
            "t1Rv4exT7bqhZqi2j7xz8bUHDMxwosrjADU",
            "t3Vz22vK5z2LcKEdg16Yv4FFneEL1zg9ojd",
            "tex1s2rt77ggv6q989lr49rkgzmh5slsksa9khdgte",
            "tmEZhbWHTpdKMw5it8YDspUXSMGQyFwovpU",
            "textest1qyqszqgpqyqszqgpqyqszqgpqyqszqgp5hm4lr",
        )
    }
}
