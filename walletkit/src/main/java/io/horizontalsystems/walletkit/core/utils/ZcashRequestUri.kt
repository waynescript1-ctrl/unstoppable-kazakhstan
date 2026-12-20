package io.horizontalsystems.walletkit.core.utils

import java.math.BigDecimal
import java.util.Base64
import java.util.Locale

/**
 * Builds a ZIP-321 payment request: `zcash:<address>?amount=..&memo=..&label=..`.
 * Counterpart of the `zcash:` branch of [AddressUriParser].
 */
object ZcashRequestUri {
    const val MAX_MEMO_BYTES = 512
    const val MAX_AMOUNT_DECIMALS = 8

    sealed class Result {
        data class Success(val uri: String) : Result()
        object MemoTooLong : Result()
        object MemoOnTransparentAddress : Result()
        object InvalidAmount : Result()
    }

    private val MAX_AMOUNT = BigDecimal("21000000")
    private val amountRegex = Regex("^[0-9]+(\\.[0-9]{1,8})?$")

    // Every transparent encoding (P2PKH t1, P2SH t3, TEX tex1, and their testnet forms) has one
    // of these prefixes; Sapling (zs) and Unified (u) addresses never do. The wallet's native
    // validator is asynchronous and unavailable to this pure parser.
    private val transparentPrefixes = listOf("t1", "t3", "tex1", "tm", "t2", "textest1")

    // A bech32 address may be written all in capitals (`TEX1...`, as an alphanumeric QR code
    // carries it): the prefix is compared in lower case. A base58 address in capitals is no
    // address at all, so counting it as transparent only refuses more.
    fun isTransparent(address: String): Boolean {
        val lower = address.lowercase(Locale.ROOT)
        return transparentPrefixes.any { lower.startsWith(it) }
    }

    /** ZIP-321 amount: non-negative, at most 8 decimal places, at most 21 000 000 ZEC. */
    fun isValidAmount(amount: BigDecimal): Boolean =
        amount.signum() >= 0 && amount.stripTrailingZeros().scale() <= MAX_AMOUNT_DECIMALS && amount <= MAX_AMOUNT

    /** The amount text of a `zcash:` link: plain decimal digits only, then [isValidAmount]. */
    fun isValidAmountText(text: String): Boolean = amountRegex.matches(text) && isValidAmount(BigDecimal(text))

    /**
     * Whether the Set Amount dialog may confirm [text]: no amount (empty or zero), or one
     * [isValidAmount] accepts, so the request link can always be built.
     */
    fun isRequestAmountText(text: String): Boolean {
        val amount = text.toBigDecimalOrNull()
        return text.isEmpty() || amount != null && (amount.signum() == 0 || isValidAmount(amount))
    }

    fun memoBytes(memo: String) = memo.toByteArray(Charsets.UTF_8).size

    fun build(address: String, amount: BigDecimal?, memo: String?, label: String?): Result {
        val plainAmount = amount?.takeIf { it.signum() > 0 }?.stripTrailingZeros()
        val memoBytes = memo?.takeIf { it.isNotEmpty() }?.toByteArray(Charsets.UTF_8)

        val error = when {
            plainAmount != null && !isValidAmount(plainAmount) -> Result.InvalidAmount
            memoBytes != null && isTransparent(address) -> Result.MemoOnTransparentAddress
            memoBytes != null && memoBytes.size > MAX_MEMO_BYTES -> Result.MemoTooLong
            else -> null
        }
        if (error != null) return error

        val params = listOfNotNull(
            plainAmount?.let { "amount=" + it.toPlainString() },
            memoBytes?.let { "memo=" + Base64.getUrlEncoder().withoutPadding().encodeToString(it) },
            label?.takeIf { it.isNotEmpty() }?.let { "label=" + percentEncode(it) },
        )
        val uri = if (params.isEmpty()) address else "zcash:$address?" + params.joinToString("&")
        return Result.Success(uri)
    }

    // RFC 3986: everything except unreserved characters, as UTF-8 bytes
    fun percentEncode(value: String): String = buildString {
        for (b in value.toByteArray(Charsets.UTF_8)) {
            val c = b.toInt() and 0xFF
            if (isUnreserved(c.toChar())) {
                append(c.toChar())
            } else {
                append('%').append("%02X".format(c))
            }
        }
    }

    private fun isUnreserved(ch: Char) = ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' || ch in "-._~"
}
