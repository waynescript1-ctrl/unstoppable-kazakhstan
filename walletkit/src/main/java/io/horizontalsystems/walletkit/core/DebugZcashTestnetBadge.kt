package io.horizontalsystems.walletkit.core

/** Set only by debug builds started with -PzcashTestnet=true; screens show a TESTNET label while it is on. */
object DebugZcashTestnetBadge {
    @Volatile
    var enabled: Boolean = false

    fun titled(title: String): String = if (enabled) "$title [ZCASH TESTNET]" else title

    /** The badge text for a receive screen of [blockchainName], or null when none is due. */
    fun receiveLabel(blockchainName: String?, enabled: Boolean = this.enabled): String? =
        if (enabled && blockchainName?.contains("Zcash", ignoreCase = true) == true) "ZCASH TESTNET" else null
}
