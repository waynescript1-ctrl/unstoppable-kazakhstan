package io.horizontalsystems.walletkit.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DebugZcashTestnetBadgeTest {
    @Test
    fun receiveLabel_onlyForZcashWhenEnabled() {
        assertEquals("ZCASH TESTNET", DebugZcashTestnetBadge.receiveLabel("Zcash", enabled = true))
        assertNull(DebugZcashTestnetBadge.receiveLabel("Zcash", enabled = false))
        assertNull(DebugZcashTestnetBadge.receiveLabel("Bitcoin", enabled = true))
        assertNull(DebugZcashTestnetBadge.receiveLabel(null, enabled = true))
    }

    @Test
    fun badgeIsOffByDefault() {
        assertEquals(false, DebugZcashTestnetBadge.enabled)
        assertEquals("Title", DebugZcashTestnetBadge.titled("Title"))
    }
}
