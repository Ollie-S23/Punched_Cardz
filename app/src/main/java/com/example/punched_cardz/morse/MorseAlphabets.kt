package com.example.punched_cardz.morse

// Non-Latin Morse alphabets (source: Wikipedia, "Morse code for non-Latin alphabets").
// Each list is one script's letters. Several characters deliberately share a code with a Latin letter.

internal val GREEK_LETTERS: List<Pair<Char, String>> = listOf(
    'Α' to ".-", 'Β' to "-...", 'Γ' to "--.", 'Δ' to "-..", 'Ε' to ".", 'Ζ' to "--..",
    'Η' to "....", 'Θ' to "-.-.", 'Ι' to "..", 'Κ' to "-.-", 'Λ' to ".-..", 'Μ' to "--",
    'Ν' to "-.", 'Ξ' to "-..-", 'Ο' to "---", 'Π' to ".--.", 'Ρ' to ".-.", 'Σ' to "...",
    'Τ' to "-", 'Υ' to "-.--", 'Φ' to "..-.", 'Χ' to "----", 'Ψ' to "--.-", 'Ω' to ".--",
)

private val RUSSIAN_CORE: List<Pair<Char, String>> = listOf(
    'А' to ".-", 'Б' to "-...", 'В' to ".--", 'Г' to "--.", 'Д' to "-..", 'Е' to ".",
    'Ж' to "...-", 'З' to "--..", 'И' to "..", 'Й' to ".---", 'К' to "-.-", 'Л' to ".-..",
    'М' to "--", 'Н' to "-.", 'О' to "---", 'П' to ".--.", 'Р' to ".-.", 'С' to "...",
    'Т' to "-", 'У' to "..-", 'Ф' to "..-.", 'Х' to "....", 'Ц' to "-.-.", 'Ч' to "---.",
    'Ш' to "----", 'Щ' to "--.-", 'Ь' to "-..-", 'Ы' to "-.--", 'Э' to "..-..", 'Ю' to "..--",
    'Я' to ".-.-",
)

// Ё has no code of its own (Е is used) and Ъ shares Ь's code. Listed last so decoding returns Е and Ь.
internal val RUSSIAN_LETTERS: List<Pair<Char, String>> = RUSSIAN_CORE + listOf('Ё' to ".", 'Ъ' to "-..-")

// Ukrainian: І takes И's code, Є takes Э's, И takes Ы's, plus Ї. Drops Ы, Э, Ъ, Ё.
internal val UKRAINIAN_LETTERS: List<Pair<Char, String>> =
    RUSSIAN_CORE.filter { it.first !in "ИЫЭ" } +
        listOf('И' to "-.--", 'І' to "..", 'Є' to "..-..", 'Ї' to ".---.")

// Bulgarian: Ъ takes Ь's code and Ь takes Ы's. Drops Ы and Э.
internal val BULGARIAN_LETTERS: List<Pair<Char, String>> =
    RUSSIAN_CORE.filter { it.first !in "ЬЫЭ" } + listOf('Ь' to "-.--", 'Ъ' to "-..-")

internal val HEBREW_LETTERS: List<Pair<Char, String>> = listOf(
    'א' to ".-", 'ב' to "-...", 'ג' to "--.", 'ד' to "-..", 'ה' to "---", 'ו' to ".",
    'ז' to "--..", 'ח' to "....", 'ט' to "..-", 'י' to "..", 'כ' to "-.-", 'ל' to ".-..",
    'מ' to "--", 'נ' to "-.", 'ס' to "-.-.", 'ע' to ".---", 'פ' to ".--.", 'צ' to ".--",
    'ק' to "--.-", 'ר' to ".-.", 'ש' to "...", 'ת' to "-",
    // Final forms reuse the normal letter's code. Listed last so decoding returns the normal letter.
    'ך' to "-.-", 'ם' to "--", 'ן' to "-.", 'ף' to ".--.", 'ץ' to ".--",
)

