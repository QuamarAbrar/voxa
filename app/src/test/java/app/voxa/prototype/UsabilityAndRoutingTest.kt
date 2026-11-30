package app.voxa.prototype

import org.junit.Assert.*
import org.junit.Test

class UsabilityAndRoutingTest {

    @Test
    fun `usability suite - 35 intent routing cases across all 7 kinds and ambiguity`() {
        val cases = listOf(
            "How do I get back into focus after a break?" to ResponseKind.QUICK_ANSWER,
            "Why is deep work hard?" to ResponseKind.QUICK_ANSWER,
            "Explain the Pomodoro technique" to ResponseKind.QUICK_ANSWER,
            "What's a good way to start?" to ResponseKind.QUICK_ANSWER,
            "Tips for staying calm?" to ResponseKind.QUICK_ANSWER,

            "Plan my morning" to ResponseKind.PLAN,
            "Make a checklist for today" to ResponseKind.PLAN,
            "Organize my afternoon routine" to ResponseKind.PLAN,
            "Schedule my study steps" to ResponseKind.PLAN,
            "Create a todo list" to ResponseKind.PLAN,

            "Walk or bus? Walk is 25m, bus is 18m" to ResponseKind.COMPARISON,
            "Compare 10m vs 20m focus" to ResponseKind.COMPARISON,
            "Which is better, train or taxi?" to ResponseKind.COMPARISON,
            "Coffee versus tea tradeoff" to ResponseKind.COMPARISON,
            "Should I take the morning or afternoon slot?" to ResponseKind.COMPARISON,

            "Draft a reply to Sam saying I am late" to ResponseKind.DRAFT,
            "Write an email to Alex" to ResponseKind.DRAFT,
            "Respond to Maya about the deck" to ResponseKind.DRAFT,
            "Let them know I will join at 3" to ResponseKind.DRAFT,
            "Message Sam that I am on my way" to ResponseKind.DRAFT,

            "Start a 20 minute focus timer" to ResponseKind.FOCUS_TIMER,
            "Set a 15m pomodoro" to ResponseKind.FOCUS_TIMER,
            "Focus for 25 minutes" to ResponseKind.FOCUS_TIMER,
            "Start a 10m focus block" to ResponseKind.FOCUS_TIMER,
            "Countdown 45m" to ResponseKind.FOCUS_TIMER,

            "Where do I turn on dark theme here?" to ResponseKind.SCREEN_GUIDE,
            "Find the settings button on this screen" to ResponseKind.SCREEN_GUIDE,
            "Where is the save button?" to ResponseKind.SCREEN_GUIDE,
            "Turn off notifications in this app" to ResponseKind.SCREEN_GUIDE,
            "Show me where to tap" to ResponseKind.SCREEN_GUIDE,

            "" to ResponseKind.CLARIFY,
            "   " to ResponseKind.CLARIFY,
            "Help me with this afternoon" to ResponseKind.CLARIFY,
            "hello voxa" to ResponseKind.CLARIFY,
            "do something useful" to ResponseKind.CLARIFY
        )
        assertEquals(35, cases.size)
        cases.forEach { (utterance, expected) ->
            val route = IntentRouter.route(utterance)
            assertEquals("Failed routing for '$utterance'", expected, route.kind)
        }
    }

    @Test
    fun `usability suite - 20 AgentCommands natural phrasing and security checks`() {
        val validCommands = listOf(
            "Open Clock and tap Stopwatch" to 2,
            "Launch Clock and switch to the Stopwatch tab" to 2,
            "Open YouTube then search for lo-fi" to 2,
            "Scroll down" to 1,
            "Page up" to 1,
            "Go back" to 1,
            "Go home" to 1,
            "Set an alarm for 7:30 am" to 1,
            "Set a 10 minute timer" to 1,
            "Call Mom" to 1,
            "Text Sam saying I'm outside" to 1,
            "Email alex@example.com about Sync saying Ready" to 2,
            "Whatsapp Maya saying Running 5m late" to 2,
            "Open wikipedia.org" to 1,
            "Hit Continue" to 1
        )
        validCommands.forEach { (cmd, expectedSize) ->
            val parsed = AgentCommands.parse(cmd)
            assertNotNull("Expected valid parse for '$cmd'", parsed)
            assertEquals("Step count mismatch for '$cmd'", expectedSize, parsed!!.size)
        }

        // Security / loophole checks
        val unsafeUrl = AgentCommands.parse("open javascript:alert(1)")
        assertTrue(unsafeUrl == null || unsafeUrl.first() !is AgentStep.OpenUrl)
        assertTrue(AgentCommands.isSensitive("Send"))
        assertTrue(AgentCommands.isSensitive("Confirm purchase"))
        assertFalse(AgentCommands.isSensitive("Stopwatch"))

        // Type length cap (prevents TransactionTooLargeException)
        val longType = AgentCommands.parse("type " + "a".repeat(800))!!.first() as AgentStep.Type
        assertEquals(500, longType.text.length)
    }

    @Test
    fun `dsa fuzzy app resolution handles exact, prefix, token, and typos`() {
        val installed = listOf(
            AppEntry("com.google.android.deskclock", "Clock"),
            AppEntry("com.google.android.youtube", "YouTube"),
            AppEntry("com.google.android.apps.youtube.music", "YT Music"),
            AppEntry("com.google.android.gm", "Gmail"),
            AppEntry("com.android.settings", "Settings"),
            AppEntry("com.google.android.apps.maps", "Maps")
        )
        assertEquals("Clock", ConnectionsStore.resolve(installed, "Clock")?.label)
        assertEquals("YouTube", ConnectionsStore.resolve(installed, "you")?.label)
        assertEquals("YT Music", ConnectionsStore.resolve(installed, "music")?.label)
        assertEquals("Gmail", ConnectionsStore.resolve(installed, "Gmial")?.label)
        assertEquals("YouTube", ConnectionsStore.resolve(installed, "Yotube")?.label)
        assertEquals("Settings", ConnectionsStore.resolve(installed, "Settngs")?.label)
        assertNull(ConnectionsStore.resolve(installed, "NonExistentAppXYZ"))
    }
}
