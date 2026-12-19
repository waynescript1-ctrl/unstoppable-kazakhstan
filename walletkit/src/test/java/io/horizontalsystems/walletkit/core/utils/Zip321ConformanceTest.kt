package io.horizontalsystems.walletkit.core.utils

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.horizontalsystems.walletkit.entities.AddressUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.security.MessageDigest

/**
 * The 147 ZIP-321 vectors of zip321-kit (`zip321-vectors.json`, byte-identical copy of the file
 * on the `ideas` branch at 65ff5b6239bc) run through [AddressUriParser], the parser the wallet
 * uses for scanned and pasted `zcash:` links.
 *
 * Every vector ends in one of these groups, and the lists below name every vector that is not in
 * the first one, so a change of the parser's behaviour on any vector fails this test:
 * - agrees: a valid vector is accepted with the same address, amount, memo, label and message,
 *   or an invalid vector is refused;
 * - [refusedOnPurpose]: valid ZIP-321, refused by a rule the parser states on purpose;
 * - [addressLeftToSdk]: invalid only because of its address; the URI parser does not check
 *   addresses, the Send screen does with the Zcash SDK (native code, not run in this JVM test);
 * - [knownMismatches]: the parser differs from ZIP-321 without a stated reason.
 *
 * Fields compared: address, amount (in zatoshi), memo (as UTF-8 bytes; the wallet drops trailing
 * zero bytes), label, message. `asset` and `other_params` are not exposed by the parser.
 */
class Zip321ConformanceTest {
    private val parser = AddressUriParser(null, null)

    private enum class Outcome { AGREES, REFUSED_VALID, FIELDS_DIFFER, ACCEPTED_INVALID }

    private class Vector(val id: String, val uri: String, val valid: Boolean, val error: String?, val json: JsonObject)

    private val fileBytes: ByteArray by lazy {
        javaClass.classLoader!!.getResource("zip321-vectors.json")!!.readBytes()
    }

    private val root: JsonObject by lazy { JsonParser.parseString(String(fileBytes, Charsets.UTF_8)).asJsonObject }

    private val vectors: List<Vector> by lazy {
        root.getAsJsonArray("vectors").map { it.asJsonObject }.map {
            Vector(it.str("id")!!, it.str("uri")!!, it.get("valid").asBoolean, it.str("error"), it)
        }
    }

    private fun JsonObject.str(key: String): String? = get(key)?.takeUnless(JsonElement::isJsonNull)?.asString

    // `AddressUriParser(null, null)` returns any scheme it can read; the wallet uses a link only
    // when its scheme is a supported one (`AddressUriParser.addressUri`), here `zcash`
    private fun accepted(uri: String): AddressUri? =
        (parser.parse(uri) as? AddressUriResult.Uri)?.addressUri?.takeIf { it.scheme == "zcash" }

