package app.voxa.prototype

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import java.io.File

class VoxaFlowTest {
    @get:Rule val rule = createAndroidComposeRule<LegacyActivity>()

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        rule.waitForIdle()
        instrumentation.waitForIdleSync()
        Thread.sleep(350) // Allow the emulator's compositor to present the new frame.
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        val dir = instrumentation.targetContext.getExternalFilesDir(null)!!
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    @Test fun captureCoreFlow() {
        rule.onNodeWithText("Tap to talk").assertIsDisplayed()
        capture("voxa-idle.png")
        rule.onNodeWithText("Tap to talk").performClick()
        rule.onNodeWithText("Your request").assertIsDisplayed()
        capture("voxa-listening.png")
        rule.onNodeWithText("Finish listening").performClick()
        rule.waitUntil(timeoutMillis = 8_000) { rule.onAllNodesWithText("A focused morning").fetchSemanticsNodes().isNotEmpty() }
        rule.waitUntil(timeoutMillis = 8_000) { rule.onAllNodesWithText("Start another request").fetchSemanticsNodes().isNotEmpty() }
        capture("voxa-answer.png")
        rule.onNodeWithText("Make it shorter").performClick()
        rule.waitUntil(timeoutMillis = 8_000) { rule.onAllNodesWithText("Start another request").fetchSemanticsNodes().isNotEmpty() }
        capture("voxa-refined.png")
    }

    @Test fun guidedFlowAndRefinement() {
        rule.onNodeWithText("Tap to talk").assertIsDisplayed().performClick()
        rule.onNodeWithText("Your request").assertIsDisplayed()
        rule.onNodeWithText("Finish listening").performClick()
        rule.waitUntil(timeoutMillis = 8_000) {
            rule.onAllNodesWithText("A focused morning").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Pick your most important task").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pick your most important task").assertIsOff().performClick().assertIsOn()
        rule.onNodeWithText("Make it shorter").performClick()
        rule.onNodeWithText("A lighter morning").assertIsDisplayed()
        rule.onNodeWithText("Take a short break").assertIsDisplayed()
        rule.onNodeWithContentDescription("Close plan").performClick()
        rule.onNodeWithText("Try a conversation").assertIsDisplayed()
    }

    @Test fun failureAndFallbackAreRecoverable() {
        rule.onNodeWithText("Error").performClick()
        rule.onNodeWithText("Couldn’t make a plan").assertIsDisplayed()
        rule.onNodeWithText("Try the demo again").performClick()
        rule.onNodeWithText("Your request").assertIsDisplayed()
    }

    @Test fun textFallbackCanReturnToStart() {
        rule.onNodeWithText("Text fallback").performClick()
        rule.onNodeWithText("A simple answer instead").assertIsDisplayed()
        rule.onNodeWithText("Back to start").performClick()
        rule.onNodeWithText("Try a conversation").assertIsDisplayed()
    }
}