internal val ARABIC_LETTERS: List<Pair<Char, String>> = listOf(
    'ا' to ".-", 'ب' to "-...", 'ت' to "-", 'ث' to "-.-.", 'ج' to ".---", 'ح' to "....",
    'خ' to "---", 'د' to "-..", 'ذ' to "--..", 'ر' to ".-.", 'ز' to "---.", 'س' to "...",
    'ش' to "----", 'ص' to "-..-", 'ض' to "...-", 'ط' to "..-", 'ظ' to "-.--", 'ع' to ".-.-",
    'غ' to "--.", 'ف' to "..-.", 'ق' to "--.-", 'ك' to "-.-", 'ل' to ".-..", 'م' to "--",
    'ن' to "-.", 'ه' to "..-..", 'و' to ".--", 'ي' to "..", 'ء' to ".",
)

internal val PERSIAN_LETTERS: List<Pair<Char, String>> = listOf(
    'ا' to ".-", 'ب' to "-...", 'پ' to ".--.", 'ت' to "-", 'ث' to "-.-.", 'ج' to ".---",
    'چ' to "---.", 'ح' to "....", 'خ' to "-..-", 'د' to "-..", 'ذ' to "...-", 'ر' to ".-.",
    'ز' to "--..", 'ژ' to "--.", 'س' to "...", 'ش' to "----", 'ص' to ".-.-", 'ض' to "..-..",
    'ط' to "..-", 'ظ' to "-.--", 'ع' to "---", 'غ' to "..--", 'ف' to "..-.", 'ق' to "...---",
    'ک' to "-.-", 'گ' to "--.-", 'ل' to ".-..", 'م' to "--", 'ن' to "-.", 'و' to ".--",
    'ه' to ".", 'ی' to "..",
)

// Korean: the 14 basic consonants and 12 vowels the article lists. Syllables and compound jamo
// are broken into these (see Hangul), so decoding gives back separate jamo, not joined syllables.
internal val KOREAN_JAMO: List<Pair<Char, String>> = listOf(
    'ㄱ' to ".-..", 'ㄴ' to "..-.", 'ㄷ' to "-...", 'ㄹ' to "...-", 'ㅁ' to "--", 'ㅂ' to ".--",
    'ㅅ' to "--.", 'ㅇ' to "-.-", 'ㅈ' to ".--.", 'ㅊ' to "-.-.", 'ㅋ' to "-..-", 'ㅌ' to "--..",
    'ㅍ' to "---", 'ㅎ' to ".---",
    'ㅏ' to ".", 'ㅑ' to "..", 'ㅓ' to "-", 'ㅕ' to "...", 'ㅗ' to ".-", 'ㅛ' to "-.",
    'ㅜ' to "....", 'ㅠ' to ".-.", 'ㅡ' to "-..", 'ㅣ' to "..-", 'ㅐ' to "--.-", 'ㅔ' to "-.--",
)

/** Splits Hangul syllables and compound jamo into the basic jamo that have Morse codes. */
internal object Hangul {
    private const val FIRST = 0xAC00
    private const val LAST = 0xD7A3
    private const val INITIALS = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
    private const val MEDIALS = "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ"
    private val FINALS = listOf(
        "", "ㄱ", "ㄲ", "ㄳ", "ㄴ", "ㄵ", "ㄶ", "ㄷ", "ㄹ", "ㄺ", "ㄻ", "ㄼ", "ㄽ", "ㄾ", "ㄿ",
        "ㅀ", "ㅁ", "ㅂ", "ㅄ", "ㅅ", "ㅆ", "ㅇ", "ㅈ", "ㅊ", "ㅋ", "ㅌ", "ㅍ", "ㅎ",
    )

