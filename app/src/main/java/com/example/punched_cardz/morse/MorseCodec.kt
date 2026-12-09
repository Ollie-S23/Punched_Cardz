package com.example.punched_cardz.morse

import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap

/** Digit style. Cut numbers are shortened codes that overlap letters (so they decode as letters). */
enum class MorseNumbers(val label: String) {
    STANDARD("Standard (0 = -----)"),
    CUT("Cut / short (0 = -)"),
}

/**
 * Alphabet to use. Accented letters share codes between languages (e.g. .-.- is Ä in German and
 * Swedish but Æ in Danish), so decoding needs to know which one you mean.
 *
 * Non-Latin alphabets ([replacesLatin]) swap A-Z for their own letters when decoding; Latin letters can
 * still be typed to encode. [stripMarks] lets accented letters fall back to their base letter (Greek tonos).
 */
enum class MorseLanguage(
    val label: String,
    val extras: List<Pair<Char, String>>,
    val replacesLatin: Boolean = false,
    val stripMarks: Boolean = false,
    val aliases: List<Pair<Char, String>> = emptyList(), // typeable only: not shown in the dictionary or used to decode
    val decompose: Boolean = false, // split voiced kana etc. into base + mark when encoding
) {
    INTERNATIONAL("International (A-Z only)", emptyList()),
    GERMAN("German", listOf('Ä' to ".-.-", 'Ö' to "---.", 'Ü' to "..--", 'ß' to "...--..")),
    DANISH_NORWEGIAN("Danish / Norwegian", listOf('Æ' to ".-.-", 'Ø' to "---.", 'Å' to ".--.-", 'É' to "..-..")),
    SWEDISH_FINNISH("Swedish / Finnish", listOf('Ä' to ".-.-", 'Ö' to "---.", 'Å' to ".--.-", 'É' to "..-..")),
    SPANISH("Spanish", listOf('Ñ' to "--.--", 'Á' to ".--.-", 'É' to "..-..", 'Ó' to "---.", 'Ü' to "..--")),
    FRENCH("French", listOf('À' to ".--.-", 'Ç' to "-.-..", 'É' to "..-..", 'È' to ".-..-")),
    POLISH(
        "Polish",
        listOf(
            'Ą' to ".-.-", 'Ć' to "-.-..", 'Ę' to "..-..", 'Ł' to ".-..-", 'Ń' to "--.--",
            'Ó' to "---.", 'Ś' to "...-...", 'Ź' to "--..-.", 'Ż' to "--..-",
        ),
    ),
    ESPERANTO(
        "Esperanto",
        listOf('Ĉ' to "-.-..", 'Ĝ' to "--.-.", 'Ĥ' to "----", 'Ĵ' to ".---.", 'Ŝ' to "...-.", 'Ŭ' to "..--"),
    ),
    GREEK("Greek (Ελληνικά)", GREEK_LETTERS, replacesLatin = true, stripMarks = true),
    RUSSIAN("Russian (Русский)", RUSSIAN_LETTERS, replacesLatin = true),
    UKRAINIAN("Ukrainian (Українська)", UKRAINIAN_LETTERS, replacesLatin = true),
    BULGARIAN("Bulgarian (Български)", BULGARIAN_LETTERS, replacesLatin = true),
    HEBREW("Hebrew (עברית)", HEBREW_LETTERS, replacesLatin = true),
    ARABIC("Arabic (العربية)", ARABIC_LETTERS, replacesLatin = true),
    PERSIAN("Persian (فارسی)", PERSIAN_LETTERS, replacesLatin = true),
    KOREAN("Korean (한국어)", KOREAN_JAMO, replacesLatin = true),
    JAPANESE("Japanese (日本語, Wabun)", JAPANESE_KANA, replacesLatin = true, aliases = JAPANESE_ALIASES, decompose = true),
}

/** The user's choices from the two dropdowns. */
data class MorseOptions(
    val language: MorseLanguage = MorseLanguage.INTERNATIONAL,
    val numbers: MorseNumbers = MorseNumbers.STANDARD,
)

enum class MorseGroup { LETTERS, NATIVE, NUMBERS, PUNCTUATION, UNOFFICIAL, ACCENTED, PROSIGNS }

/** One block of the dictionary screen: a label (character or prosign) and its Morse code. */
data class MorseSection(val group: MorseGroup, val entries: List<Pair<String, String>>)

