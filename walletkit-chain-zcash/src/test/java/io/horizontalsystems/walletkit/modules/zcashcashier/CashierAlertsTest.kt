package io.horizontalsystems.walletkit.modules.zcashcashier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CashierAlertsTest {
    private val order = ShopOrder(
        1, "dukeni-almaty", "7KQ2M9XD", BigDecimal("1500"), BigDecimal("250000"), BigDecimal("0.006"),
        issuedAt = 0, expiresAt = 900, issuedHeight = 100,
    )
    private val paid = OrderState(
        order, OrderStatus.Paid, order.amountZec,
        listOf(OrderPayment("a".repeat(64), order.shop, order.code, order.amountZec, true, 10L, 101L, false)),
    )
    private val orders = listOf(paid)

    @Test
    fun theQuietSignalWorksWithoutTheVoice() {
        val alerts = CashierAlerts()
        alerts.add(orders, 10, voiceOn = false, signalOn = true)
        assertEquals(emptyList<OrderState>(), alerts.toSay(orders, 10, voiceOn = false))
        assertEquals(orders, alerts.toSignal(orders, 10, signalOn = true))
        alerts.signaled(order.code)
        assertTrue(alerts.toSignal(orders, 10, signalOn = true).isEmpty())
    }

    @Test
    fun withBothOnEachWayTellsTheOrderOnceAndNeverTakesItFromTheOther() {
        val alerts = CashierAlerts()
        alerts.add(orders, 10, voiceOn = true, signalOn = true)
        alerts.signaled(order.code)
        assertEquals(orders, alerts.toSay(orders, 10, voiceOn = true))
        alerts.said(order.code)
        assertTrue(alerts.toSay(orders, 10, voiceOn = true).isEmpty())
        assertTrue(alerts.toSignal(orders, 10, signalOn = true).isEmpty())
    }

    @Test
    fun aWayTurnedOnLaterDoesNotReplayEarlierPayments() {
        val alerts = CashierAlerts()
        alerts.add(orders, 10, voiceOn = true, signalOn = false)
        alerts.add(emptyList(), 11, voiceOn = true, signalOn = true)
        assertTrue(alerts.toSignal(orders, 11, signalOn = true).isEmpty())
        assertEquals(orders, alerts.toSay(orders, 11, voiceOn = true))
    }

    @Test
    fun theQuietSignalIsOffUntilTurnedOnAndApartFromTheVoice() {
        val settings = object : CashierVoiceSettings {
            override fun isOn(shop: String) = true
            override fun set(shop: String, on: Boolean) = Unit
            override fun forget(shop: String) = Unit
        }
        assertFalse(settings.isSignalOn("dukeni-almaty"))
        assertTrue(settings.isOn("dukeni-almaty"))
    }
}
