package io.horizontalsystems.walletkit.modules.zcashcashier

import io.horizontalsystems.walletkit.modules.zcashcashier.VoiceLanguage.En
import io.horizontalsystems.walletkit.modules.zcashcashier.VoiceLanguage.Kk
import io.horizontalsystems.walletkit.modules.zcashcashier.VoiceLanguage.Ru
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CashierNumberWordsTest {

    private fun check(language: VoiceLanguage, vararg vectors: Pair<Long, String>) {
        vectors.forEach { (n, words) -> assertEquals("$language $n", words, CashierNumberWords.words(language, n)) }
    }

    @Test
    fun kazakh() = check(
        Kk,
        0L to "нөл",
        1L to "бір",
        2L to "екі",
        5L to "бес",
        10L to "он",
        11L to "он бір",
        21L to "жиырма бір",
        40L to "қырық",
        99L to "тоқсан тоғыз",
        100L to "жүз",
        101L to "жүз бір",
        200L to "екі жүз",
        1000L to "бір мың",
        1500L to "бір мың бес жүз",
        2000L to "екі мың",
        4200L to "төрт мың екі жүз",
        21000L to "жиырма бір мың",
        100_000L to "жүз мың",
        1_000_000L to "бір миллион",
        2_500_000L to "екі миллион бес жүз мың",
        999_999_999L to "тоғыз жүз тоқсан тоғыз миллион тоғыз жүз тоқсан тоғыз мың тоғыз жүз тоқсан тоғыз",
    )

    // every Kazakh digit and ten the vectors above leave out, and a hundred inside larger numbers
    @Test
    fun kazakhDigitsAndTens() = check(
        Kk,
        3L to "үш",
        4L to "төрт",
        6L to "алты",
        7L to "жеті",
        8L to "сегіз",
        9L to "тоғыз",
        30L to "отыз",
        50L to "елу",
        60L to "алпыс",
        70L to "жетпіс",
        80L to "сексен",
        90L to "тоқсан",
        115L to "жүз он бес",
        300L to "үш жүз",
        1001L to "бір мың бір",
        100_001L to "жүз мың бір",
    )

    @Test
    fun russian() = check(
        Ru,
        0L to "ноль",
        1L to "один",
        2L to "два",
        5L to "пять",
        10L to "десять",
        11L to "одиннадцать",
        14L to "четырнадцать",
        21L to "двадцать один",
        100L to "сто",
        101L to "сто один",
        1000L to "тысяча",
        1500L to "тысяча пятьсот",
        2000L to "две тысячи",
        4200L to "четыре тысячи двести",
        5000L to "пять тысяч",
        11_000L to "одиннадцать тысяч",
        21_000L to "двадцать одна тысяча",
        22_000L to "двадцать две тысячи",
        112_000L to "сто двенадцать тысяч",
        1_000_000L to "миллион",
        2_000_000L to "два миллиона",
        5_000_000L to "пять миллионов",
        21_001_001L to "двадцать один миллион одна тысяча один",
        1_001_000L to "миллион одна тысяча",
        999_999_999L to "девятьсот девяносто девять миллионов девятьсот девяносто девять тысяч девятьсот девяносто девять",
    )

    // the Russian digits, teens, tens and hundreds the vectors above leave out (each hundred has its own word)
    @Test
    fun russianDigitsTeensTensAndHundreds() = check(
        Ru,
        3L to "три",
        4L to "четыре",
        6L to "шесть",
        7L to "семь",
        8L to "восемь",
        9L to "девять",
        12L to "двенадцать",
        15L to "пятнадцать",
        19L to "девятнадцать",
        30L to "тридцать",
        40L to "сорок",
        50L to "пятьдесят",
        90L to "девяносто",
        300L to "триста",
        400L to "четыреста",
        600L to "шестьсот",
        700L to "семьсот",
        800L to "восемьсот",
        3000L to "три тысячи",
        4000L to "четыре тысячи",
    )

    // millions are masculine and take the same three forms as thousands, 11–14 included
    @Test
    fun russianMillions() = check(
        Ru,
        11_000_000L to "одиннадцать миллионов",
        21_000_000L to "двадцать один миллион",
        22_000_000L to "двадцать два миллиона",
        112_000_000L to "сто двенадцать миллионов",
        2_002_002L to "два миллиона две тысячи два",
    )

    @Test
    fun english() = check(
        En,
        0L to "zero",
        1L to "one",
        2L to "two",
        5L to "five",
        11L to "eleven",
        20L to "twenty",
        21L to "twenty-one",
        100L to "one hundred",
        101L to "one hundred one",
        1000L to "one thousand",
        1500L to "one thousand five hundred",
        2000L to "two thousand",
        4200L to "four thousand two hundred",
        21000L to "twenty-one thousand",
        1_000_000L to "one million",
        1_000_001L to "one million one",
        999_999_999L to "nine hundred ninety-nine million nine hundred ninety-nine thousand nine hundred ninety-nine",
    )

    // the English digits, teens and tens the vectors above leave out (forty, not fourty)
    @Test
    fun englishDigitsTeensAndTens() = check(
        En,
        3L to "three",
        4L to "four",
        8L to "eight",
        9L to "nine",
        12L to "twelve",
        13L to "thirteen",
        15L to "fifteen",
        18L to "eighteen",
        30L to "thirty",
        40L to "forty",
        50L to "fifty",
        80L to "eighty",
        110L to "one hundred ten",
        12_345L to "twelve thousand three hundred forty-five",
    )

    @Test
    fun everyNumberIsWordsOnlyInEveryLanguage() {
        val samples = (0L..2100L) + (0L..999L).map { it * 1_000_003L % CashierNumberWords.MAX }
        VoiceLanguage.entries.forEach { language ->
            samples.forEach { n ->
                val words = CashierNumberWords.words(language, n)
                assertTrue("$language $n: $words", words.isNotBlank() && words.none { it.isDigit() } && "  " !in words)
                assertEquals("$language $n: $words", words.trim(), words)
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun aBillionIsOutOfRange() {
        CashierNumberWords.words(En, 1_000_000_000L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun aNegativeNumberIsOutOfRange() {
        CashierNumberWords.words(Ru, -1L)
    }
}
