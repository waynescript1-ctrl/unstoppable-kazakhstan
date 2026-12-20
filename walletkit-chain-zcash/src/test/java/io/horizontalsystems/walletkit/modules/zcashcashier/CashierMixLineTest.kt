package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

/** docs/CASHIER.md#the-shift: how the day's paid orders were paid, on the shift screen and in the shift QR. */
class CashierMixLineTest {
    private fun summary(mix: CashierPaymentMix) =
        CashierSummary(mix.total + 1, mix.total, 0, BigDecimal("0.02"), BigDecimal("5000"), 0, BigDecimal.ZERO, mix = mix)

    private fun payload(mix: CashierPaymentMix) =
        CashierShiftQr.payload("dukeni-almaty", LocalDate.of(2026, 12, 20), summary(mix), "ab".repeat(32))

    @Test
    fun theScreenShowsTheMixOnceAnOrderIsPaid() {
        assertFalse(CashierMixLine.shown(CashierPaymentMix()))
        assertTrue(CashierMixLine.shown(CashierPaymentMix(onePayment = 1)))
        assertTrue(CashierMixLine.shown(CashierPaymentMix(together = 1)))
    }

    @Test
    fun theQrLineCountsAllThreeAndIsLeftOutWhenEveryOrderCameInOnePayment() {
        assertEquals("paid_by: one 3, parts 1, together 2", CashierMixLine.qr(CashierPaymentMix(3, 1, 2)))
        assertEquals("paid_by: one 0, parts 0, together 1", CashierMixLine.qr(CashierPaymentMix(together = 1)))
        assertNull(CashierMixLine.qr(CashierPaymentMix(onePayment = 4)))
        assertNull(CashierMixLine.qr(CashierPaymentMix()))
    }

    @Test
    fun theShiftQrCarriesTheLineRightAfterThePaidCount() {
        val lines = payload(CashierPaymentMix(onePayment = 1, inParts = 1)).lines()
        assertEquals("paid_by: one 1, parts 1, together 0", lines[lines.indexOf("paid: 2") + 1])
        assertFalse(payload(CashierPaymentMix(onePayment = 2)).contains("paid_by"))
    }
}
