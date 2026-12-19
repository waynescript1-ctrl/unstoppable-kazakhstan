package io.horizontalsystems.walletkit.modules.zcashmemojournal

/**
 * A Zcash text memo read as a public-fund memo (the AQ1 format of the Ashyq Qor fund):
 *
 *     AQ1|slug|DONORCODE|note              donation
 *     AQ1|slug|OUT|[P<id>|[M<n>|]]receipt  spend (milestone n of proposal id)
 *     AQ1|slug|VOTE|P<id>|CODE|yes/no|<level>.<key>    vote
 *     AQ1|slug|PROP|P<id>|<sha256 hex>     proposal anchor
 *
 * A memo that does not match is [Plain] (shown as is), an empty one is [Empty]. Parsing never
 * throws: any input, including invalid or oversize text, ends in one of these cases.
 */
sealed interface FundMemo {
    data object Empty : FundMemo
    data class Plain(val text: String) : FundMemo
    data class Donation(val slug: String, val code: String, val note: String) : FundMemo
    /**
     * A spend. [receipt] is the text after the proposal, a milestone label included, as the
     * fund's reference parser gives it; [milestone] is the n of an `M<n>|` label (1 to 99), read
     * only under a proposal, as the fund's governance tally reads it, and [note] the receipt
     * without that label.
     */
    data class Spend(val slug: String, val proposal: Long?, val receipt: String, val milestone: Int? = null) : FundMemo {
        val note: String
            get() = if (milestone == null) receipt else receipt.substringAfter('|').trim()
    }
    data class Vote(val slug: String, val proposal: Long, val code: String, val yes: Boolean, val level: Int, val key: String) : FundMemo
    data class Anchor(val slug: String, val proposal: Long, val digest: String) : FundMemo

