package io.horizontalsystems.walletkit.modules.zcashclaim

import org.bouncycastle.crypto.digests.Blake2bDigest
import java.math.BigDecimal
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.SecureRandom

/**
 * The 256-bit key of a claim link: whoever holds it can spend the one note it funds. It is never
 * printed: [toString] says only that it is hidden, and [fingerprint] is a one-way tag that lets a
 * wallet remember a link without keeping the key.
 */
class ClaimKey private constructor(private val bytes: ByteArray) {
    init {
        require(bytes.size == KEY_BYTES) { "a claim key is 32 bytes" }
    }

    /** A copy of the key bytes, for the Zcash SDK only (spending key `sk` of ZIP 324). */
    fun bytes(): ByteArray = bytes.copyOf()

    /** 16 hex characters of BLAKE2b-256 under a personalisation of this fork; not the key. */
    val fingerprint: String by lazy {
        blake2b256(bytes, FINGERPRINT_PERSONAL).take(FINGERPRINT_BYTES).joinToString("") { "%02x".format(it) }
    }

    override fun equals(other: Any?) = other is ClaimKey && other.bytes.contentEquals(bytes)
    override fun hashCode() = bytes.contentHashCode()
    override fun toString() = "ClaimKey(hidden, fp=$fingerprint)"

    companion object {
        const val KEY_BYTES = 32
        private const val FINGERPRINT_BYTES = 8
        private val PAYMENT_URI_PERSONAL = "Zcash_PaymentURI".toByteArray(Charsets.US_ASCII)
        private val FINGERPRINT_PERSONAL = "UKZ_ClaimLink_fp".toByteArray(Charsets.US_ASCII)

        /** A fresh random key; such a link cannot be recovered from the wallet's seed. */
        fun random(random: SecureRandom = SecureRandom()): ClaimKey =
            ClaimKey(ByteArray(KEY_BYTES).also { random.nextBytes(it) })

        /**
         * ZIP 324: `key = BLAKE2b-256(extended spending key, personal = "Zcash_PaymentURI")`, where
         * the extended spending key is the sender's ZIP 32 key at `m_Sapling/324'/coin_type'/payment_index'`
         * (derived by the Zcash SDK, not here). A wallet can then find its own unclaimed links again
         * from its seed ([ClaimIndexBook]).
         */
        fun fromExtendedSpendingKey(extendedSpendingKey: ByteArray): ClaimKey =
            ClaimKey(blake2b256(extendedSpendingKey, PAYMENT_URI_PERSONAL))

        internal fun of(bytes: ByteArray): ClaimKey? = bytes.takeIf { it.size == KEY_BYTES }?.let { ClaimKey(it.copyOf()) }

        internal fun blake2b256(data: ByteArray, personal: ByteArray): ByteArray {
            val digest = Blake2bDigest(null, KEY_BYTES, null, personal)
            digest.update(data, 0, data.size)
            return ByteArray(KEY_BYTES).also { digest.doFinal(it, 0) }
        }
    }
}

enum class ClaimNetwork(val host: String, val keyHrp: String) {
    // ZIP 324 names pay.withzcash.com; the key's prefix is not fixed by the draft, these two are ours.
    Mainnet("pay.withzcash.com", "zkey"),
    Testnet("pay.testzcash.com", "zkeytest"),
}

/**
 * A claim link in the form of the ZIP 324 draft:
 * `https://pay.withzcash.com:65536/v1#amount=1.23&desc=Lunch&key=zkey1…`.
 *
 * Port 65536 is not a valid TCP port on purpose: a browser cannot send the link anywhere, and the
 * key is in the fragment, which browsers never send to a server either. [amount] is what the
 * recipient gets after paying the claim's fee ([FEE]); the sender funds [fundedAmount].
 *
 * [toString] hides the key; [uri] is the only way to get the full link, for the share sheet.
 */