/** Text <-> Morse symbol conversion (no audio involved). */
object MorseCodec {
    private val letters: List<Pair<Char, String>> = listOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
        'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
        'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
        'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
        'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
        'Z' to "--..",
    )
    private val standardDigits: List<Pair<Char, String>> = listOf(
        '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
        '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.",
    )
    // Cut numbers; 4, 5 and 6 stay in full because their short forms are ambiguous or unused in practice.
    private val cutDigits: List<Pair<Char, String>> = listOf(
        '0' to "-", '1' to ".-", '2' to "..-", '3' to "...-", '4' to "....-",
        '5' to ".....", '6' to "-....", '7' to "-...", '8' to "-..", '9' to "-.",
    )
    private val punctuation: List<Pair<Char, String>> = listOf(
        '.' to ".-.-.-", ',' to "--..--", '?' to "..--..", '\'' to ".----.", '/' to "-..-.",
        '(' to "-.--.", ')' to "-.--.-", ':' to "---...", '=' to "-...-", '+' to ".-.-.",
        '-' to "-....-", '"' to ".-..-.", '@' to ".--.-.", ';' to "-.-.-.",
    )
    // In wide use but not part of the official ITU set.
    private val unofficial: List<Pair<Char, String>> = listOf(
        '!' to "-.-.--", '&' to ".-...", '$' to "...-..-", '_' to "..--.-",
    )
    // Dictionary-only: procedural signals are sent as one run with no letter gaps.
    private val prosigns: List<Pair<String, String>> = listOf(
        "SOS" to "...---...", "SK" to "...-.-", "HH" to "........", "CT" to "-.-.-",
        "BT" to "-...-", "AS" to ".-...", "RN" to ".-.-.", "KN" to "-.--.", "SN" to "...-.",
    )

    private class Tables(val forward: Map<Char, String>, val reverse: Map<String, Char>)

    private val cache = ConcurrentHashMap<MorseOptions, Tables>()

    private fun digits(o: MorseOptions) = if (o.numbers == MorseNumbers.CUT) cutDigits else standardDigits

    private fun tables(o: MorseOptions): Tables = cache.getOrPut(o) {
        val lang = o.language
        val core = digits(o) + punctuation + unofficial
        // Latin alphabets: A-Z + extras. Non-Latin: the native letters replace A-Z for decoding, while
        // Latin letters stay in the encode table so they can still be typed.
        val encodeList = (if (lang.replacesLatin) lang.extras + core + letters else letters + core + lang.extras) + lang.aliases
        val decodeList = if (lang.replacesLatin) lang.extras + core else letters + core + lang.extras
        val forward = LinkedHashMap<Char, String>()
        for ((c, code) in encodeList) forward.putIfAbsent(c, code)
        val reverse = HashMap<String, Char>()
        for ((c, code) in decodeList) reverse.putIfAbsent(code, c) // first wins, so letters beat cut digits that share a code
        Tables(forward, reverse)
    }

    /** Morse symbols for one character, or null if it has none in the chosen options. */
    fun symbolsFor(c: Char, options: MorseOptions = MorseOptions()): String? {
        val t = tables(options).forward
        return t[c] ?: t[c.uppercaseChar()]
    }

    /** Character for one letter's symbols (e.g. ".-" -> 'A'), or null if unknown. */
    fun lookup(symbols: String, options: MorseOptions = MorseOptions()): Char? = tables(options).reverse[symbols]

    /**
     * Morse codes to send for one typed character: usually one, several for a Korean syllable
     * (split into jamo), none if the character has no code in the chosen options.
     */
    fun lettersFor(c: Char, options: MorseOptions = MorseOptions()): List<String> {
        symbolsFor(c, options)?.let { return listOf(it) }
        val t = tables(options).forward
        if (options.language.stripMarks) { // e.g. Greek ά -> α
            val base = Normalizer.normalize(c.toString(), Normalizer.Form.NFD).first()
            if (base != c) (t[base] ?: t[base.uppercaseChar()])?.let { return listOf(it) }
        }
        if (options.language.decompose) { // e.g. Japanese が -> か + dakuten
            val parts = Normalizer.normalize(c.toString(), Normalizer.Form.NFD)
            val codes = parts.map { t[it] }
            if (parts.length > 1 && codes.all { it != null }) return codes.filterNotNull()
        }
        if (options.language == MorseLanguage.KOREAN) {
            val codes = Hangul.decompose(c).map { t[it] }
            if (codes.isNotEmpty() && codes.all { it != null }) return codes.filterNotNull()
        }
        return emptyList()
    }

    /** Non-space characters in [text] that have no Morse code in the chosen options. */
    fun unsupportedChars(text: String, options: MorseOptions = MorseOptions()): List<Char> =
        text.filter { !it.isWhitespace() && lettersFor(it, options).isEmpty() }.toList()

    /** "SOS HI" -> "... --- ... / .... .." (letters split by space, words by " / "). Unsupported characters are skipped. */
    fun encode(text: String, options: MorseOptions = MorseOptions()): String =
        text.split(Regex("\\s+"))
            .map { word -> word.flatMap { lettersFor(it, options) }.joinToString(" ") }
            .filter { it.isNotEmpty() }
            .joinToString(" / ")

    /** Final tidy-up of decoded text: Japanese marks join the kana before them (か + ゛ -> が). */
    fun finish(text: String, options: MorseOptions = MorseOptions()): String =
        if (options.language == MorseLanguage.JAPANESE) {
            Normalizer.normalize(text.replace('\u309B', '\u3099').replace('\u309C', '\u309A'), Normalizer.Form.NFC)
        } else {
            text
        }

    /** Typed Morse -> text. Letters are separated by a space, words by "/" or 3+ spaces. Unknown groups become "?". */
    fun decode(morse: String, options: MorseOptions = MorseOptions()): String {
        val reverse = tables(options).reverse
        val text = morse.trim().split(Regex("\\s*/\\s*|\\s{3,}"))
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.trim().split(Regex("\\s+")).joinToString("") { reverse[it]?.toString() ?: "?" }
            }
        return finish(text, options)
    }

    /** Everything the dictionary screen shows for the chosen options. */
    fun sections(options: MorseOptions = MorseOptions()): List<MorseSection> = buildList {
        fun chars(list: List<Pair<Char, String>>) = list.map { it.first.toString() to it.second }
        val lang = options.language
        if (lang.replacesLatin) {
            add(MorseSection(MorseGroup.NATIVE, chars(lang.extras)))
        } else {
            add(MorseSection(MorseGroup.LETTERS, chars(letters)))
        }
        add(MorseSection(MorseGroup.NUMBERS, chars(digits(options))))
        add(MorseSection(MorseGroup.PUNCTUATION, chars(punctuation)))
        add(MorseSection(MorseGroup.UNOFFICIAL, chars(unofficial)))
        if (!lang.replacesLatin && lang.extras.isNotEmpty()) {
            add(MorseSection(MorseGroup.ACCENTED, chars(lang.extras)))
        }
        add(MorseSection(MorseGroup.PROSIGNS, prosigns))
    }
}
