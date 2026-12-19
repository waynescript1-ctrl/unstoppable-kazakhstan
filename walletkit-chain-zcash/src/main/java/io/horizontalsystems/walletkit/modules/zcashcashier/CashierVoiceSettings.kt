package io.horizontalsystems.walletkit.modules.zcashcashier

import android.content.Context
import android.content.SharedPreferences

/**
 * The "Announce payments aloud" switch, kept per shop name; on until the cashier turns it off.
 * The quiet signal (vibration and a flash of the screen when an order is paid) is a switch of
 * its own, off until the cashier turns it on; it never changes the voice switch. "Hide totals" is
 * kept here too, per shop, off until turned on.
 */
interface CashierVoiceSettings {
    fun isOn(shop: String): Boolean
    fun set(shop: String, on: Boolean)

    fun isSignalOn(shop: String): Boolean = false
    fun setSignal(shop: String, on: Boolean) = Unit

    /** "Hide totals" ([CashierTotals]): off (totals shown) until the cashier turns it on. */
    fun isTotalsHidden(shop: String): Boolean = false
    fun setTotalsHidden(shop: String, hidden: Boolean) = Unit

    /** Forgets the switch of [shop]: its wallet was deleted. */
    fun forget(shop: String)
}

/** The switch in the app's private preferences, `cashier_voice`, one key per shop name. */
class CashierVoicePrefs(private val preferences: SharedPreferences) : CashierVoiceSettings {
    constructor(context: Context) : this(context.getSharedPreferences(NAME, Context.MODE_PRIVATE))

    override fun isOn(shop: String): Boolean = preferences.getBoolean(key(shop), true)

    override fun set(shop: String, on: Boolean) {
        preferences.edit().putBoolean(key(shop), on).apply()
    }

    override fun isSignalOn(shop: String): Boolean = preferences.getBoolean(signalKey(shop), false)

    override fun setSignal(shop: String, on: Boolean) {
        preferences.edit().putBoolean(signalKey(shop), on).apply()
    }

    override fun isTotalsHidden(shop: String): Boolean = preferences.getBoolean(totalsKey(shop), false)

    override fun setTotalsHidden(shop: String, hidden: Boolean) {
        preferences.edit().putBoolean(totalsKey(shop), hidden).apply()
    }

    override fun forget(shop: String) {
        preferences.edit().remove(key(shop)).remove(signalKey(shop)).remove(totalsKey(shop)).apply()
    }

    private fun key(shop: String) = "announce:$shop"

    private fun signalKey(shop: String) = "signal:$shop"

    private fun totalsKey(shop: String) = "hideTotals:$shop"

    private companion object {
        const val NAME = "cashier_voice"
    }
}