    companion object {
        const val MAX_MEMO_BYTES = 512

        private const val CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
        private const val CHECK_SYMBOLS = CROCKFORD + "*~\$=U"
        private val slugRegex = Regex("[a-z0-9]([a-z0-9-]{0,46}[a-z0-9])?")
        private val proposalRegex = Regex("[Pp]?([1-9][0-9]{0,8})")
        private val spendProposalRegex = Regex("^[Pp]([1-9][0-9]{0,8})[ \\t]*\\|[ \\t]*(.*)$", RegexOption.DOT_MATCHES_ALL)
        private val milestoneRegex = Regex("^[Mm]([1-9][0-9]?)[ \\t]*\\|[ \\t]*(.*)$", RegexOption.DOT_MATCHES_ALL)
        private val keyRegex = Regex("[0-9]{1,3}\\.[$CROCKFORD]{16}")
        private val digestRegex = Regex("[0-9a-f]{64}")
        private val invisibleTypes = setOf(
            Character.CONTROL, Character.FORMAT, Character.SURROGATE,
            Character.PRIVATE_USE, Character.UNASSIGNED,
        )

        /** Reads [raw], the decoded text of one memo; null stands for no memo. */
        fun parse(raw: String?): FundMemo {
            // as the reference parser: trailing NULs of the memo field go, a leading one stays
            val text = raw?.trimEnd('\u0000')?.trimUnicode()
            return when {
                text.isNullOrEmpty() -> Empty
                text.toByteArray(Charsets.UTF_8).size > MAX_MEMO_BYTES -> Plain(display(text))
                // nothing to show (only NULs and spaces) reads as no memo, as before
                else -> parseAq1(text) ?: display(text).let { if (it.isEmpty()) Empty else Plain(it) }
            }
        }

        /** The text shown to a person: invisible and control characters removed, spaces collapsed. */
        fun display(text: String): String {
            val sb = StringBuilder(text.length)
            var lastSpace = false
            var i = 0
            while (i < text.length) {
                val cp = text.codePointAt(i)
                i += Character.charCount(cp)
                if (Character.isWhitespace(cp) || Character.isSpaceChar(cp)) {
                    if (!lastSpace && sb.isNotEmpty()) sb.append(' ')
                    lastSpace = true
                } else if (Character.getType(cp).toByte() !in invisibleTypes) {
                    sb.appendCodePoint(cp)
                    lastSpace = false
                }
            }
            return sb.toString().trimEnd()
        }

        private fun parseAq1(text: String): FundMemo? {
            val parts = text.split('|', limit = 4)
            // at least three fields, the first three in ASCII, the first one AQ1
            val isAq1 = parts.size >= 3 &&
                parts.take(3).none { part -> part.any { it.code > 127 } } &&
                parts[0].trimBlank().uppercase() == "AQ1"
            val slug = parts.getOrNull(1)?.trimBlank()?.lowercase()
            if (!isAq1 || slug == null || !slugRegex.matches(slug)) return null
            val marker = parts[2].trimBlank()
            val rest = parts.getOrNull(3)?.trimUnicode() ?: ""

            return when (marker.uppercase()) {
                "OUT" -> {
                    val m = spendProposalRegex.matchEntire(rest)
                    if (m != null) {
                        val receipt = m.groupValues[2].trimUnicode()
                        val milestone = milestoneRegex.matchEntire(receipt)?.groupValues?.get(1)?.toInt()
                        Spend(slug, m.groupValues[1].toLong(), display(receipt), milestone)
                    } else {
                        Spend(slug, null, display(rest))
                    }
                }

                "VOTE" -> parseVote(slug, rest)
                "PROP" -> parseAnchor(slug, rest)
                else -> normalizeCode(marker)?.let { code -> Donation(slug, code, display(rest)) }
            }
        }

        private fun parseVote(slug: String, rest: String): FundMemo? {
            val fields = asciiFields(rest, count = 4) ?: return null
            val proposal = proposalNumber(fields[0])
            val code = normalizeCode(fields[1])
            val yes = when (fields[2].lowercase()) {
                "yes" -> true
                "no" -> false
                else -> null
            }
            val levelAndKey = fields[3].uppercase().takeIf { keyRegex.matches(it) }
            val level = levelAndKey?.substringBefore('.')?.toInt()
            val key = levelAndKey?.substringAfter('.').orEmpty()
            return when {
                proposal == null || code == null -> null
                yes == null || level == null -> null
                else -> Vote(slug, proposal, code, yes, level, key)
            }
        }

        private fun parseAnchor(slug: String, rest: String): FundMemo? {
            val fields = asciiFields(rest, count = 2) ?: return null
            val proposal = proposalNumber(fields[0])
            val digest = fields[1].takeIf { digestRegex.matches(it) }
            return if (proposal != null && digest != null) Anchor(slug, proposal, digest) else null
        }

        /** The `|`-separated fields of [rest], or null when it is not ASCII or the count differs. */
        private fun asciiFields(rest: String, count: Int): List<String>? =
            rest.takeIf { text -> text.none { it.code > 127 } }
                ?.split('|')
                ?.map { it.trimBlank() }
                ?.takeIf { it.size == count }

        private fun proposalNumber(value: String) =
            proposalRegex.matchEntire(value.trimUnicode())?.groupValues?.get(1)?.toLong()

        /** An 8-character donor code, or 9 with a matching check symbol; null when it is neither. */
        internal fun normalizeCode(value: String): String? {
            val code = value.trimUnicode().uppercase()
                .replace('I', '1').replace('L', '1').replace('O', '0')
                .filter { it != '-' && it != ' ' }
            val body = code.take(8)
            // the check symbol is computed only once the body is known to be Crockford base32
            val valid = body.all { it in CROCKFORD } && when (code.length) {
                8 -> true
                9 -> code[8] == checkSymbol(body)
                else -> false
            }
            return body.takeIf { valid }
        }

        private fun checkSymbol(body: String): Char {
            val v = body.fold(0L) { acc, c -> acc * 32 + CROCKFORD.indexOf(c) }
            return CHECK_SYMBOLS[(v % 37).toInt()]
        }

        private fun String.trimBlank() = trim(' ', '\t')

        // Python's str.strip(): every whitespace character, NUL not among them
        private fun String.trimUnicode() =
            trim { it.isWhitespace() || Character.isSpaceChar(it) || it == '\u0085' }
    }
}
