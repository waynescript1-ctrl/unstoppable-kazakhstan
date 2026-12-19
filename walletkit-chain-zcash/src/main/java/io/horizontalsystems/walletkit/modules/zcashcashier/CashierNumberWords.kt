package io.horizontalsystems.walletkit.modules.zcashcashier

/**
 * Whole numbers from 0 to 999 999 999 in words, in Kazakh, Russian and English, for the voice
 * that announces a payment. Lower case; the caller capitalises the start of a sentence.
 */
object CashierNumberWords {
    const val MAX = 999_999_999L

    private const val THOUSAND = 1000
    private const val HUNDRED = 100
    private const val TEN = 10
    private const val TEEN_END = 20

    fun words(language: VoiceLanguage, number: Long): String {
        require(number in 0..MAX) { "out of range" }
        return when (language) {
            VoiceLanguage.Kk -> kazakh(number)
            VoiceLanguage.Ru -> russian(number)
            VoiceLanguage.En -> english(number)
        }
    }

    // Kazakh: "бір мың бес жүз", "жүз бір", "бір миллион"; a hundred alone is "жүз"
    private val kkUnits = listOf("нөл", "бір", "екі", "үш", "төрт", "бес", "алты", "жеті", "сегіз", "тоғыз")
    private val kkTens = listOf("", "он", "жиырма", "отыз", "қырық", "елу", "алпыс", "жетпіс", "сексен", "тоқсан")

    private fun kazakh(number: Long): String {
        if (number == 0L) return kkUnits[0]
        val (millions, thousands, rest) = groups(number)
        return listOfNotNull(
            millions.takeIf { it > 0 }?.let { kkGroup(it) + " миллион" },
            thousands.takeIf { it > 0 }?.let { kkGroup(it) + " мың" },
            rest.takeIf { it > 0 }?.let { kkGroup(it) },
        ).joinToString(" ")
    }

    /** 1..999; "бір" is said before a thousand or a million too, as the till speakers do. */
    private fun kkGroup(n: Int): String {
        val hundreds = n / HUNDRED
        val tens = n % HUNDRED / TEN
        val units = n % TEN
        val parts = mutableListOf<String>()
        if (hundreds > 0) {
            if (hundreds > 1) parts += kkUnits[hundreds]
            parts += "жүз"
        }
        if (tens > 0) parts += kkTens[tens]
        if (units > 0) parts += kkUnits[units]
        return parts.joinToString(" ")
    }

    // Russian: thousands are feminine (одна, две тысячи), millions masculine; 1000 is "тысяча"
    private val ruUnitsMasculine = listOf("ноль", "один", "два", "три", "четыре", "пять", "шесть", "семь", "восемь", "девять")
    private val ruUnitsFeminine = listOf("ноль", "одна", "две", "три", "четыре", "пять", "шесть", "семь", "восемь", "девять")
    private val ruTeens = listOf(
        "десять", "одиннадцать", "двенадцать", "тринадцать", "четырнадцать",
        "пятнадцать", "шестнадцать", "семнадцать", "восемнадцать", "девятнадцать",
    )
    private val ruTens = listOf("", "", "двадцать", "тридцать", "сорок", "пятьдесят", "шестьдесят", "семьдесят", "восемьдесят", "девяносто")
    private val ruHundreds = listOf("", "сто", "двести", "триста", "четыреста", "пятьсот", "шестьсот", "семьсот", "восемьсот", "девятьсот")

    private fun russian(number: Long): String {
        if (number == 0L) return ruUnitsMasculine[0]
        val (millions, thousands, rest) = groups(number)
        return listOfNotNull(
            millions.takeIf { it > 0 }?.let { ruScaled(it, feminine = false, leading = true, forms = ruMillion) },
            thousands.takeIf { it > 0 }?.let { ruScaled(it, feminine = true, leading = millions == 0, forms = ruThousand) },
            rest.takeIf { it > 0 }?.let { ruGroup(it, feminine = false) },
        ).joinToString(" ")
    }

    private val ruMillion = listOf("миллион", "миллиона", "миллионов")
    private val ruThousand = listOf("тысяча", "тысячи", "тысяч")

    /** "тысяча" alone at the start of the number, "одна тысяча" after millions. */
    private fun ruScaled(n: Int, feminine: Boolean, leading: Boolean, forms: List<String>): String =
        if (n == 1 && leading) forms[0] else ruGroup(n, feminine) + " " + forms[ruForm(n)]

    /** 0 for 1, 21, 101…; 1 for 2–4, 22–24…; 2 for the rest, 11–14 included. */
    @Suppress("MagicNumber")
    private fun ruForm(n: Int): Int {
        val lastTwo = n % HUNDRED
        val last = n % TEN
        return when {
            lastTwo in 11..14 -> 2
            last == 1 -> 0
            last in 2..4 -> 1
            else -> 2
        }
    }

    private fun ruGroup(n: Int, feminine: Boolean): String {
        val hundreds = n / HUNDRED
        val lastTwo = n % HUNDRED
        val parts = mutableListOf<String>()
        if (hundreds > 0) parts += ruHundreds[hundreds]
        when {
            lastTwo in TEN until TEEN_END -> parts += ruTeens[lastTwo - TEN]
            else -> {
                val tens = lastTwo / TEN
                val units = lastTwo % TEN
                if (tens > 0) parts += ruTens[tens]
                if (units > 0) parts += (if (feminine) ruUnitsFeminine else ruUnitsMasculine)[units]
            }
        }
        return parts.joinToString(" ")
    }

    // English: "one thousand five hundred", "twenty-one", no "and"
    private val enUnits = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
    )
    private val enTens = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

    private fun english(number: Long): String {
        if (number == 0L) return enUnits[0]
        val (millions, thousands, rest) = groups(number)
        return listOfNotNull(
            millions.takeIf { it > 0 }?.let { enGroup(it) + " million" },
            thousands.takeIf { it > 0 }?.let { enGroup(it) + " thousand" },
            rest.takeIf { it > 0 }?.let { enGroup(it) },
        ).joinToString(" ")
    }

    private fun enGroup(n: Int): String {
        val hundreds = n / HUNDRED
        val lastTwo = n % HUNDRED
        val parts = mutableListOf<String>()
        if (hundreds > 0) parts += enUnits[hundreds] + " hundred"
        when {
            lastTwo == 0 -> Unit
            lastTwo < TEEN_END -> parts += enUnits[lastTwo]
            lastTwo % TEN == 0 -> parts += enTens[lastTwo / TEN]
            else -> parts += enTens[lastTwo / TEN] + "-" + enUnits[lastTwo % TEN]
        }
        return parts.joinToString(" ")
    }

    /** Millions, thousands and the last three digits. */
    private fun groups(number: Long): Triple<Int, Int, Int> =
        Triple((number / (THOUSAND * THOUSAND)).toInt(), (number / THOUSAND % THOUSAND).toInt(), (number % THOUSAND).toInt())
}
