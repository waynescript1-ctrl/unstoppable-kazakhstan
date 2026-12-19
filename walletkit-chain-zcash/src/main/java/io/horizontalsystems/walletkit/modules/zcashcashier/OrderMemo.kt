package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.core.utils.Aq1DonationMemo
import io.horizontalsystems.walletkit.modules.zcashmemojournal.FundMemo
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * The memo of a shop invoice (docs/CASHIER.md): the AQ1 donation shape with the shop as the
 * campaign, a fresh invoice code as the donor code, and the order number and tenge amount as the
 * note, `AQ1|<shop>|<CODE>|#<order> <amount> KZT`. The memo journal reads it as it reads any AQ1
 * donation, so its search, campaign totals and CSV work for invoices unchanged.
 *
 * The invoice is matched by shop and code only: the note is for people and is never trusted.
 */
object OrderMemo {
    private val noteRegex = Regex("^#([1-9][0-9]{0,8}) ([0-9]{1,12}(?:\\.[0-9]{1,2})?) KZT$")

    /** The note: order number and amount, the amount with at most two decimals and no trailing zeros. */
    fun note(number: Int, amountKzt: BigDecimal): String {
        require(number > 0) { "order number must be positive: $number" }
        return "#$number ${plainKzt(amountKzt)} KZT"
    }

    fun build(shop: String, code: String, number: Int, amountKzt: BigDecimal): String =
        Aq1DonationMemo.build(shop, code, note(number, amountKzt))

    /** What an invoice memo names. [number] and [amountKzt] are null when the note is not ours. */
    data class Parts(val shop: String, val code: String, val number: Int?, val amountKzt: BigDecimal?)

    /**
     * Reads [memo] as the journal does ([FundMemo.parse]); null for anything that is not an AQ1
     * donation. The code comes back in its normalized 8-character form.
     */
    fun parse(memo: String): Parts? {
        val donation = FundMemo.parse(memo) as? FundMemo.Donation ?: return null
        val match = noteRegex.matchEntire(donation.note)
        return Parts(
            shop = donation.slug,
            code = donation.code,
            number = match?.groupValues?.get(1)?.toInt(),
            amountKzt = match?.groupValues?.get(2)?.toBigDecimal(),
        )
    }

    internal fun plainKzt(amount: BigDecimal): String =
        amount.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}
