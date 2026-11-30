package app.voxa.prototype

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityHardeningTest {
    @Test
    fun `backend URL validator enforces HTTPS for remote and allows local HTTP only`() {
        assertEquals("http://10.0.2.2:8000", VoxaBackendClient.validateBackendUrl("http://10.0.2.2:8000/"))
        assertEquals("http://127.0.0.1:8000", VoxaBackendClient.validateBackendUrl("http://127.0.0.1:8000"))
        assertEquals("http://localhost:8000", VoxaBackendClient.validateBackendUrl("http://localhost:8000"))
        assertEquals("https://voxa.example.com", VoxaBackendClient.validateBackendUrl("https://voxa.example.com/"))

        assertNull(VoxaBackendClient.validateBackendUrl("http://voxa.example.com"))
        assertNull(VoxaBackendClient.validateBackendUrl("http://192.168.1.50:8000"))
        assertNull(VoxaBackendClient.validateBackendUrl("file:///etc/passwd"))
        assertNull(VoxaBackendClient.validateBackendUrl("javascript:alert(1)"))
        assertNull(VoxaBackendClient.validateBackendUrl("https://user:pass@voxa.example.com"))
    }

    @Test
    fun `dial number sanitizer blocks USSD and MMI injection codes`() {
        assertNull(AgentCommands.sanitizeDialNumber("*#06#"))
        assertNull(AgentCommands.sanitizeDialNumber("*21*1234567890#"))
        assertNull(AgentCommands.sanitizeDialNumber("12"))
        assertEquals("+15551234567", AgentCommands.sanitizeDialNumber("+1 (555) 123-4567"))
        assertEquals("5551234567", AgentCommands.sanitizeDialNumber("555-123-4567"))
    }

    @Test
    fun `dangerous URL schemes are not parsed as OpenUrl`() {
        assertNull(AgentCommands.parse("open javascript:alert(1)"))
        assertNull(AgentCommands.parse("open file:///sdcard/Download/x.html"))
        assertNull(AgentCommands.parse("open intent://scan/#Intent;end"))
        val safe = AgentCommands.parse("open https://example.com")
        assertNotNull(safe)
        assertTrue(safe!!.single() is AgentStep.OpenUrl)
    }

    @Test
    fun `sensitive tap detection catches destructive and auth keywords`() {
        assertTrue(AgentCommands.isSensitive("Erase all data"))
        assertTrue(AgentCommands.isSensitive("Reset network"))
        assertTrue(AgentCommands.isSensitive("Authorize device"))
        assertTrue(AgentCommands.isSensitive("Confirm purchase"))
        assertFalse(AgentCommands.isSensitive("Open settings"))
    }
}
