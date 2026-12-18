package io.horizontalsystems.walletkit.modules.zcashmemojournal

/**
 * A Zcash text memo read as a public-fund memo (the AQ1 format of the Ashyq Qor fund):
 *
 *     AQ1|slug|DONORCODE|note              donation
 *     AQ1|slug|OUT|[P<id>|]receipt         spend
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
    data class Spend(val slug: String, val proposal: Long?, val receipt: String) : FundMemo
    data class Vote(val slug: String, val proposal: Long, val code: String, val yes: Boolean, val level: Int) : FundMemo
    data class Anchor(val slug: String, val proposal: Long, val digest: String) : FundMemo

    companion object {
        const val MAX_MEMO_BYTES = 512

        private const val CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
        private const val CHECK_SYMBOLS = CROCKFORD + "*~\$=U"
        private val slugRegex = Regex("[a-z0-9]([a-z0-9-]{0,46}[a-z0-9])?")
        private val proposalRegex = Regex("[Pp]?([1-9][0-9]{0,8})")
        private val spendProposalRegex = Regex("^[Pp]([1-9][0-9]{0,8})[ \\t]*\\|[ \\t]*(.*)$", RegexOption.DOT_MATCHES_ALL)
        private val keyRegex = Regex("[0-9]{1,3}\\.[$CROCKFORD]{16}")
        private val digestRegex = Regex("[0-9a-f]{64}")

        /** Reads [raw], the decoded text of one memo; null stands for no memo. */
        fun parse(raw: String?): FundMemo {
            if (raw == null) return Empty
            val text = raw.trimUnicode()
            if (text.isEmpty()) return Empty
            if (text.toByteArray(Charsets.UTF_8).size > MAX_MEMO_BYTES) return Plain(display(text))
            return parseAq1(text) ?: Plain(display(text))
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
                    continue
                }
                when (Character.getType(cp).toByte()) {
                    Character.CONTROL, Character.FORMAT, Character.SURROGATE,
                    Character.PRIVATE_USE, Character.UNASSIGNED -> continue
                }
                sb.appendCodePoint(cp)
                lastSpace = false
            }
            return sb.toString().trimEnd()
        }

        private fun parseAq1(text: String): FundMemo? {
            val parts = text.split('|', limit = 4)
            if (parts.size < 3) return null
            if (parts.take(3).any { part -> part.any { it.code > 127 } }) return null
            if (parts[0].trimBlank().uppercase() != "AQ1") return null
            val slug = parts[1].trimBlank().lowercase()
            if (!slugRegex.matches(slug)) return null
            val marker = parts[2].trimBlank()
            val rest = parts.getOrNull(3)?.trimUnicode() ?: ""

            return when (marker.uppercase()) {
                "OUT" -> {
                    val m = spendProposalRegex.matchEntire(rest)
                    if (m != null) {
                        Spend(slug, m.groupValues[1].toLong(), display(m.groupValues[2]))
                    } else {
                        Spend(slug, null, display(rest))
                    }
                }

                "VOTE" -> parseVote(slug, rest)
                "PROP" -> parseAnchor(slug, rest)
                else -> {
                    val code = normalizeCode(marker) ?: return null
                    Donation(slug, code, display(rest))
                }
            }
        }

        private fun parseVote(slug: String, rest: String): FundMemo? {
            if (rest.any { it.code > 127 }) return null
            val fields = rest.split('|').map { it.trimBlank() }
            if (fields.size != 4) return null
            val proposal = proposalRegex.matchEntire(fields[0])?.groupValues?.get(1)?.toLong() ?: return null
            val code = normalizeCode(fields[1]) ?: return null
            val yes = when (fields[2].lowercase()) {
                "yes" -> true
                "no" -> false
                else -> return null
            }
            val key = fields[3].uppercase()
            if (!keyRegex.matches(key)) return null
            return Vote(slug, proposal, code, yes, key.substringBefore('.').toInt())
        }

        private fun parseAnchor(slug: String, rest: String): FundMemo? {
            if (rest.any { it.code > 127 }) return null
            val fields = rest.split('|').map { it.trimBlank() }
            if (fields.size != 2) return null
            val proposal = proposalRegex.matchEntire(fields[0])?.groupValues?.get(1)?.toLong() ?: return null
            if (!digestRegex.matches(fields[1])) return null
            return Anchor(slug, proposal, fields[1])
        }

        /** An 8-character donor code, or 9 with a matching check symbol; null when it is neither. */
        internal fun normalizeCode(value: String): String? {
            val code = value.uppercase()
                .replace('I', '1').replace('L', '1').replace('O', '0')
                .filter { it != '-' && it != ' ' }
            if (code.length != 8 && code.length != 9) return null
            val body = code.take(8)
            if (body.any { it !in CROCKFORD }) return null
            if (code.length == 9) {
                var v = 0L
                body.forEach { v = v * 32 + CROCKFORD.indexOf(it) }
                if (code[8] != CHECK_SYMBOLS[(v % 37).toInt()]) return null
            }
            return body
        }

        private fun String.trimBlank() = trim(' ', '\t')

        private fun String.trimUnicode() =
            trim { it == '\u0000' || it.isWhitespace() || Character.isSpaceChar(it) }
    }
}
