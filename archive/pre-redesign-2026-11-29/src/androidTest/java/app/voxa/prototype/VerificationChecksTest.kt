package app.voxa.prototype

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class VerificationChecksTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private fun waitFor(text: String): UiObject2 {
        val deadline = System.currentTimeMillis() + 12000
        while (System.currentTimeMillis() < deadline) {
            instrumentation.uiAutomation.clearCache()
            device.findObject(By.text(text))?.let { return it }
            Thread.sleep(100)
        }
        throw AssertionError("Missing text: $text")
    }

    private fun withRestoredPreferences(block: () -> Unit) {
        val prefs = instrumentation.targetContext.getSharedPreferences("voxa_demo_preferences", 0)
        val previous = prefs.all.toMap()
        try { block() } finally {
            val edit = prefs.edit().clear()
            previous.forEach { (key, value) -> when (value) {
                is String -> edit.putString(key, value)
                is Boolean -> edit.putBoolean(key, value)
                is Int -> edit.putInt(key, value)
                is Long -> edit.putLong(key, value)
                is Float -> edit.putFloat(key, value)
                is Set<*> -> edit.putStringSet(key, value.filterIsInstance<String>().toSet())
            } }
            edit.commit()
        }
    }

    @Test fun timerCountsDownAndPauses() = withRestoredPreferences {
        val originalMotion = device.executeShellCommand("settings get global animator_duration_scale").trim()
        device.executeShellCommand("settings put global animator_duration_scale 0")
        try { ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("25m").click()
            waitFor("Start 25m focus").click()
            waitFor("25:00")
            waitFor("Start 25m focus").click()
            waitFor("Counting down · stay with one thing")
            Thread.sleep(2500)
            instrumentation.uiAutomation.clearCache()
            assertNotNull("A running timer should actually count below 25:00", device.findObject(By.text(Pattern.compile("24:5[0-9]"))))
            waitFor("Pause").click()
            waitFor("Resume")
            waitFor("End early").click()
            waitFor("Session ended early")
            waitFor("Take a 5m break")
        } } finally {
            device.executeShellCommand("settings put global animator_duration_scale ${if (originalMotion == "null") "1.0" else originalMotion}")
        }
    }

    @Test fun changingDetailPreferenceAffectsNextAnswer() = withRestoredPreferences {
        val originalMotion = device.executeShellCommand("settings get global animator_duration_scale").trim()
        device.executeShellCommand("settings put global animator_duration_scale 0")
        try { ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Preferences").click()
            waitFor("More detail").click()
            waitFor("Back to Voxa").click()
            waitFor("Other tasks").click()
            waitFor("How do I focus?").click()
            waitFor("Choose one task, silence distractions, and work for a short focused block before taking a break.")
            waitFor("Preferences").click()
            waitFor("Concise").click()
            waitFor("Back to Voxa").click()
            waitFor("Ask Voxa").click()
            waitFor("How can Voxa help?")
            device.findObjects(By.text("How do I focus?")).last().click()
            waitFor("Choose one priority and start with a short focus block.")
        } } finally {
            device.executeShellCommand("settings put global animator_duration_scale ${if (originalMotion == "null") "1.0" else originalMotion}")
        }
    }
}
