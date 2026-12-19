package io.horizontalsystems.walletkit.core.utils

import android.net.Uri
import io.horizontalsystems.walletkit.core.IAddressParser
import io.horizontalsystems.walletkit.core.blockchainTypeFromChainId
import io.horizontalsystems.walletkit.core.factories.removeScheme
import io.horizontalsystems.walletkit.core.factories.uriScheme
import io.horizontalsystems.walletkit.core.supported
import io.horizontalsystems.walletkit.entities.AddressUri
import io.horizontalsystems.marketkit.models.BlockchainType
import io.horizontalsystems.marketkit.models.TokenType
import java.net.URI
import java.net.URLDecoder
import java.nio.ByteBuffer
import java.util.Base64


class AddressUriParser(private val blockchainType: BlockchainType?, private val tokenType: TokenType?) : IAddressParser {
    private fun pair(type: BlockchainType, s2: String?): String {
        val prefix = if (type.removeScheme) null else type.uriScheme
        return listOfNotNull(prefix, s2).joinToString(separator = ":")
    }

    private fun fullAddress(scheme: String, address: String, uriBlockchainUid: String? = null): String {
        // there is no explicit indication of the blockchain in the uri. We use the rules of the blockchain parser
        uriBlockchainUid ?: run {
            // if has blockchainType check if needed prefix
            blockchainType?.let {
                return pair(it, address)
            }

            // if there is no any blockchainTypes supported, try to determine
            BlockchainType.supported.firstOrNull { it.uriScheme == scheme }?.let {
                return pair(it, address)
            }

            return address
        }

        // There is a blockchain Uid in the uri. We use it to create an address
        return pair(BlockchainType.fromUid(uriBlockchainUid), address)
    }