    private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it) }

    private fun fieldDiffs(expected: JsonObject, actual: AddressUri): List<String> {
        val diffs = mutableListOf<String>()
        if (expected.str("address") != actual.address) diffs += "address"
        val zat = expected.str("amount_zat")?.let(::BigDecimal)
        val actualZat = (actual.amount as? AddressUri.Amount.Decimals)?.value?.movePointRight(8)
        val amountAgrees = if (zat == null) actual.amount == null else actualZat != null && actualZat.compareTo(zat) == 0
        if (!amountAgrees) diffs += "amount"
        val memoHex = expected.str("memo_hex")?.replace(Regex("(00)+$"), "")
        if (memoHex != actual.memo?.let { hex(it.toByteArray(Charsets.UTF_8)) }) diffs += "memo"
        if (expected.str("label") != actual.label) diffs += "label"
        if (expected.str("message") != actual.message) diffs += "message"
        return diffs
    }

    private fun outcome(v: Vector): Outcome {
        val result = accepted(v.uri)
        return when {
            !v.valid -> if (result == null) Outcome.AGREES else Outcome.ACCEPTED_INVALID
            result == null -> Outcome.REFUSED_VALID
            else -> {
                val payments = v.json.getAsJsonArray("payments")
                if (payments.size() == 1 && fieldDiffs(payments[0].asJsonObject, result).isEmpty()) {
                    Outcome.AGREES
                } else {
                    Outcome.FIELDS_DIFFER
                }
            }
        }
    }

    private val refusedOnPurpose: Map<String, String> = mapOf(
        // "Only single-payment requests are supported. Paying one of several payments would send
        // less than was asked for."
        "zip-valid-two-recipients" to "several payments",
        "multi-sparse-indices" to "several payments",
        "multi-order-free" to "several payments",
        "multi-path-plus-indexed" to "several payments",
        // the wallet knows no `req-` parameter, so `req-asset` is refused
        "zip-valid-assets-fixed" to "req-asset",
        "asset-ua-orchard" to "req-asset",
        // the memo is shown and sent as text: bytes that are not UTF-8 are refused, not altered
        "memo-512" to "memo is not UTF-8 text",
        "memo-dash-underscore" to "memo is not UTF-8 text",
    )

    // invalid only because of the address (checksum, encoding, Sprout, wrong receivers, network,
    // a character outside the address); the URI parser leaves addresses to the Send screen
    private val addressLeftToSdk = setOf(
        "addr-sapling-mixedcase", "addr-t1-checksum", "addr-zs-checksum", "addr-ua-checksum",
        "addr-sapling-bech32m", "addr-sprout", "addr-garbage", "addr-btc", "addr-ua-transparent-only",
        "addr-ua-p2pkh-and-p2sh", "addr-ua-descending", "addr-ua-wrong-padding",
        "addr-ua-rev2-zu-transparent", "network-context-mismatch", "path-bad-char",
    )
    private val addressErrors = setOf(
        "INVALID_ADDRESS", "SPROUT_NOT_ALLOWED", "NETWORK_MISMATCH", "ADDRESS_SYNTAX",
    )

    private val knownMismatches: Map<String, Outcome> = mapOf(
        // valid links refused: fail closed, the user cannot pay them by scanning
        "empty-params-between" to Outcome.REFUSED_VALID, // `&&`: every parameter must be key=value
        "unknown-optional-valueless" to Outcome.REFUSED_VALID, // `&flag` without `=`
        "scheme-uppercase" to Outcome.REFUSED_VALID, // `ZCASH:` is not matched as `zcash`
        // `AMOUNT=1` is not read as `amount`: the link opens without its amount
        "key-uppercase" to Outcome.FIELDS_DIFFER,
        // invalid links accepted
        "zip-invalid-pct-in-amount" to Outcome.ACCEPTED_INVALID, // amount=1%30 read as 10
        "zip-invalid-pct-in-name" to Outcome.ACCEPTED_INVALID, // %61mount read as amount
        "zip-invalid-pct-in-address" to Outcome.ACCEPTED_INVALID, // %74m... read as tm...
        "memo-pct" to Outcome.ACCEPTED_INVALID, // memo=SG%6B read as SGk
        "memo-noncanonical" to Outcome.ACCEPTED_INVALID, // SGl decodes to "Hi" like SGk
        "key-case-duplicate" to Outcome.ACCEPTED_INVALID, // amount=1&Amount=2: 1 is used
        "label-bad-utf8" to Outcome.ACCEPTED_INVALID, // %FF in a label
        "label-slash" to Outcome.ACCEPTED_INVALID, // '/' in a message
        "fragment" to Outcome.ACCEPTED_INVALID, // #x is dropped
        "name-starts-digit" to Outcome.ACCEPTED_INVALID, // unknown names are ignored, not checked
        "name-underscore" to Outcome.ACCEPTED_INVALID,
        "addr-ua-rev2-tu-memo" to Outcome.ACCEPTED_INVALID, // `tutest1` not known as transparent
        "zip-invalid-authority" to Outcome.ACCEPTED_INVALID, // zcash://t... gives address //t...
        // accepted with an empty address
        "amount-only" to Outcome.ACCEPTED_INVALID,
        "unknown-only" to Outcome.ACCEPTED_INVALID,
        "no-payments" to Outcome.ACCEPTED_INVALID,
        "empty-address-param" to Outcome.ACCEPTED_INVALID,
        "index-empty" to Outcome.ACCEPTED_INVALID, // `address.` is ignored
        "index-negative" to Outcome.ACCEPTED_INVALID, // `address.-1` is ignored
        "index-nonnumeric" to Outcome.ACCEPTED_INVALID, // `address.a` is ignored
    )

    private fun expectedOutcome(id: String): Outcome = when (id) {
        in refusedOnPurpose -> Outcome.REFUSED_VALID
        in addressLeftToSdk -> Outcome.ACCEPTED_INVALID
        else -> knownMismatches[id] ?: Outcome.AGREES
    }

    @Test
    fun fixture_isTheKitFileUnchanged() {
        val sha256 = hex(MessageDigest.getInstance("SHA-256").digest(fileBytes))
        assertEquals("3429dff13b6cd51bdf67c5574a48215c2a3b52fd6d25fa4f89f65355093e7bc4", sha256)
        assertEquals(147, root.get("count").asInt)
        assertEquals(147, vectors.size)
        assertEquals(147, vectors.map { it.id }.toSet().size)
    }

    @Test
    fun lists_coverEveryVectorOnce() {
        val ids = vectors.map { it.id }.toSet()
        val listed = refusedOnPurpose.keys.toList() + addressLeftToSdk + knownMismatches.keys
        assertEquals("a vector is listed twice", listed.size, listed.toSet().size)
        assertTrue("listed ids not in the file: ${listed - ids}", ids.containsAll(listed))

        val agrees = ids.size - listed.size
        assertEquals(100, agrees)
        assertEquals(8, refusedOnPurpose.size)
        assertEquals(15, addressLeftToSdk.size)
        assertEquals(24, knownMismatches.size)
        assertEquals(147, agrees + refusedOnPurpose.size + addressLeftToSdk.size + knownMismatches.size)
    }

    @Test
    fun everyVector_hasItsListedOutcome() {
        val wrong = vectors.mapNotNull { v ->
            val actual = outcome(v)
            val expected = expectedOutcome(v.id)
            if (actual == expected) null else "${v.id}: expected $expected, got $actual (${v.uri})"
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    // fail closed: an invalid link may pass the URI parser only if it is listed above
    @Test
    fun invalidVectors_areNotAcceptedUnlessListed() {
        val accepted = vectors.filter { !it.valid && accepted(it.uri) != null }.map { it.id }.toSet()
        val listed = addressLeftToSdk + knownMismatches.filterValues { it == Outcome.ACCEPTED_INVALID }.keys
        assertEquals(listed, accepted)
    }

    @Test
    fun addressLeftToSdk_holdsOnlyAddressErrors() {
        val errors = vectors.filter { it.id in addressLeftToSdk }.map { it.error }.toSet()
        assertTrue("$errors", addressErrors.containsAll(errors))
    }

    @Test
    fun refusedOnPurpose_areValidVectorsRefusedAsWrongUri() {
        for (v in vectors.filter { it.id in refusedOnPurpose }) {
            assertTrue(v.id, v.valid)
            assertEquals(v.id, AddressUriResult.WrongUri, parser.parse(v.uri))
        }
    }

    @Test
    fun acceptedValidVectors_matchEveryField() {
        for (v in vectors.filter { it.valid && expectedOutcome(it.id) == Outcome.AGREES }) {
            val payment = v.json.getAsJsonArray("payments").single().asJsonObject
            assertEquals(v.id, emptyList<String>(), fieldDiffs(payment, accepted(v.uri)!!))
        }
    }
}
