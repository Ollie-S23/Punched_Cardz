package com.example.punched_cardz.morse

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Audio -> text Morse decoder, ported from the Go prototype.
 *
 * Pipeline: find the tone's pitch -> measure its volume per 10 ms window (Goertzel) ->
 * threshold into tone/silence runs -> learn dot/dash/gap timing from the recording -> decode.
 */
object MorseDecoder {
    const val NO_TONES = "[No valid Morse tones detected]"

    /** A run of consecutive 10 ms windows that are all tone or all silence. */
    private class Pulse(var isTone: Boolean, var chunks: Int)

    fun decode(
        samples: ShortArray,
        sampleRate: Int = MorseSynth.SAMPLE_RATE,
        options: MorseOptions = MorseOptions(),
    ): String = decode(IntArray(samples.size) { samples[it].toInt() }, sampleRate, options)

    fun decode(samples: IntArray, sampleRate: Int, options: MorseOptions = MorseOptions()): String {
        // 1. Volume envelope in 10 ms windows, measured only at the Morse tone's pitch.
        val windowSize = sampleRate / 100
        val freq = findToneFrequency(samples, sampleRate, windowSize)
        val rms = toneEnvelope(samples, sampleRate, windowSize, freq)

        // 2. On/off threshold separating background noise from tone.
        val toneLevel = toneThreshold(rms) ?: return NO_TONES

        // 3. Envelope -> tone/silence runs, with hysteresis (on at 50%, off below 30%).
        val onLevel = toneLevel * 0.5
        val offLevel = toneLevel * 0.3
        var pulses = ArrayList<Pulse>()
        var on = false
        for (r in rms) {
            if (on && r < offLevel) on = false else if (!on && r > onLevel) on = true
            if (pulses.isEmpty() || pulses.last().isTone != on) pulses.add(Pulse(on, 1)) else pulses.last().chunks++
        }
        pulses = mergeGlitches(pulses, 2)

        // Drop leading/trailing silence.
        while (pulses.isNotEmpty() && !pulses.first().isTone) pulses.removeAt(0)
        while (pulses.isNotEmpty() && !pulses.last().isTone) pulses.removeAt(pulses.lastIndex)
        if (pulses.isEmpty()) return NO_TONES

        // 4. Learn timing from the recording itself (handles Farnsworth spacing too).
        val tones = pulses.filter { it.isTone }.map { it.chunks }
        val gaps = pulses.filter { !it.isTone }.map { it.chunks }

        // Dots vs dashes: split at the biggest jump in tone length.
        var (dashThreshold, hasSplit) = splitPoint(tones, 1.6)
        val dot: Double
        if (hasSplit) {
            val shorts = tones.filter { it < dashThreshold }
            dot = shorts.sum().toDouble() / shorts.size
        } else {
            // All tones are the same kind; the shortest gap (one dot) says which.
            val med = median(tones)
            if (gaps.isNotEmpty() && med > 2.0 * gaps.min()) {
                dot = gaps.min().toDouble()
                dashThreshold = 0.0 // everything is a dash
            } else {
                dot = med
                dashThreshold = Double.POSITIVE_INFINITY // everything is a dot
            }
        }

        // Gaps < 2 dots are within a letter; longer ones end a letter or a word.
        val intraThreshold = 2 * dot
        val longGaps = gaps.filter { it.toDouble() >= intraThreshold }.sorted()
        var wordThreshold = Double.POSITIVE_INFINITY
        if (longGaps.isNotEmpty()) {
            val letterGap = longGaps[longGaps.size / 4].toDouble()
            wordThreshold = letterGap * 1.6
        }

        // 5. Decode.
        val result = StringBuilder()
        val letter = StringBuilder()
        fun flushLetter() {
            if (letter.isEmpty()) return
            result.append(MorseCodec.lookup(letter.toString(), options) ?: '?')
            letter.clear()
        }
        for (p in pulses) {
            val n = p.chunks.toDouble()
            when {
                p.isTone && n < dashThreshold -> letter.append('.')
                p.isTone -> letter.append('-')
                n < intraThreshold -> Unit // gap between elements of the same letter
                n < wordThreshold -> flushLetter()
                else -> {
                    flushLetter()
                    result.append(' ')
                }
            }
        }
        flushLetter()
        return MorseCodec.finish(result.toString().trim(), options)
    }

    /** RMS volume of each window. */
    private fun envelope(samples: IntArray, windowSize: Int): DoubleArray {
        val count = samples.size / windowSize
        return DoubleArray(count) { w ->
            var sumSquares = 0.0
            for (i in w * windowSize until (w + 1) * windowSize) {
                val v = samples[i].toDouble()
                sumSquares += v * v
            }
            sqrt(sumSquares / windowSize)
        }
    }

    /** Amplitude of [freq] within samples[from, to) (single-bin DFT, cheaper than an FFT). */
    private fun goertzel(samples: IntArray, from: Int, to: Int, sampleRate: Int, freq: Double): Double {
        val coeff = 2 * cos(2 * PI * freq / sampleRate)
        var s1 = 0.0
        var s2 = 0.0
        for (i in from until to) {
            val s0 = samples[i] + coeff * s1 - s2
            s2 = s1
            s1 = s0
        }
        val power = s1 * s1 + s2 * s2 - coeff * s1 * s2
        return 2 * sqrt(max(power, 0.0)) / (to - from)
    }

