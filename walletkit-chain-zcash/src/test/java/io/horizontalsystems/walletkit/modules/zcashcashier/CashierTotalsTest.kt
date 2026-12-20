package io.horizontalsystems.walletkit.modules.zcashcashier

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Hide totals": shown by default, kept per shop, forgotten with the wallet; the mask hides every figure. */
class CashierTotalsTest {
    @Test
    fun totalsAreShownUntilHiddenAndTheChoiceIsKeptPerShop() {
        val prefs = MemoryPreferences()
        val settings = CashierVoicePrefs(prefs)
        assertFalse(settings.isTotalsHidden("dukeni-almaty"))
        settings.setTotalsHidden("dukeni-almaty", true)
        assertTrue(settings.isTotalsHidden("dukeni-almaty"))
        assertFalse(settings.isTotalsHidden("other-shop"))
        // read again from the same preferences, as after a restart
        assertTrue(CashierVoicePrefs(prefs).isTotalsHidden("dukeni-almaty"))
        // the other switches are untouched
        assertTrue(settings.isOn("dukeni-almaty"))
        assertFalse(settings.isSignalOn("dukeni-almaty"))
    }

    @Test
    fun theVoiceIsOnAndTheQuietSignalOffUntilTheCashierSwitchesThem() {
        val prefs = MemoryPreferences()
        val settings = CashierVoicePrefs(prefs)
        assertTrue(settings.isOn("dukeni-almaty"))
        assertFalse(settings.isSignalOn("dukeni-almaty"))
        // the quiet signal is a switch of its own: turning it on never turns the voice off
        settings.setSignal("dukeni-almaty", true)
        assertTrue(settings.isOn("dukeni-almaty"))
        settings.set("dukeni-almaty", false)
        assertTrue(settings.isSignalOn("dukeni-almaty"))
        // per shop, and kept across a restart
        assertTrue(settings.isOn("other-shop"))
        assertFalse(CashierVoicePrefs(prefs).isOn("dukeni-almaty"))
        assertEquals(setOf("announce:dukeni-almaty", "signal:dukeni-almaty"), prefs.all.keys)
    }

    @Test
    fun forgettingAShopRemovesItsHiddenTotalsWithItsOtherSwitches() {
        val prefs = MemoryPreferences()
        val settings = CashierVoicePrefs(prefs)
        settings.setTotalsHidden("dukeni-almaty", true)
        settings.setSignal("dukeni-almaty", true)
        settings.set("dukeni-almaty", false)
        settings.setTotalsHidden("other-shop", true)
        settings.forget("dukeni-almaty")
        assertEquals(setOf("hideTotals:other-shop"), prefs.all.keys)
        assertFalse(settings.isTotalsHidden("dukeni-almaty"))
    }

    @Test
    fun theMaskHidesEveryFigure() {
        assertEquals("•••", CashierTotals.shown("25 000 ₸", hidden = true))
        assertEquals("•••", CashierTotals.shown("10 of 12 paid", hidden = true))
        assertEquals("25 000 ₸", CashierTotals.shown("25 000 ₸", hidden = false))
        assertFalse(CashierTotals.MASK.any { it.isDigit() })
    }

    /** SharedPreferences in memory, enough for the cashier's switches. */
    private class MemoryPreferences : SharedPreferences {
        private val values = mutableMapOf<String, Any?>()

        override fun getAll(): Map<String, *> = values.toMap()
        override fun getString(key: String, defValue: String?) = values[key] as? String ?: defValue
        override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? = defValues
        override fun getInt(key: String, defValue: Int) = values[key] as? Int ?: defValue
        override fun getLong(key: String, defValue: Long) = values[key] as? Long ?: defValue
        override fun getFloat(key: String, defValue: Float) = values[key] as? Float ?: defValue
        override fun getBoolean(key: String, defValue: Boolean) = values[key] as? Boolean ?: defValue
        override fun contains(key: String) = key in values
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val puts = mutableMapOf<String, Any?>()
            private val removes = mutableSetOf<String>()
            override fun putString(key: String, value: String?) = apply { puts[key] = value }
            override fun putStringSet(key: String, values: Set<String>?) = apply { puts[key] = values }
            override fun putInt(key: String, value: Int) = apply { puts[key] = value }
            override fun putLong(key: String, value: Long) = apply { puts[key] = value }
            override fun putFloat(key: String, value: Float) = apply { puts[key] = value }
            override fun putBoolean(key: String, value: Boolean) = apply { puts[key] = value }
            override fun remove(key: String) = apply { removes += key }
            override fun clear() = apply { removes += values.keys }
            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                removes.forEach { values.remove(it) }
                values.putAll(puts)
            }
        }
    }
}
