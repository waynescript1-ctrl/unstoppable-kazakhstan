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

    fun isTransparent(address: String) = address.startsWith("t")

    fun memoBytes(memo: String) = memo.toByteArray(Charsets.UTF_8).size

    fun build(address: String, amount: BigDecimal?, memo: String?, label: String?): Result {
        val params = mutableListOf<String>()

        if (amount != null && amount.signum() > 0) {
            val plain = amount.stripTrailingZeros()
            // ZIP-321: at most 8 decimal places
            if (plain.scale() > MAX_AMOUNT_DECIMALS) return Result.InvalidAmount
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
