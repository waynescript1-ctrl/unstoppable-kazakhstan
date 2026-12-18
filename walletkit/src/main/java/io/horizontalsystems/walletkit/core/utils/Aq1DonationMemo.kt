package io.horizontalsystems.walletkit.core.utils

import java.security.SecureRandom

/**
 * The donation memo of the AQ1 public fund format (docs/AQ1.md): `AQ1|<campaign>|<donor code>`,
 * optionally followed by `|<note>`. A payment request carries it so the donor's payment names
 * the campaign and a donor code, and the donor finds the payment in the fund's memo journal by
 * that code. The code is random for every request and says nothing about the donor.
 */
object Aq1DonationMemo {
    /** Crockford base32: digits and capitals without I, L, O and U. */
    const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    const val CODE_LENGTH = 8
    private const val CHECK_SYMBOLS = ALPHABET + "*~\$=U"
    private const val PREFIX = "AQ1"
    private const val SEPARATOR = '|'
    private val slugRegex = Regex("[a-z0-9]([a-z0-9-]{0,46}[a-z0-9])?")
    private val codeRegex = Regex("[$ALPHABET]{$CODE_LENGTH}")

    /** A new donor code: 8 characters from a cryptographically secure source (40 bits). */
    fun newDonorCode(random: SecureRandom = SecureRandom()): String =
        buildString(CODE_LENGTH) { repeat(CODE_LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) } }

    /** The mod-37 check symbol of [code], for a code written down or read aloud. */
    fun checkSymbol(code: String): Char {
        require(isDonorCode(code)) { "not a donor code: $code" }
        val value = code.fold(0L) { acc, c -> acc * ALPHABET.length + ALPHABET.indexOf(c) }
        return CHECK_SYMBOLS[(value % CHECK_SYMBOLS.length).toInt()]
    }

    /** [code] as people read it: two groups of four and the check symbol, `7KQ2-M9XD-F`. */
    fun displayCode(code: String): String = "${code.take(4)}-${code.drop(4)}-${checkSymbol(code)}"

    fun isDonorCode(code: String) = codeRegex.matches(code)

    /** The campaign as typed, in the form the memo needs: trimmed and in lower case. */
    fun normalizeCampaign(input: String) = input.trim().lowercase()

    /** 1 to 48 characters of a-z, 0-9 and `-`, starting and ending with a letter or digit. */
    fun isCampaign(slug: String) = slugRegex.matches(slug)

    /** The memo; a blank [note] leaves the fourth field out. */
    fun build(campaign: String, code: String, note: String = ""): String {
        require(isCampaign(campaign)) { "not a campaign: $campaign" }
        require(isDonorCode(code)) { "not a donor code: $code" }
        val text = note.trim()
        return listOf(PREFIX, campaign, code).joinToString(SEPARATOR.toString()) +
            if (text.isEmpty()) "" else "$SEPARATOR$text"
    }

    data class Parts(val campaign: String, val code: String, val note: String)

    /** The parts of a memo [build] made, or null for any other text. */
    fun parse(memo: String): Parts? {
        val fields = memo.split(SEPARATOR, limit = 4)
        val valid = fields.size >= 3 && fields[0] == PREFIX && isCampaign(fields[1]) && isDonorCode(fields[2])
        return if (valid) Parts(fields[1], fields[2], fields.getOrElse(3) { "" }) else null
    }

    /**
     * The memo of a payment request with an optional fund campaign: without one, [text] as typed;
     * with a valid one, the donation memo with [code] and [text] as its note; null while the
     * campaign typed is not valid.
     */
    fun requestMemo(campaignInput: String, code: String, text: String): String? {
        val campaign = normalizeCampaign(campaignInput)
        return when {
            campaign.isEmpty() -> text
            isCampaign(campaign) -> build(campaign, code, text)
            else -> null
        }
    }
}
