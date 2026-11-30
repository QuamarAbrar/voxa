package app.voxa.prototype

import android.graphics.Bitmap
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class OverlayFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)

    private fun find(text: String): UiObject2 =
        waitFor { device.findObject(By.text(text)) }
            ?: throw AssertionError("Missing text: $text; foreground=${device.currentPackageName}")

    private fun desc(text: String): UiObject2 =
        waitFor { device.findObject(By.desc(text)) }
            ?: throw AssertionError("Missing description: $text")

    private fun waitFor(query: () -> UiObject2?): UiObject2? {
        val deadline = System.currentTimeMillis() + 10000
        var found: UiObject2? = null
        while (found == null && System.currentTimeMillis() < deadline) {
            instrumentation.uiAutomation.clearCache()
            found = query()
            if (found == null) Thread.sleep(150)
        }
        if (found == null) capture("glass-debug.png")
        return found
    }

    private fun capture(name: String) {
        Thread.sleep(600)
        val image = instrumentation.uiAutomation.takeScreenshot()
        val dir = instrumentation.targetContext.getExternalFilesDir(null)!!
        File(dir, name).outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }

    @Test
    fun reducedMotionAndTouchThrough() {
        val original = device.executeShellCommand("settings get global animator_duration_scale").trim()
        try {
            device.executeShellCommand("settings put global animator_duration_scale 0")
            Thread.sleep(800)
            device.executeShellCommand("appops set app.voxa.prototype SYSTEM_ALERT_WINDOW allow")
            ActivityScenario.launch(DeveloperPreviewActivity::class.java).use {
                find("Simulate “Hey Voxa” over Home").click()
                find("Listening · simulated")
                assertTrue(device.executeShellCommand("dumpsys window windows").contains("Voxa activation visual"))
                Thread.sleep(500)
                val a = instrumentation.uiAutomation.takeScreenshot()
                Thread.sleep(500)
                val b = instrumentation.uiAutomation.takeScreenshot()
                val x = a.width / 2
                val y = a.height / 2
                for (dy in -100..100 step 10) for (dx in -100..100 step 10) {
                    assertEquals(
                        "Reduced-motion orb should remain still",
                        a.getPixel(x + dx, y + dy),
                        b.getPixel(x + dx, y + dy)
                    )
                }
                a.recycle()
                b.recycle()

                device.executeShellCommand("am start -W -n com.google.android.contacts/com.android.contacts.activities.PeopleActivity")
                device.wait(Until.hasObject(By.pkg("com.google.android.contacts").depth(0)), 6000)
                assertEquals("com.google.android.contacts", device.currentPackageName)
                find("Search contacts").click()
                assertNotNull(
                    "Underlying app remains touchable",
                    waitFor { device.findObject(By.clazz("android.widget.EditText")) }
                )
                device.pressBack()
                desc("Dismiss Voxa").click()
            }
        } finally {
            if (original == "null") device.executeShellCommand("settings put global animator_duration_scale 1.0")
            else device.executeShellCommand("settings put global animator_duration_scale $original")
        }
    }

    @Test
    fun contextualAnswerAndCueRefineOverAnotherApp() {
        device.executeShellCommand("appops set app.voxa.prototype SYSTEM_ALERT_WINDOW allow")
        ActivityScenario.launch(DeveloperPreviewActivity::class.java).use {
            find("Simulate “Hey Voxa” over Home").click()
            find("Show sample").click()
            find("Make space for what matters.")
            desc("Switch to Quick answer").click()
            find("Choose one priority and start with a short focus block.")
            find("Tell me more").click()
            find("Choose one task, silence distractions, and work for a short focused block before taking a break.")
            capture("context-answer.png")
            find("Brief").click()
            find("Choose one priority and start with a short focus block.")
            desc("Switch to Screen cue").click()
            find("Example position · not screen-aware")
            assertTrue(device.executeShellCommand("dumpsys window windows").contains("Voxa example screen cue"))
            capture("context-cue.png")
            find("Another spot").click()
            find("Here is another example location.")
            capture("context-cue-alternate.png")
            find("Top example").click()
            find("Look near the top of the screen.")
            device.executeShellCommand("am start -W -n com.google.android.contacts/com.android.contacts.activities.PeopleActivity")
            device.wait(Until.hasObject(By.pkg("com.google.android.contacts").depth(0)), 6000)
            find("Search contacts").click()
            assertNotNull("Underlying app remains touchable", waitFor { device.findObject(By.clazz("android.widget.EditText")) })
            device.pressBack()
            desc("Collapse card").click()
            Thread.sleep(300)
            assertFalse(device.executeShellCommand("dumpsys window windows").contains("Voxa example screen cue"))
            desc("Expand card").click()
            find("Example position · not screen-aware")
            assertTrue(device.executeShellCommand("dumpsys window windows").contains("Voxa example screen cue"))
            desc("Dismiss Voxa").click()
            Thread.sleep(300)
            assertFalse(device.executeShellCommand("dumpsys window windows").contains("Voxa example screen cue"))
            assertEquals("com.google.android.contacts", device.currentPackageName)
        }
    }

    @Test
    fun cardsCollapseFollowUpFallbackAndCompareOverApps() {
        device.executeShellCommand("appops set app.voxa.prototype SYSTEM_ALERT_WINDOW allow")
        ActivityScenario.launch(DeveloperPreviewActivity::class.java).use {
            find("Simulate “Hey Voxa” over Home").click()
            find("Listening · simulated")
            assertEquals("com.google.android.apps.nexuslauncher", device.currentPackageName)
            assertTrue(device.executeShellCommand("dumpsys window windows").contains("Voxa activation visual"))
            // Exercise recovery before the timed listening state auto-advances.
            find("Test error").click()
            find("Couldn’t make the sample")
            Thread.sleep(600)
            assertFalse(device.executeShellCommand("dumpsys window windows").contains("Voxa activation visual"))
            find("Try again").click()
            find("Listening · simulated")
            assertTrue(device.executeShellCommand("dumpsys window windows").contains("Voxa activation visual"))
            desc("Replay activation").click()

            // Listening -> Thinking -> Speaking -> Presenting (Morning Plan)
            find("Show sample").click()
            find("Make space for what matters.")
            Thread.sleep(600)
            assertFalse(device.executeShellCommand("dumpsys window windows").contains("Voxa activation visual"))
            capture("voxa-plan-home.png")

            // Checkable step
            desc("Pick your most important task").click()
            Thread.sleep(400)
            assertTrue("Plan checkbox should toggle", desc("Pick your most important task").parent.isChecked)

            // Spoken follow-up updating existing card
            find("Simulate: “Make it shorter”").click()
            find("A little less, a little better.")
            find("Follow-up “Make it shorter”")

            // Collapse & expand
            desc("Collapse card").click()
            find("Voxa · card collapsed")
            desc("Expand card").click()
            find("A little less, a little better.")

            // Switch to Focus Timer
            desc("Switch to Focus timer").click()
            find("Focus timer")
            find("20:00")
            capture("voxa-timer-home.png")

            // Spoken follow-up on timer
            find("Simulate: “Add five minutes”").click()
            find("25:00")
            find("Start demo").click()
            find("Pause demo")

            // Verify over Clock
            device.executeShellCommand("am start -W -n com.google.android.deskclock/com.android.deskclock.DeskClock")
            device.wait(Until.hasObject(By.pkg("com.google.android.deskclock").depth(0)), 6000)
            find("Pause demo")
            assertEquals("Overlay should not replace Clock", "com.google.android.deskclock", device.currentPackageName)
            capture("voxa-timer-clock.png")

            // Verify Fallback state
            desc("Preview text fallback").click()
            find("A simple answer instead")
            find("Back to sample card").click()
            find("Focus timer")

            // Verify over Contacts and Dismiss
            device.executeShellCommand("am start -W -n com.google.android.contacts/com.android.contacts.activities.PeopleActivity")
            device.wait(Until.hasObject(By.pkg("com.google.android.contacts").depth(0)), 6000)
            assertEquals("Overlay should not replace Contacts", "com.google.android.contacts", device.currentPackageName)
            desc("Dismiss Voxa").click()
            assertTrue(device.wait(Until.gone(By.text("Focus timer")), 3000))
            assertEquals("com.google.android.contacts", device.currentPackageName)
        }
    }
}
