package io.horizontalsystems.walletkit.modules.zcashcashier

import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * Whether the National Bank tenge rate the cashier converts with is more than a day old: the
 * wallet reloads it every 12 hours, so a rate that old means the reloads have failed since. The
 * screen then names the rate's day next to the amount.
 */
object CashierRateAge {
    /** More than this, in milliseconds, and the rate's day is shown. */
    const val STALE_AFTER_MS = 24L * 60 * 60 * 1000

    /**
     * The Almaty day ("dd.MM") the rate was loaded ([loadedAtMs], epoch milliseconds) when that was
     * more than [STALE_AFTER_MS] before [nowMs]; null for a fresher, unknown or future-dated rate.
     */
    fun of(loadedAtMs: Long?, nowMs: Long): String? {
        val at = loadedAtMs?.takeIf { it in 1..nowMs } ?: return null
        if (nowMs - at <= STALE_AFTER_MS) return null
        return DAY.format(Instant.ofEpochMilli(at).atZone(CashierRateSource.RATE_ZONE))
    }

    private val DAY = DateTimeFormatter.ofPattern("dd.MM")
}