    override fun parse(addressUri: String): AddressUriResult {
        val uri = try {
            URI(addressUri)
        } catch (e: Throwable) {
            null
        } ?: return AddressUriResult.WrongUri

        val schemeSpecificPart = uri.schemeSpecificPart

        val pathEndIndex = schemeSpecificPart.indexOf('?').let { if (it != -1) it else schemeSpecificPart.length }
        val path = schemeSpecificPart.take(pathEndIndex)

        // a scheme is case-insensitive (RFC 3986 3.1): `ZCASH:` from an all-uppercase QR is `zcash:`
        val scheme = uri.scheme?.lowercase(java.util.Locale.ROOT) ?: return AddressUriResult.NoUri

        blockchainType?.uriScheme?.let { blockchainTypeScheme ->
            if (scheme != blockchainTypeScheme) {
                return AddressUriResult.InvalidBlockchainType
            }
        }

        val parsedUri = AddressUri(scheme = scheme)

        // EIP-681 path: [pay-]<address>[@<chainId>][/<function>]
        var rawPath = path
        var function: String? = null

        if (scheme == "ethereum") {
            val stripped = path.removePrefix("pay-")
            val addressEnd = stripped.indexOfFirst { it == '@' || it == '/' }.let { if (it == -1) stripped.length else it }
            rawPath = stripped.take(addressEnd)
            var rest = stripped.substring(addressEnd)

            if (rest.startsWith("@")) {
                val chainEnd = rest.indexOf('/').let { if (it == -1) rest.length else it }
                val chainPart = rest.substring(1, chainEnd)
                rest = rest.substring(chainEnd)
                // EIP-681 requires a numeric chain id; ignoring a malformed one would
                // mis-render the URI as chain-agnostic and cause chain confusion
                val chainId = chainPart.toLongOrNull() ?: return AddressUriResult.WrongUri
                // Reject URIs targeting EVM chains we don't support: a silent fall-through
                // would mis-render as a chain-agnostic native EVM URI in the UI
                val uid = chainId.blockchainTypeFromChainId?.uid
                    ?: return AddressUriResult.InvalidBlockchainType
                parsedUri.parameters[AddressUri.Field.BlockchainUid] = uid
            }

            if (rest.startsWith("/")) {
                function = rest.substring(1).ifEmpty { null }
            }
        }

        // The query is split while still percent-encoded, so an encoded `&` or `=` inside a value
        // (a label such as `Shop%20%26%20Co`) does not start a new parameter
        val rawSpecificPart = uri.rawSchemeSpecificPart ?: schemeSpecificPart
        val queryStartIndex = rawSpecificPart.indexOf('?').let { if (it != -1) it + 1 else rawSpecificPart.length }
        val query = rawSpecificPart.substring(queryStartIndex)

        val isZcash = scheme == "zcash"
        val parameters = parseQueryParameters(query, decode = isZcash)

        // amounts stay in the units the uri declared them in (`value` = base units);
        // conversion to a readable amount happens where the token is known
        for (parameter in parameters) {
            val (key, value) = parameter
            // `memo` is read for zcash only, below, where it is decoded
            AddressUri.Field.entries.firstOrNull { it.value == key && it != AddressUri.Field.Memo }?.let { field ->
                parsedUri.parameters[field] = value
            }
        }

        if (isZcash) {
            // ZIP-321: a request that names a parameter twice is invalid. The map above would
            // silently keep the last value, which need not be the one a reader sees first.
            if (hasDuplicateKeys(query)) return AddressUriResult.WrongUri
            // ZIP-321: amount is `1*DIGIT ["." 1*8DIGIT]`, at most 21 000 000 ZEC
            parameters[AddressUri.Field.Amount.value]?.let {
                if (!ZcashRequestUri.isValidAmountText(it)) return AddressUriResult.WrongUri
            }
            // ZIP-321: every parameter is `key=value`. One that cannot be read is not skipped,
            // so a padded memo (`memo=YQ==`) is refused rather than silently lost.
            if (query.isNotEmpty() && query.split("&").any { it.split("=").size != 2 }) return AddressUriResult.WrongUri
            // ZIP-321: a request with a `req-` parameter the wallet does not know is invalid
            if (parameters.keys.any { it.startsWith("req-") }) return AddressUriResult.WrongUri
            // Only single-payment requests are supported. Paying one of several payments
            // would send less than was asked for.
            if (parameters.keys.any { zip321IndexRegex.containsMatchIn(it) }) return AddressUriResult.WrongUri

            val queryAddress = parameters["address"]
            if (queryAddress != null) {
                if (rawPath.isNotEmpty()) return AddressUriResult.WrongUri
                rawPath = queryAddress
            }

            parameters["memo"]?.let { encoded ->
                // A memo can only be sent to a shielded address
                if (ZcashRequestUri.isTransparent(rawPath)) return AddressUriResult.WrongUri
                // A memo that cannot be read is refused rather than dropped: the payment
                // would otherwise go out without the reference the recipient asked for
                val memo = decodeZcashMemo(encoded) ?: return AddressUriResult.WrongUri
                parsedUri.parameters[AddressUri.Field.Memo] = memo
            }
        }

        if (function != null) {
            // Only ERC-20 transfer(address,uint256) is supported. Anything else is rejected —
            // a silent fallback into a "native send to contract address" interpretation would
            // let a crafted URI phish a token transfer disguised as a plain coin transfer
            if (function != "transfer") return AddressUriResult.WrongUri
            if (parameters.containsKey(AddressUri.Field.Value.value)) return AddressUriResult.WrongUri

            val contract = rawPath
            val recipient = parameters["address"] ?: return AddressUriResult.WrongUri
            val rawAmount = parameters["uint256"] ?: return AddressUriResult.WrongUri
            if (!isEvmAddress(contract) || !isEvmAddress(recipient)) return AddressUriResult.WrongUri
            val amount = rawAmount.toBigIntegerOrNull() ?: return AddressUriResult.WrongUri
            if (amount.signum() <= 0 || amount.bitLength() > 256) return AddressUriResult.WrongUri

            parsedUri.parameters[AddressUri.Field.TokenUid] = "eip20:${contract.lowercase()}"
            parsedUri.parameters[AddressUri.Field.Value] = amount.toString()
            rawPath = recipient
        }

        parsedUri.value<String>(AddressUri.Field.BlockchainUid)?.let { uid ->
            if (blockchainType?.uid != null && blockchainType.uid != uid) {
                return AddressUriResult.InvalidBlockchainType
            }
        }

        parsedUri.value<String>(AddressUri.Field.TokenUid)?.let { uid ->
            if (tokenType?.id != null && tokenType.id.lowercase() != uid.lowercase()) {
                return AddressUriResult.InvalidTokenType
            }
        }

        parsedUri.address = fullAddress(scheme, rawPath, parsedUri.value(AddressUri.Field.BlockchainUid))
        return AddressUriResult.Uri(parsedUri)
    }

    private fun isEvmAddress(address: String): Boolean {
        return evmAddressRegex.matches(address)
    }