    /** Dominant pitch (300-3000 Hz) in the loudest 20% of windows. */
    private fun findToneFrequency(samples: IntArray, sampleRate: Int, windowSize: Int): Double {
        val rms = envelope(samples, windowSize)
        if (rms.isEmpty()) return 1000.0
        val loudest = rms.indices.sortedByDescending { rms[it] }.take(max(1, rms.size / 5))

        fun score(f: Double): Double {
            var total = 0.0
            for (w in loudest) {
                val a = goertzel(samples, w * windowSize, (w + 1) * windowSize, sampleRate, f)
                total += a * a
            }
            return total
        }

        var best = 1000.0
        var bestScore = -1.0
        var f = 300.0
        while (f <= 3000) { // coarse sweep
            val s = score(f)
            if (s > bestScore) { best = f; bestScore = s }
            f += 25
        }
        val coarse = best
        f = coarse - 25
        while (f <= coarse + 25) { // refine
            val s = score(f)
            if (s > bestScore) { best = f; bestScore = s }
            f += 5
        }
        return best
    }

    /** The tone's amplitude in each window. */
    private fun toneEnvelope(samples: IntArray, sampleRate: Int, windowSize: Int, freq: Double): DoubleArray =
        DoubleArray(samples.size / windowSize) { w ->
            goertzel(samples, w * windowSize, (w + 1) * windowSize, sampleRate, freq)
        }

    /**
     * Otsu's method on log-volume: finds the level that best separates quiet (noise) windows from
     * loud (tone) windows. Returns the median volume of the loud windows, or null when the two
     * groups are too close to be a real signal.
     */
    private fun toneThreshold(rms: DoubleArray): Double? {
        if (rms.isEmpty()) return null
        val bins = 256
        val logs = DoubleArray(rms.size) { log10(rms[it] + 1) }
        val lo = logs.min()
        val hi = logs.max()
        if (hi - lo < log10(4.0)) return null

        val hist = DoubleArray(bins)
        for (l in logs) hist[((l - lo) / (hi - lo) * (bins - 1)).toInt()]++

        val total = logs.size.toDouble()
        var sumAll = 0.0
        for (b in hist.indices) sumAll += b * hist[b]

        var wB = 0.0
        var sumB = 0.0
        var best = 0.0
        var bestMeanB = 0.0
        var bestMeanF = 0.0
        for (b in hist.indices) {
            val c = hist[b]
            wB += c
            if (wB == 0.0) continue
            val wF = total - wB
            if (wF == 0.0) break
            sumB += b * c
            val mB = sumB / wB
            val mF = (sumAll - sumB) / wF
            val v = wB * wF * (mB - mF) * (mB - mF)
            if (v > best) { best = v; bestMeanB = mB; bestMeanF = mF }
        }

        // Tone cluster must be at least 4x louder than the noise cluster.
        val binWidth = (hi - lo) / (bins - 1)
        if ((bestMeanF - bestMeanB) * binWidth < log10(4.0)) return null

        // Split halfway between the two cluster means (log scale).
        val mid = (bestMeanB + bestMeanF) / 2
        val split = 10.0.pow(lo + (mid + 0.5) * binWidth) - 1

        // Key off the actual tone level (median of loud windows): echo can keep gaps above the noise floor.
        val loud = rms.filter { it > split }.sorted()
        if (loud.isEmpty()) return null
        return loud[loud.size / 2]
    }

    /** Absorbs runs of [maxChunks] or fewer into the surrounding run so brief dropouts/clicks don't count. */
    private fun mergeGlitches(pulses: List<Pulse>, maxChunks: Int): ArrayList<Pulse> {
        val out = ArrayList<Pulse>()
        for (src in pulses) {
            val p = Pulse(src.isTone, src.chunks)
            if (p.chunks <= maxChunks) {
                if (out.isEmpty()) {
                    p.isTone = false
                } else {
                    out.last().chunks += p.chunks
                    continue
                }
            }
            if (out.isNotEmpty() && out.last().isTone == p.isTone) {
                out.last().chunks += p.chunks
                continue
            }
            out.add(p)
        }
        return out
    }

    /**
     * Splits durations into a short and a long group (1-D two-means on a log scale). Returns the
     * boundary, and whether the long group is at least [minRatio] times the short group on average.
     */
    private fun splitPoint(values: List<Int>, minRatio: Double): Pair<Double, Boolean> {
        if (values.size < 2) return 0.0 to false
        val logs = values.map { ln(it.toDouble()) }.sorted()
        val n = logs.size
        val sum = DoubleArray(n + 1)
        val sumSq = DoubleArray(n + 1)
        logs.forEachIndexed { i, l ->
            sum[i + 1] = sum[i] + l
            sumSq[i + 1] = sumSq[i] + l * l
        }
        fun sse(a: Int, b: Int): Double { // within-group squared error of logs[a, b)
            val s = sum[b] - sum[a]
            return sumSq[b] - sumSq[a] - s * s / (b - a)
        }

        var bestCost = Double.POSITIVE_INFINITY
        var bestK = 0
        for (k in 1 until n) {
            val c = sse(0, k) + sse(k, n)
            if (c < bestCost) { bestCost = c; bestK = k }
        }
        val meanLo = sum[bestK] / bestK
        val meanHi = (sum[n] - sum[bestK]) / (n - bestK)
        return exp((meanLo + meanHi) / 2) to (exp(meanHi - meanLo) >= minRatio)
    }

    private fun median(values: List<Int>): Double {
        val s = values.sorted()
        val n = s.size
        return if (n % 2 == 1) s[n / 2].toDouble() else (s[n / 2 - 1] + s[n / 2]) / 2.0
    }
}
