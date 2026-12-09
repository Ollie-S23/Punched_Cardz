package com.example.punched_cardz.ggwave

import org.junit.Assert.assertEquals
import org.junit.Test

class GgwaveTextTest {
    @Test
    fun protocolNamesGetSpaces() {
        assertEquals("Audible Fast", friendlyProtocolName("AudibleFast"))
        assertEquals("Dual Tone Fastest", friendlyProtocolName("DualToneFastest"))
    }

    @Test
    fun sizeCountsUtf8Bytes() {
        assertEquals(5, utf8Size("hello"))
        assertEquals(2, utf8Size("é"))
    }
}
