package io.horizontalsystems.walletkit.core.utils

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.Base64
import java.util.Locale

/**
 * A `zcash:` payment link read by the rules of ZIP-321, strictly, from the text as written (never
 * from a percent-decoded copy, so an escape cannot turn into an amount, a parameter name or an
 * address). Only single-payment requests are read; everything a request could hold against the
 * rules makes the whole link unreadable (null), never a link with a part left out.
 *
 * - no authority (`zcash://`) and no fragment (`#`); the address is in the path or in `address`,
 *   never both and never empty, and is written in one of the alphabets Zcash addresses use:
 *   base58 (transparent `t1`, `t3`, `tm`, `t2`) or bech32/bech32m (`zs1`, `u1`, `tex1` and their
 *   testnet forms), the latter all lower case or all upper case; a Sprout address (base58 `zc`,
 *   `zt`) is refused, as ZIP-321 requires;
 * - parameter names follow `ALPHA *(ALPHA / DIGIT / "-")`, compared without case, each at most
 *   once; a name with an index (`.1`) is a request of several payments and is refused, a malformed
 *   index (`address.`, `.-1`, `.a`, `.0`) too; a `req-` name is refused;
 * - values hold only ZIP-321 `qchar`s; `amount` and `memo` hold no escape; `amount` is
 *   `1*DIGIT ["." 1*8DIGIT]` up to 21 000 000; `memo` is canonical base64url without padding, at
 *   most 512 bytes of UTF-8 text without hidden characters, and never for a transparent address
 *   (`TEX1...` in capitals included); `label` and `message` are decoded as
 *   strict UTF-8;
 * - an empty segment (`&&`) is skipped; a name without `=` is allowed only for a parameter the
 *   wallet does not read (it is ignored), never for one it reads.
 */
internal object Zip321Parser {
    class Request(
        val address: String,
        val amount: String?,
        val memo: String?,
        val label: String?,
        val message: String?,
    )

    private const val SCHEME = "zcash:"
    private const val MEMO_MAX_BYTES = 512
    private const val HEX = 16

    private val nameRegex = Regex("^[A-Za-z][A-Za-z0-9-]*$")
    private val base64UrlRegex = Regex("^[A-Za-z0-9_-]*$")
    private val hexRegex = Regex("^[0-9A-Fa-f]{2}$")
    private val base58Regex = Regex("^[1-9A-HJ-NP-Za-km-z]+$")
    private val bech32Regex = Regex("^[a-z0-9]+1[qpzry9x8gf2tvdw0s3jn54khce6mua7l]+$")
    private val sproutPrefixes = listOf("zc", "zt")
    private val known = setOf("address", "amount", "memo", "label", "message")

    // Unstoppable's own Receive screen (before this fork) writes a Zcash amount link as
    // `zcash:<address>?blockchain_uid=zcash&amount=X&token_uid=native`. These two names, with
    // exactly these values, are accepted and ignored so such links still pay; any other value
    // of them, and every other name outside ZIP-321's grammar, is refused.
    private val legacy = mapOf("blockchain_uid" to "zcash", "token_uid" to "native")

    // ZIP-321 qchar: unreserved, pct-encoded, allowed-delims, ":" and "@"
    private const val QCHAR_EXTRA = "-._~!$'()*+,;:@%"

    fun parse(text: String): Request? {
        val rest = text.takeIf { it.regionMatches(0, SCHEME, 0, SCHEME.length, ignoreCase = true) }
            ?.substring(SCHEME.length)
            ?.takeIf { !it.startsWith("//") && '#' !in it }
        // a query that breaks a rule makes the whole link unreadable, never one without its query
        val params = rest?.let { params(it.substringAfter('?', "")) } ?: return null
        val path = rest.substringBefore('?')
        val queryAddress = params["address"]
        // the address in the path or in `address`, never both, never empty, never escaped
        val address = if (queryAddress != null && path.isNotEmpty()) null else queryAddress ?: path
        return address?.takeIf { validAddress(it) }?.let { request(it, params) }
    }

