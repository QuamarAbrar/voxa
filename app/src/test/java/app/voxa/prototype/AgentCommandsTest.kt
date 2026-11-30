package app.voxa.prototype

import org.junit.Assert.*
import org.junit.Test

class AgentCommandsTest {
    @Test fun multiStepCommand() {
        assertEquals(
            listOf(AgentStep.OpenApp("Settings"), AgentStep.Tap("Network & internet"), AgentStep.Back),
            AgentCommands.parse("Open Settings, then tap “Network & internet” then go back")
        )
    }
    @Test fun urlsSearchesTyping() {
        assertEquals(listOf(AgentStep.OpenUrl("https://wikipedia.org")), AgentCommands.parse("open wikipedia.org"))
        assertEquals(listOf(AgentStep.WebSearch("weather in Delhi")), AgentCommands.parse("search for weather in Delhi"))
        assertEquals(listOf(AgentStep.OpenApp("Chrome"), AgentStep.Type("hello"), AgentStep.Scroll(true)), AgentCommands.parse("launch the Chrome app; type 'hello'; scroll down"))
    }
    @Test fun ordinaryRequestsAreNotCommands() {
        ResponseKind.entries.forEach { assertNull(it.sampleUtterance, AgentCommands.parse(it.sampleUtterance)) }
        assertNull(AgentCommands.parse("open Settings and make me a sandwich"))
        assertNull(AgentCommands.parse(""))
    }
    @Test fun sensitiveLabels() {
        assertTrue(AgentCommands.isSensitive("Place order"))
        assertTrue(AgentCommands.isSensitive("Send"))
        assertFalse(AgentCommands.isSensitive("Sender settings"))
        assertFalse(AgentCommands.isSensitive("Wi-Fi"))
    }

    @Test fun sendingKeepsTheWholeMessage() {
        assertEquals(listOf(AgentStep.SendSms("Sam", "running late and sorry, then see you")), AgentCommands.parse("text Sam saying running late and sorry, then see you"))
        assertEquals(listOf(AgentStep.ComposeEmail("a@b.com", "lunch", "free at 1?"), AgentStep.Tap("Send")), AgentCommands.parse("email a@b.com about lunch saying free at 1?"))
        assertEquals(listOf(AgentStep.OpenWhatsApp("Mum", "home soon"), AgentStep.Tap("Send")), AgentCommands.parse("whatsapp Mum saying home soon"))
    }
    @Test fun callsAlarmsTimers() {
        assertEquals(listOf(AgentStep.Call("+1 555 0100")), AgentCommands.parse("call +1 555 0100"))
        assertEquals(listOf(AgentStep.SetAlarm(19, 30)), AgentCommands.parse("set an alarm for 7:30 pm"))
        assertEquals(listOf(AgentStep.SetAlarm(0, 0)), AgentCommands.parse("wake me up at 12 am"))
        assertEquals(listOf(AgentStep.SetTimer(600)), AgentCommands.parse("set a timer for 10 minutes"))
        assertNull(AgentCommands.parse("set an alarm for 25:00"))
    }
    @Test fun permissionsOnlyWhenNeeded() {
        assertEquals(listOf(android.Manifest.permission.SEND_SMS), AgentStep.SendSms("+15550100", "hi").permissions())
        assertTrue(android.Manifest.permission.READ_CONTACTS in AgentStep.SendSms("Sam", "hi").permissions())
        assertTrue(AgentStep.ComposeEmail("a@b.com", "", "x").permissions().isEmpty())
        assertFalse(AgentStep.SetAlarm(7, 0).needsControl)
    }
}