    // Doubles are sent twice; compound vowels and final clusters are sent as their parts.
    private val SPLIT = mapOf(
        'ㄲ' to "ㄱㄱ", 'ㄸ' to "ㄷㄷ", 'ㅃ' to "ㅂㅂ", 'ㅆ' to "ㅅㅅ", 'ㅉ' to "ㅈㅈ",
        'ㅒ' to "ㅑㅣ", 'ㅖ' to "ㅕㅣ", 'ㅘ' to "ㅗㅏ", 'ㅙ' to "ㅗㅐ", 'ㅚ' to "ㅗㅣ",
        'ㅝ' to "ㅜㅓ", 'ㅞ' to "ㅜㅔ", 'ㅟ' to "ㅜㅣ", 'ㅢ' to "ㅡㅣ",
        'ㄳ' to "ㄱㅅ", 'ㄵ' to "ㄴㅈ", 'ㄶ' to "ㄴㅎ", 'ㄺ' to "ㄹㄱ", 'ㄻ' to "ㄹㅁ",
        'ㄼ' to "ㄹㅂ", 'ㄽ' to "ㄹㅅ", 'ㄾ' to "ㄹㅌ", 'ㄿ' to "ㄹㅍ", 'ㅀ' to "ㄹㅎ", 'ㅄ' to "ㅂㅅ",
    )

    /** Basic jamo for [c] (a syllable or a jamo), as one string. Not necessarily all codable. */
    fun decompose(c: Char): String {
        val raw = if (c.code in FIRST..LAST) {
            val i = c.code - FIRST
            "" + INITIALS[i / 588] + MEDIALS[i % 588 / 28] + FINALS[i % 28]
        } else {
            c.toString()
        }
        return raw.map { SPLIT[it] ?: it.toString() }.joinToString("")
    }
}

// Japanese Wabun (source: Wikipedia, "Wabun code"). One code per kana; katakana, small kana and
// voiced kana reuse these (voiced = kana + dakuten mark).
internal val JAPANESE_KANA: List<Pair<Char, String>> = listOf(
    'い' to ".-", 'ろ' to ".-.-", 'は' to "-...", 'に' to "-.-.", 'ほ' to "-..", 'へ' to ".",
    'と' to "..-..", 'ち' to "..-.", 'り' to "--.", 'ぬ' to "....", 'る' to "-.--.", 'を' to ".---",
    'わ' to "-.-", 'ゐ' to ".-..-", 'か' to ".-..", 'の' to "..--", 'よ' to "--", 'お' to ".-...",
    'た' to "-.", 'く' to "...-", 'れ' to "---", 'そ' to "---.", 'ま' to "-..-", 'や' to ".--",
    'め' to "-...-", 'み' to "..-.-", 'し' to "--.-.", 'つ' to ".--.", 'け' to "-.--", 'ゑ' to ".--..",
    'ね' to "--.-", 'ふ' to "--..", 'ひ' to "--..-", 'も' to "-..-.", 'な' to ".-.", 'こ' to "----",
    'ら' to "...", 'え' to "-.---", 'せ' to ".---.", 'む' to "-", 'て' to ".-.--", 'す' to "---.-",
    'う' to "..-", 'あ' to "--.--", 'ん' to ".-.-.",
    // Not in the table I could read from the page; standard Wabun codes.
    'さ' to "-.-.-", 'き' to "-.-..", 'ゆ' to "-..--",
    // Marks and punctuation. ゛ dakuten, ゜ handakuten, ー long vowel.
    '゛' to "..", '゜' to "..--.", 'ー' to ".--.-", '、' to ".-.-.-", '。' to ".-.-..",
)

private val kanaCode: Map<Char, String> = JAPANESE_KANA.toMap()

private fun small(from: String, to: String): List<Pair<Char, String>> =
    from.indices.map { from[it] to kanaCode.getValue(to[it]) }

/** Typeable-only extras for Japanese: katakana, small kana (sent full-size) and combining marks. */
internal val JAPANESE_ALIASES: List<Pair<Char, String>> =
    JAPANESE_KANA.filter { it.first.code in 0x3041..0x3096 }.map { (it.first.code + 0x60).toChar() to it.second } +
        small("ぁぃぅぇぉっゃゅょゎ", "あいうえおつやゆよわ") +
        small("ァィゥェォッャュョヮヵヶ", "あいうえおつやゆよわかけ") +
        listOf('゙' to "..", '゚' to "..--.") // combining dakuten/handakuten, from decomposed voiced kana
