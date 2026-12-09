package com.example.punched_cardz.playback

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RepeatModeTest {
    @Test
    fun onceRunsOnce() = runBlocking {
        var plays = 0
        playRepeated(RepeatMode.ONCE, durationSeconds = 30, gapMillis = 10) { plays++ }
        assertEquals(1, plays)
    }

    @Test
    fun timedRepeatsThenStops() = runBlocking {
        var plays = 0
        playRepeated(RepeatMode.TIMED, durationSeconds = 1, gapMillis = 200) { plays++ }
        assertTrue("plays=$plays", plays in 2..6)
    }

    @Test
    fun foreverKeepsGoingUntilCancelled() = runBlocking {
        var plays = 0
        withTimeoutOrNull(500) { playRepeated(RepeatMode.FOREVER, durationSeconds = 0, gapMillis = 100) { plays++ } }
        assertTrue("plays=$plays", plays >= 3)
    }
}
