package app.voxa.prototype

import android.graphics.Bitmap
import java.io.File
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeFlowTest {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private fun text(value: String): UiObject2 = waitFor { device.findObject(By.text(value)) }
    private fun desc(value: String): UiObject2 = waitFor { device.findObject(By.desc(value)) }
    private fun waitFor(query: () -> UiObject2?): UiObject2 {
        val deadline = System.currentTimeMillis() + 10000
        while (System.currentTimeMillis() < deadline) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.clearCache()
            query()?.let { return it }
            Thread.sleep(100)
        }
        throw AssertionError("Expected element not found")
    }

    private fun capture(name: String) {
        Thread.sleep(500)
        val image = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)!!
        File(dir, name).outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }

    @Test fun firstRunReturningAndContextualResponses() {
        val prefs = InstrumentationRegistry.getInstrumentation().targetContext.getSharedPreferences("voxa_demo_preferences", 0)
        val previous = prefs.all.toMap()
        prefs.edit().clear().commit()
        try {
            ActivityScenario.launch(MainActivity::class.java).use {
                text("Start 20m focus")
                capture("research-first.png")
                text("Other tasks").click()
                text("Plan a focused morning").click()
                text("A little structure for your morning.")
                text("0 of 2 steps complete")
                capture("research-plan.png")
                desc("Pick your most important task").click()
                text("1 of 2 steps complete")
                text("Make the plan shorter").click()
                text("One thing at a time.")
                text("1 of 1 steps complete")
                capture("research-refined.png")
                text("Restore the full plan").click()
                text("1 of 2 steps complete")
                text("Not now").click()
                assertNull(device.findObject(By.text("A useful next step")))
                text("Ask Voxa").click()
                text("Start a 20m focus timer").click()
                text("20:00")
                text("Start 20m focus")
                capture("research-timer.png")
                text("Add 5 minutes").click()
                text("25:00")
                text("Start 25m focus").click()
                text("Counting down · stay with one thing")
                text("Pause").click()
                text("Resume")
                text("Reset").click()
                text("25:00")
                text("Preferences").click()
                text("What Voxa remembers")
                capture("research-preferences.png")
                text("More detail").click()
                text("Back to Voxa").click()
                text("Ask Voxa").click()
                text("How do I focus?").click()
                text("Choose one task, silence distractions, and work for a short focused block before taking a break.")
                capture("research-answer.png")
                text("Keep it brief").click()
                text("Choose one priority and start with a short focus block.")
                text("Tell me more").click()
                text("Choose one task, silence distractions, and work for a short focused block before taking a break.")
                text("Ask Voxa").click()
                text("Compare focus blocks").click()
                text("Choose a focus block")
                capture("research-comparison.png")
                text("Ask Voxa").click()
                text("Help with a screen").click()
                text("Voxa can't see your screen in this preview. A real screen-aware feature would ask you to share context first.")
                capture("research-context.png")
                text("See an example").click()
                text("A screen cue, explained")
                text("Home").click()
                text("Ready for another\n20m focus?")
                capture("research-return.png")
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                text("Ready for another\n20m focus?")
                text("Preferences").click()
                text("More detail")
                assertEquals("DETAILED", prefs.getString("answer_style", null))
                text("No preference").click()
                assertEquals("DEFAULT", prefs.getString("answer_style", null))
                text("Developer preview").click()
                text("Simulate “Hey Voxa” over Home")
            }
        } finally {
            val edit = prefs.edit().clear()
            previous.forEach { (key, value) -> when (value) {
                is String -> edit.putString(key, value)
                is Boolean -> edit.putBoolean(key, value)
                is Int -> edit.putInt(key, value)
            } }
            edit.commit()
        }
    }
}
