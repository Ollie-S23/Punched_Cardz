package com.example.punched_cardz.morse

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Turns text into 16-bit mono PCM Morse audio using standard 1:3:7 timing. Pure Kotlin, so it is unit-testable. */
object MorseSynth {
    const val SAMPLE_RATE = 44100

    /** Silence at the start (and end) of the synthesized audio; flashlight playback waits this long to stay in sync. */
    const val PAD_MILLIS = 200L

    /** Length of one dot in milliseconds (PARIS standard: 1.2 / wpm seconds). */
    fun dotMillis(wpm: Int): Long = (1200.0 / wpm).toLong()

    /** Morse timing as (isOn, lengthInDots) steps: dot 1, dash 3, gaps 1 / 3 / 7. */
    fun timeline(text: String, options: MorseOptions = MorseOptions()): List<Pair<Boolean, Int>> {
        val events = ArrayList<Pair<Boolean, Int>>()
        val words = text.split(Regex("\\s+"))
            .map { w -> w.flatMap { MorseCodec.lettersFor(it, options) } }
            .filter { it.isNotEmpty() }
        words.forEachIndexed { wi, letters ->
            if (wi > 0) events += false to 7
            letters.forEachIndexed { li, symbols ->
                if (li > 0) events += false to 3
                symbols.forEachIndexed { si, c ->
                    if (si > 0) events += false to 1
                    events += true to (if (c == '.') 1 else 3)
                }
            }
        }
        return events
    }

    fun synthesize(
        text: String,
        wpm: Int = 15,
        freq: Double = 700.0,
        sampleRate: Int = SAMPLE_RATE,
        options: MorseOptions = MorseOptions(),
    ): ShortArray {
        val events = timeline(text, options)
        if (events.isEmpty()) return ShortArray(0)

        val dot = (1.2 / wpm * sampleRate).toInt() // PARIS standard: dot = 1.2 / wpm seconds
        val pad = (sampleRate * PAD_MILLIS / 1000).toInt() // silence before and after
        val out = ShortArray(pad * 2 + events.sumOf { it.second } * dot)
        val ramp = sampleRate * 5 / 1000            // 5 ms fade in/out avoids key clicks
        val amplitude = 0.6 * Short.MAX_VALUE

        var pos = pad
        for ((isTone, units) in events) {
            val len = units * dot
            if (isTone) {
                for (i in 0 until len) {
                    val fade = min(1.0, min(i, len - 1 - i).toDouble() / ramp)
                    out[pos + i] = (amplitude * fade * sin(2 * PI * freq * i / sampleRate)).toInt().toShort()
                }
            }
            pos += len
        }
        return out
    }
}
