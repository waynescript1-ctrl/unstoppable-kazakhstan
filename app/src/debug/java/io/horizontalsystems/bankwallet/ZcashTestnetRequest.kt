package io.horizontalsystems.bankwallet

/** Debug builds only: the testnet switch from `-PzcashTestnet=true`. */
object ZcashTestnetRequest {
    val requested: Boolean = BuildConfig.ZCASH_TESTNET
}