class ClaimLink(
    val network: ClaimNetwork,
    val amount: BigDecimal,
    val desc: String?,
    val key: ClaimKey,
) {
    init {
        require(validAmount(amount)) { "amount out of range" }
    }

    /** What the sender puts into the link's note: [amount] plus the claim's fee. */
    val fundedAmount: BigDecimal get() = amount + FEE

    val uri: String
        get() = "https://${network.host}:$PORT$PATH#" + listOfNotNull(
            "amount=" + amount.stripTrailingZeros().toPlainString(),
            desc?.takeIf { it.isNotEmpty() }?.let { "desc=" + encode(it) },
            "key=" + ClaimBech32.encode(network.keyHrp, key.bytes()),
        ).joinToString("&")

    /** The link with the key cut out: safe for logs, screens and support messages. */
    val redacted: String get() = uri.substringBefore("&key=") + "&key=…"

    override fun toString() = "ClaimLink($redacted)"

    companion object {
        const val PORT = 65536
        const val PATH = "/v1"

        /** The draft writes both `/v1` (examples) and `/payment/v1` (syntax); both are read. */
        private val PATHS = setOf("/v1", "/payment/v1")

        /**
         * Fee of the claim transaction: one note of the link into the recipient's address. ZIP 324
         * writes 0.00001 ZEC, the fee before ZIP 317; under ZIP 317 such a transaction has 2
         * logical actions at 5 000 zatoshi each, 0.0001 ZEC, and a claim funded with less would
         * leave the recipient short of [amount].
         */
        val FEE = BigDecimal("0.0001")
        private val MAX = BigDecimal("21000000")
        private const val DESC_MAX_BYTES = 512
        private val amountRegex = Regex("^[0-9]+(\\.[0-9]{1,8})?$")

        fun create(network: ClaimNetwork, amount: BigDecimal, desc: String?, key: ClaimKey = ClaimKey.random()) =
            ClaimLink(network, amount, desc, key)

        fun validAmount(amount: BigDecimal) =
            amount.signum() > 0 && amount.stripTrailingZeros().scale() <= 8 && amount + FEE <= MAX

        /**
         * Reads a claim link strictly; null for anything else. The parameters come in the draft's
         * order (amount, optional desc, key), each once; no query, no user info, nothing after them.
         */
        fun parse(text: String): ClaimLink? {
            val network = ClaimNetwork.values().firstOrNull { text.startsWith("https://${it.host}:$PORT/") }
            val rest = network?.let { text.removePrefix("https://${it.host}:$PORT") }
            val values = rest?.takeIf { '#' in it && it.substringBefore('#') in PATHS }
                ?.let { fragment(it.substringAfter('#')) }
            val amount = values?.get("amount")?.let { readAmount(it) }
            val descText = values?.get("desc")
            val desc = descText?.let { readDesc(it) }
            val key = values?.get("key")?.let { ClaimBech32.decode(it) }
                ?.takeIf { it.first == network?.keyHrp }
                ?.let { ClaimKey.of(it.second) }
            val complete = network != null && amount != null && key != null && (descText == null || desc != null)
            return if (complete) ClaimLink(network!!, amount!!, desc, key!!) else null
        }

        /** The fragment's parameters in the draft's order, each once and nothing else; null otherwise. */
        private fun fragment(text: String): Map<String, String>? {
            val pairs = text.split('&').map { part -> part.substringBefore('=') to part.substringAfter('=', "") }
            val names = pairs.map { it.first }
            val ordered = names == listOf("amount", "key") || names == listOf("amount", "desc", "key")
            return pairs.takeIf { ordered && it.none { (_, v) -> v.isEmpty() } }?.toMap()
        }

        private fun readAmount(text: String): BigDecimal? =
            text.takeIf { amountRegex.matches(it) }?.toBigDecimal()?.takeIf { validAmount(it) }

        private fun readDesc(text: String): String? = decode(text)?.takeIf { desc ->
            desc.isNotEmpty() && desc.toByteArray().size <= DESC_MAX_BYTES && desc.none { it.isISOControl() }
        }

        private fun encode(text: String) = URLEncoder.encode(text, "UTF-8").replace("+", "%20")

        private fun decode(text: String): String? =
            if ('+' in text) null else runCatching { URLDecoder.decode(text, "UTF-8") }.getOrNull()
    }
}
