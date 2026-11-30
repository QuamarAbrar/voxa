package app.voxa.prototype

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalizationTest {
    @Test
    fun `buildContext includes only connected apps and respects permission toggle`() {
        val connected = listOf(
            AppEntry("com.whatsapp", "WhatsApp"),
            AppEntry("com.spotify.music", "Spotify"),
            AppEntry("com.android.chrome", "Chrome")
        )
        val ctxOn = VoxaPersonalization.buildContext(connected, "Chrome", 19, listOf("PLAN"), enabled = true)
        assertTrue(ctxOn.isActive)
        assertEquals(listOf("WhatsApp", "Spotify", "Chrome"), ctxOn.connectedApps)
        assertEquals(listOf("messaging", "media", "browser"), ctxOn.appCategories)
        assertEquals("evening", ctxOn.timeOfDay)
        assertEquals("Chrome", ctxOn.preferredBrowser)

        val ctxOff = VoxaPersonalization.buildContext(connected, "Chrome", 19, listOf("PLAN"), enabled = false)
        assertFalse(ctxOff.isActive)
        assertTrue(ctxOff.connectedApps.isEmpty())
        assertEquals("evening", ctxOff.timeOfDay)
    }

    @Test
    fun `tailoredStarters vary recommendations based on connected app categories`() {
        val defaultStarters = VoxaPersonalization.tailoredStarters(PersonalizationContext(timeOfDay = "morning"), null)
        val personalizedCtx = PersonalizationContext(
            connectedApps = listOf("WhatsApp", "Google Keep", "Spotify"),
            appCategories = listOf("messaging", "productivity", "media"),
            timeOfDay = "evening"
        )
        val personalizedStarters = VoxaPersonalization.tailoredStarters(personalizedCtx, null)

        val defaultPlan = defaultStarters.first { it.kind == ResponseKind.PLAN }
        val customPlan = personalizedStarters.first { it.kind == ResponseKind.PLAN }
        assertNotEquals(defaultPlan.utterance, customPlan.utterance)
        assertTrue(customPlan.utterance.contains("evening"))
        assertTrue(customPlan.utterance.contains("WhatsApp"))
        assertTrue(customPlan.label.contains("For you"))

        val customDraft = personalizedStarters.first { it.kind == ResponseKind.DRAFT }
        assertTrue(customDraft.utterance.contains("evening"))
    }
}
