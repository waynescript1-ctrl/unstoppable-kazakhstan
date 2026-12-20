package io.horizontalsystems.walletkit.modules.zcashclaim

import java.net.URI
import java.net.URISyntaxException

/** How another wallet wrote its prepaid link. */
enum class OtherWalletFormat {
    /** ZIP 324 as Zodl writes it: `https://<host>/#v=1&key=zgift1…&height=<birthday>`. */
    Zip324,

    /** A payment link from before ZIP 324: `https://<host>/payment-links/open#v1=…` (or `v2=`, `v3=`). */
    LegacyPaymentLink,

    /** A ZIP 324 key as a short code, `zgift1…:<birthday>[:<message>]`. */
    Code,
}

/**
 * A prepaid link made by another Zcash wallet, which this fork's own [ClaimLink] does not read.
 * Its key is a seed: the Zcash SDK (`GiftCard.parse`, `GiftCardRedeemer`) turns it into the
 * link's one-account wallet and sweeps it. This class only recognises the text and gives it the
 * `https` form the SDK parses; it checks the `zgift` key's Bech32m checksum and length so a
 * mistyped link is refused before any wallet is opened.
 *
 * [toString] and [redacted] never show the key; [sdkLink] is the only way to it, for the SDK.
 */
class OtherWalletLink private constructor(
    val format: OtherWalletFormat,
    private val link: String,
    /** The block height the link's wallet starts at, when the link says it. */
    val birthday: Long?,
) {
    /** The `https` form of the link, key included, for the Zcash SDK only. */
    fun sdkLink(): String = link

    /** The link with its key cut out: safe for logs and screens. */
    val redacted: String get() = link.substringBefore('#') + "#…"

    /** A one-way tag of the link, to tell two links apart without keeping either key. */
    val fingerprint: String by lazy {
        ClaimKey.blake2b256(link.toByteArray(Charsets.UTF_8), FINGERPRINT_PERSONAL)
            .take(8).joinToString("") { "%02x".format(it) }
    }

    override fun equals(other: Any?) = other is OtherWalletLink && other.link == link
    override fun hashCode() = link.hashCode()
    override fun toString() = "OtherWalletLink($format, $redacted)"

    companion object {
        /** Where a code gets its web form; the SDK reads the fragment, not the host. */
        const val CODE_LINK_BASE = "https://unstoppable.money/prepaid"
        private const val KEY_HRP = "zgift"
        private const val KEY_BYTES = 32
        private const val LEGACY_PATH = "/payment-links/open"
        private val LEGACY_VERSIONS = listOf("v1", "v2", "v3")
        private val FINGERPRINT_PERSONAL = "UKZ_OtherLinkfp_".toByteArray(Charsets.US_ASCII)
        private val codePattern = Regex("^($KEY_HRP[a-z0-9]*1[a-z0-9]+):([0-9]{1,10})(?::([A-Za-z0-9%._~-]+))?$", RegexOption.IGNORE_CASE)
        private val heightPattern = Regex("^[0-9]{1,10}$")
        private val whitespace = Regex("\\s+")
        // links never end in these, but a sentence around a pasted link often does
        private const val WORD_PUNCTUATION = "()[]<>\"'.,;!?"

        /** The first prepaid link of another wallet in [text] (a message may wrap it), else null. */
        fun find(text: String): OtherWalletLink? =
            text.trim().split(whitespace).firstNotNullOfOrNull { word -> parse(word.trim { it in WORD_PUNCTUATION }) }

        /** [text] as a whole read as such a link; null for anything else, this fork's own links included. */
        fun parse(text: String): OtherWalletLink? = parseCode(text) ?: parseLink(text)

        private fun parseCode(text: String): OtherWalletLink? {
            val match = codePattern.matchEntire(text) ?: return null
            val key = match.groupValues[1].lowercase()
            val height = match.groupValues[2]
            val desc = match.groupValues[3].takeIf { it.isNotEmpty() }?.let { "&desc=$it" }.orEmpty()
            return if (validKey(key)) {
                OtherWalletLink(OtherWalletFormat.Code, "$CODE_LINK_BASE#v=1&key=$key&height=$height$desc", height.toLongOrNull())
            } else {
                null
            }
        }

        private fun parseLink(text: String): OtherWalletLink? {
            val uri = try {
                URI(text)
            } catch (_: URISyntaxException) {
                return null
            }
            val scheme = uri.scheme?.lowercase() ?: return null
            // a wallet's own scheme (such as unstoppable://) has no web host: what URI calls its host is a path
            val appScheme = scheme != "https" && scheme.startsWith("unstoppable")
            if (scheme != "https" && !appScheme) return null
            val fragment = uri.rawFragment?.takeIf { it.isNotEmpty() } ?: return null
            val path = (if (appScheme) uri.rawAuthority?.let { "/$it" }.orEmpty() else "") + uri.rawPath.orEmpty()
            val base = if (appScheme) URI(CODE_LINK_BASE).let { "https://${it.host}" } else "https://${uri.rawAuthority ?: return null}"
            val https = "$base${path.ifEmpty { "/" }}#$fragment"
            val params = fragment.split('&').map { it.substringBefore('=') to it.substringAfter('=', "") }
            val names = params.map { it.first.lowercase() }
            return when {
                isZip324(params, names) -> OtherWalletLink(
                    OtherWalletFormat.Zip324,
                    https,
                    params.first { it.first.equals("height", ignoreCase = true) }.second.toLong(),
                )
                isLegacy(path, params) -> OtherWalletLink(OtherWalletFormat.LegacyPaymentLink, https, null)
                else -> null
            }
        }

        // each name once, a valid zgift key and a birthday height; other fields are the SDK's to read
        private fun isZip324(params: List<Pair<String, String>>, names: List<String>): Boolean {
            val key = params.singleOrNull { it.first.equals("key", ignoreCase = true) }?.second
            val height = params.singleOrNull { it.first.equals("height", ignoreCase = true) }?.second
            return names.size == names.toSet().size && key != null && validKey(key) &&
                height != null && heightPattern.matches(height)
        }

        private fun isLegacy(path: String, params: List<Pair<String, String>>): Boolean =
            path.endsWith(LEGACY_PATH) && params.size == 1 &&
                params[0].first in LEGACY_VERSIONS && params[0].second.isNotEmpty()

        private fun validKey(key: String): Boolean {
            val decoded = ClaimBech32.decode(key, bech32m = true) ?: return false
            return decoded.first.startsWith(KEY_HRP) && decoded.second.size == KEY_BYTES
        }
    }
}