    /**
     * The address is written in base58 or bech32 (one case), and is not Sprout. Whether it is a
     * real address of the right network is decided later, by the Zcash SDK on the Send screen.
     */
    private fun validAddress(address: String): Boolean {
        val base58 = base58Regex.matches(address)
        val bech32 = bech32Regex.matches(address) ||
            (address == address.uppercase(Locale.ROOT) && bech32Regex.matches(address.lowercase(Locale.ROOT)))
        val sprout = base58 && sproutPrefixes.any { address.startsWith(it) }
        return (base58 || bech32) && !sprout
    }

    private fun request(address: String, params: Map<String, String>): Request? {
        val amount = params["amount"]
        val memoText = params["memo"]
        val memo = memoText?.let { decodeMemo(it) }
        val label = params["label"]?.let { decodeText(it) }
        val message = params["message"]?.let { decodeText(it) }
        // a bech32 address may be written in capitals (`TEX1...`): the transparent check reads it in lower case
        val transparent = ZcashRequestUri.isTransparent(address.lowercase(Locale.ROOT))
        val valid = (amount == null || ZcashRequestUri.isValidAmountText(amount)) &&
            (memoText == null || (memo != null && !transparent)) &&
            (params["label"] == null || label != null) &&
            (params["message"] == null || message != null)
        return if (valid) Request(address, amount, memo, label, message) else null
    }

    /** The parameters the wallet reads, by lowercase name; null when any part breaks the rules. */
    private fun params(query: String): Map<String, String>? {
        val result = mutableMapOf<String, String>()
        val names = mutableSetOf<String>()
        for (segment in query.split('&')) {
            if (segment.isEmpty()) continue
            val name = segment.substringBefore('=').lowercase(Locale.ROOT)
            val value = if ('=' in segment) segment.substringAfter('=') else null
            val ok = names.add(name) && legacy[name]?.let { it == value }
                ?: (validName(name) && (value?.let { validValue(name, it) } ?: (name !in known)))
            if (!ok) return null
            if (value != null && name in known) result[name] = value
        }
        return result
    }

    private fun validName(name: String): Boolean {
        val base = name.substringBefore('.')
        // any index is a request of several payments (or a malformed one): refused either way
        val indexed = '.' in name
        return nameRegex.matches(base) && !base.startsWith("req-") && !indexed
    }

    private fun validValue(name: String, value: String): Boolean =
        value.all { it.isLetterOrDigitAscii() || it in QCHAR_EXTRA } &&
            !(name in setOf("amount", "memo", "address") && '%' in value)

    private fun Char.isLetterOrDigitAscii() = this in 'A'..'Z' || this in 'a'..'z' || this in '0'..'9'

    /** Canonical base64url without padding, at most 512 bytes, UTF-8 text without hidden characters. */
    private fun decodeMemo(encoded: String): String? {
        val bytes = encoded.takeIf { base64UrlRegex.matches(it) }
            ?.let { runCatching { Base64.getUrlDecoder().decode(it) }.getOrNull() }
            // `SGl` decodes to the same bytes as `SGk`: only the one canonical form is accepted
            ?.takeIf { Base64.getUrlEncoder().withoutPadding().encodeToString(it) == encoded && it.size <= MEMO_MAX_BYTES }
        return bytes?.let { strictUtf8(it) }?.trimEnd('\u0000')?.takeIf { !AddressUriParser.hasHiddenControl(it) }
    }

    /** A label or message: percent escapes decoded to bytes, read as strict UTF-8; `+` stays `+`. */
    private fun decodeText(value: String): String? {
        val out = ByteArrayOutputStream()
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '%') {
                val byte = value.substring(i + 1, minOf(i + 3, value.length)).takeIf { hexRegex.matches(it) }?.toInt(HEX)
                    ?: return null
                out.write(byte)
                i += 3
            } else {
                out.write(c.code)
                i++
            }
        }
        return strictUtf8(out.toByteArray())
    }

    private fun strictUtf8(bytes: ByteArray): String? =
        runCatching { Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString() }.getOrNull()
}
