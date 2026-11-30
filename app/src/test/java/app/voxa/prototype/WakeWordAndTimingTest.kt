package app.voxa.prototype

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeWordAndTimingTest {
    @Test
    fun `silence thresholds match 5s start gap and 6s mid-sentence pause`() {
        assertEquals(5_000L, WakeWordMatcher.INITIAL_START_GAP_MS)
        assertEquals(6_000L, WakeWordMatcher.MID_SENTENCE_PAUSE_MS)
    }

    @Test
    fun `detect matches Hey Voxa standalone and inline commands`() {
        val standalone = WakeWordMatcher.detect("Hey Voxa")
        assertTrue(standalone.matched)
        assertEquals("", standalone.inlineCommand)

        val inline = WakeWordMatcher.detect("Hey Voxa, plan my morning")
        assertTrue(inline.matched)
        assertEquals("plan my morning", inline.inlineCommand)

        val phonetic = WakeWordMatcher.detect("hey boxa open clock")
        assertTrue(phonetic.matched)
        assertEquals("open clock", phonetic.inlineCommand)

        val noHit = WakeWordMatcher.detect("start a 10 minute timer")
        assertFalse(noHit.matched)
    }
}
