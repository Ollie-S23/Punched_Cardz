package com.example.punched_cardz.playback

import kotlinx.coroutines.delay

/** How many times a message is played. */
enum class RepeatMode(val label: String) {
    ONCE("Once"),
    TIMED("For a set time"),
    FOREVER("Until stopped"),
}

const val DEFAULT_REPEAT_SECONDS = 30

/**
 * Runs [playOnce] according to [mode], pausing [gapMillis] between repeats.
 * - ONCE: one play.
 * - TIMED: keeps repeating, and starts no new repeat that would begin after [durationSeconds] have
 *   passed. A message that has started always finishes, so it can run a little over.
 * - FOREVER: repeats until the calling coroutine is cancelled (the Stop button).
 */
suspend fun playRepeated(
    mode: RepeatMode,
    durationSeconds: Int,
    gapMillis: Long,
    playOnce: suspend () -> Unit,
) {
    when (mode) {
        RepeatMode.ONCE -> playOnce()
        RepeatMode.TIMED -> {
            val endNanos = System.nanoTime() + durationSeconds * 1_000_000_000L
            while (true) {
                playOnce()
                if (System.nanoTime() + gapMillis * 1_000_000L >= endNanos) break
                delay(gapMillis)
            }
        }
        RepeatMode.FOREVER -> while (true) {
            playOnce()
            delay(gapMillis)
        }
    }
}
