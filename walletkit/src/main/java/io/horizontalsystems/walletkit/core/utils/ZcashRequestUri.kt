package io.horizontalsystems.walletkit.core.utils

import java.math.BigDecimal
import java.util.Base64

/**
 * Builds a ZIP-321 payment request: `zcash:<address>?amount=..&memo=..&label=..`.
 * Counterpart of the `zcash:` branch of [AddressUriParser].
 */
object ZcashRequestUri {
    const val MAX_MEMO_BYTES = 512
    private const val MAX_AMOUNT_DECIMALS = 8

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

    fun isTransparent(address: String) = transparentPrefixes.any { address.startsWith(it) }

    /** ZIP-321 amount: non-negative, at most 8 decimal places, at most 21 000 000 ZEC. */
    fun isValidAmount(amount: BigDecimal): Boolean =
        amount.signum() >= 0 && amount.stripTrailingZeros().scale() <= MAX_AMOUNT_DECIMALS && amount <= MAX_AMOUNT

    /** The amount text of a `zcash:` link: plain decimal digits only, then [isValidAmount]. */
    fun isValidAmountText(text: String): Boolean = amountRegex.matches(text) && isValidAmount(BigDecimal(text))

    fun memoBytes(memo: String) = memo.toByteArray(Charsets.UTF_8).size

    fun build(address: String, amount: BigDecimal?, memo: String?, label: String?): Result {
        val params = mutableListOf<String>()

        if (amount != null && amount.signum() > 0) {
            val plain = amount.stripTrailingZeros()
            if (!isValidAmount(plain)) return Result.InvalidAmount
            params += "amount=" + plain.toPlainString()
        }

        if (!memo.isNullOrEmpty()) {
            if (isTransparent(address)) return Result.MemoOnTransparentAddress
            val bytes = memo.toByteArray(Charsets.UTF_8)
            if (bytes.size > MAX_MEMO_BYTES) return Result.MemoTooLong
            params += "memo=" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }

        if (!label.isNullOrEmpty()) {
            params += "label=" + percentEncode(label)
        }

        val uri = if (params.isEmpty()) address else "zcash:$address?" + params.joinToString("&")
        return Result.Success(uri)
    }

    // RFC 3986: everything except unreserved characters, as UTF-8 bytes
    fun percentEncode(value: String): String = buildString {
        for (b in value.toByteArray(Charsets.UTF_8)) {
            val c = b.toInt() and 0xFF
            if (c.toChar() in 'A'..'Z' || c.toChar() in 'a'..'z' || c.toChar() in '0'..'9' || c.toChar() in "-._~") {
                append(c.toChar())
            } else {
                append('%').append("%02X".format(c))
            }
        }
    }
}