    // ZIP-321 memo: base64url (RFC 4648 §5) without padding, at most 512 bytes, read as UTF-8 text
    private fun decodeZcashMemo(encoded: String): String? =
        encoded.takeIf { base64UrlRegex.matches(it) }
            ?.let { runCatching { Base64.getUrlDecoder().decode(it) }.getOrNull() }
            ?.takeIf { it.size <= ZCASH_MEMO_MAX_BYTES }
            ?.let { bytes ->
                // a strict decoder fails on bytes that are not UTF-8 instead of replacing them
                runCatching { Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)) }.getOrNull()
            }
            ?.toString()
            ?.trimEnd('\u0000')
            // text that reads differently from what it holds is refused, not shown on Send
            ?.takeIf { !hasHiddenControl(it) }

    private fun decodeQueryComponent(value: String): String = try {
        URLDecoder.decode(value.replace("+", "%2B"), "UTF-8")
    } catch (_: IllegalArgumentException) {
        // a malformed percent escape: keep the text as written
        value
    }

    private fun hasDuplicateKeys(query: String): Boolean {
        val keys = query.split("&").filter { it.isNotEmpty() }.map { decodeQueryComponent(it.substringBefore("=")) }
        return keys.size != keys.toSet().size
    }

    // Percent-decoding is applied to zcash requests only (ZIP-321 defines it); other schemes
    // keep their values as written.
    private fun parseQueryParameters(query: String?, decode: Boolean): Map<String, String> {
        val parameters = mutableMapOf<String, String>()

        if (!query.isNullOrBlank()) {
            val keyValuePairs = query.split("&")
            for (pair in keyValuePairs) {
                val parts = pair.split("=")
                if (parts.size == 2) {
                    parameters[if (decode) decodeQueryComponent(parts[0]) else parts[0]] =
                        if (decode) decodeQueryComponent(parts[1]) else parts[1]
                }
            }
        }

        return parameters
    }

    fun uri(addressUri: AddressUri): String {
        val path = addressUri.address.removePrefix(blockchainType?.uriScheme ?: "").removePrefix(":")
        val uriBuilder = Uri.Builder()
            .scheme(blockchainType?.uriScheme)
            .encodedPath(path)

        for ((key, value) in addressUri.parameters) {
            uriBuilder.appendQueryParameter(key.value, value)
        }

        for ((key, value) in addressUri.unhandledParameters) {
            uriBuilder.appendQueryParameter(key, value)
        }

        return uriBuilder
            .build()
            .toString()
            .replace("/", "")
            .replace("%3A", ":")
    }

    companion object {
        private val evmAddressRegex = Regex("^0x[0-9a-fA-F]{40}$")
        private val base64UrlRegex = Regex("^[A-Za-z0-9_-]*$")
        private val zip321IndexRegex = Regex("\\.[0-9]+$")
        private const val ZCASH_MEMO_MAX_BYTES = 512

        // Every format character (Unicode category Cf) is invisible or changes how text around it is
        // shown: bidi embeddings, overrides and isolates (U+202A–U+202E, U+2066–U+2069) can show a
        // memo in another order than it is sent; zero-width space, word joiner, invisible operators
        // (U+2061–U+2064), BOM, soft hyphen and the tag characters (U+E0000–U+E007F, outside the
        // 16-bit range, so the text is read by code point) hide characters. Line and paragraph
        // separators (U+2028/2029) and the blank-looking fillers (U+115F, U+1160, U+3164, U+FFA0,
        // U+180E) do too. A payment link's memo with one of them is refused. The joiners
        // U+200C/U+200D and the marks U+200E/U+200F and U+061C stay: Persian words, right-to-left
        // text and emoji need them.
        private val allowedFormats = setOf(0x200C, 0x200D, 0x200E, 0x200F, 0x061C)
        private val hiddenOthers = setOf(0x2028, 0x2029, 0x115F, 0x1160, 0x3164, 0xFFA0, 0x180E)

        fun hasHiddenControl(text: String): Boolean = text.codePoints().anyMatch { cp ->
            cp in hiddenOthers || (Character.getType(cp) == Character.FORMAT.toInt() && cp !in allowedFormats)
        }

        fun hasUriPrefix(text: String): Boolean {
            return text.split(":").size > 1
        }

        fun addressUri(text: String): AddressUri? {
            if (hasUriPrefix(text)) {
                val abstractUriParse = AddressUriParser(null, null)
                return when (val result = abstractUriParse.parse(text)) {
                    is AddressUriResult.Uri -> {
                        if (BlockchainType.supported.map { it.uriScheme }
                                .contains(result.addressUri.scheme))
                            result.addressUri
                        else
                            null
                    }

                    else -> null
                }
            }
            return null
        }
    }
}

sealed class AddressUriResult {
    object WrongUri : AddressUriResult()
    object InvalidBlockchainType : AddressUriResult()
    object InvalidTokenType : AddressUriResult()
    object NoUri : AddressUriResult()
    class Uri(val addressUri: AddressUri) : AddressUriResult()
}
