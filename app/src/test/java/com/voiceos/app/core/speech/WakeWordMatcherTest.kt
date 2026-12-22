package com.voiceos.app.core.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WakeWordMatcherTest {

    @Test
    fun `matches default wake word alone and with trailing command`() {
        assertEquals(
            WakeWordDetection.WakeOnly,
            WakeWordMatcher.match("Hey Luma!", "Hey Luma")
        )
        assertEquals(
            WakeWordDetection.WithCommand("open youtube"),
            WakeWordMatcher.match("Hey Luma open YouTube", "Hey Luma")
        )
    }

    @Test
    fun `matches custom user wake word`() {
        assertEquals(
            WakeWordDetection.WakeOnly,
            WakeWordMatcher.match("hello jarvis", "Hello Jarvis")
        )
        assertEquals(
            WakeWordDetection.WithCommand("turn on flashlight"),
            WakeWordMatcher.match("Hello Jarvis, turn on flashlight.", "Hello Jarvis")
        )
    }

    @Test
    fun `returns null when wake word is not spoken`() {
        assertNull(WakeWordMatcher.match("open youtube", "Hello Jarvis"))
        assertNull(WakeWordMatcher.match("hey luma", ""))
    }
}
