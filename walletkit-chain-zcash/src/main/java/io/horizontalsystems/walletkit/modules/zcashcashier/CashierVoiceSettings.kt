package io.horizontalsystems.walletkit.modules.zcashcashier

import android.content.Context
import android.content.SharedPreferences

/** The "Announce payments aloud" switch, kept per shop name; on until the cashier turns it off. */
interface CashierVoiceSettings {
    fun isOn(shop: String): Boolean
    fun set(shop: String, on: Boolean)
}

/** The switch in the app's private preferences, `cashier_voice`, one key per shop name. */
class CashierVoicePrefs(private val preferences: SharedPreferences) : CashierVoiceSettings {
    constructor(context: Context) : this(context.getSharedPreferences(NAME, Context.MODE_PRIVATE))

    override fun isOn(shop: String): Boolean = preferences.getBoolean(key(shop), true)

    override fun set(shop: String, on: Boolean) {
        preferences.edit().putBoolean(key(shop), on).apply()
    }

    private fun key(shop: String) = "announce:$shop"

    private companion object {
        const val NAME = "cashier_voice"
    }
}
