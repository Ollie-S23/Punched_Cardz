package com.example.punched_cardz.morse

import org.junit.Assert.assertEquals
import org.junit.Test

class MorseRoundTripTest {
    @Test
    fun encodeText() {
        assertEquals("... --- ... / .... ..", MorseCodec.encode("SOS hi"))
    }

    @Test
    fun decodeTypedMorse() {
        assertEquals("SOS HI", MorseCodec.decode("... --- ... / .... .."))
    }

    @Test
    fun synthesizedAudioDecodesBackToText() {
        for (wpm in listOf(10, 15, 20)) {
            val audio = MorseSynth.synthesize("SOS HELLO 123", wpm = wpm)
            assertEquals("wpm=$wpm", "SOS HELLO 123", MorseDecoder.decode(audio))
        }
    }

    @Test
    fun silenceHasNoTones() {
        assertEquals(MorseDecoder.NO_TONES, MorseDecoder.decode(ShortArray(44100)))
    }

    @Test
    fun cutNumbersEncodeShort() {
        val cut = MorseOptions(numbers = MorseNumbers.CUT)
        assertEquals("- / .- / ..-", MorseCodec.encode("0 1 2", cut))
    }

    @Test
    fun sameCodeDecodesPerLanguage() {
        assertEquals("Ä", MorseCodec.decode(".-.-", MorseOptions(language = MorseLanguage.SWEDISH_FINNISH)))
        assertEquals("Æ", MorseCodec.decode(".-.-", MorseOptions(language = MorseLanguage.DANISH_NORWEGIAN)))
    }

    @Test
    fun punctuationAndAccentsRoundTripThroughAudio() {
        val options = MorseOptions(language = MorseLanguage.GERMAN)
        val audio = MorseSynth.synthesize("GRÜSSE, ÖL?", options = options)
        assertEquals("GRÜSSE, ÖL?", MorseDecoder.decode(audio, options = options))
    }

    @Test
    fun nonLatinAlphabetsDecodeToTheirOwnLetters() {
        assertEquals("ΑΒΡ", MorseCodec.decode(".- -... .-.", MorseOptions(language = MorseLanguage.GREEK)))
        assertEquals("ЖЯ", MorseCodec.decode("...- .-.-", MorseOptions(language = MorseLanguage.RUSSIAN)))
        assertEquals("אבג", MorseCodec.decode(".- -... --.", MorseOptions(language = MorseLanguage.HEBREW)))
    }

    @Test
    fun koreanSyllablesSplitIntoJamo() {
        val korean = MorseOptions(language = MorseLanguage.KOREAN)
        // 한 = ㅎ ㅏ ㄴ
        assertEquals(MorseCodec.encode("ㅎㅏㄴ", korean), MorseCodec.encode("한", korean))
        assertEquals("ㅎㅏㄴ", MorseCodec.decode(MorseCodec.encode("한", korean), korean))
    }

    @Test
    fun greekAccentsAndLatinFallbackEncode() {
        val greek = MorseOptions(language = MorseLanguage.GREEK)
        assertEquals(MorseCodec.encode("Α", greek), MorseCodec.encode("ά", greek))
        assertEquals("... --- ...", MorseCodec.encode("SOS", greek)) // Latin still typeable
    }

    @Test
    fun cyrillicAudioRoundTrip() {
        val options = MorseOptions(language = MorseLanguage.RUSSIAN)
        val audio = MorseSynth.synthesize("ПРИВЕТ", options = options)
        assertEquals("ПРИВЕТ", MorseDecoder.decode(audio, options = options))
    }

    @Test
    fun wabunKanaVoicedAndKatakana() {
        val jp = MorseOptions(language = MorseLanguage.JAPANESE)
        assertEquals(".-..", MorseCodec.encode("か", jp))
        assertEquals(".-.. ..", MorseCodec.encode("が", jp)) // か + dakuten
        assertEquals(MorseCodec.encode("が", jp), MorseCodec.encode("ガ", jp))
        assertEquals(MorseCodec.encode("つ", jp), MorseCodec.encode("っ", jp)) // small kana sent full-size
        assertEquals("が", MorseCodec.decode(".-.. ..", jp))
    }

    @Test
    fun wabunAudioRoundTrip() {
        val jp = MorseOptions(language = MorseLanguage.JAPANESE)
        val audio = MorseSynth.synthesize("こんにちは", options = jp)
        assertEquals("こんにちは", MorseDecoder.decode(audio, options = jp))
    }

    @Test
    fun torchTimingMatchesMorse() {
        // S = three dots: on 1, off 1, on 1, off 1, on 1
        assertEquals(
            listOf(true to 1, false to 1, true to 1, false to 1, true to 1),
            MorseSynth.timeline("S"),
        )
        // Letter gap 3, word gap 7
        assertEquals(listOf(true to 1, false to 3, true to 1), MorseSynth.timeline("EE"))
        assertEquals(listOf(true to 1, false to 7, true to 1), MorseSynth.timeline("E E"))
        assertEquals(80L, MorseSynth.dotMillis(15))
    }
}
