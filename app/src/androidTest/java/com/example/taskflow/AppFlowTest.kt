package com.example.taskflow

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.services.storage.TestStorage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * CONCEPT: Instrumented end-to-end UI tests with the Compose testing APIs.
 * They launch the REAL app (real Hilt graph, Room database, DataStore and Service)
 * on an emulator and drive it the way a user would. Each test saves screenshots.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AppFlowTest {

    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val id = System.currentTimeMillis().toString().takeLast(5)

    // ---------- helpers ----------

    private fun waitForText(text: String, timeout: Long = 15_000) =
        compose.waitUntil(timeout) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun waitForNoText(text: String, timeout: Long = 15_000) =
        compose.waitUntil(timeout) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isEmpty()
        }

    private fun field(label: String) = compose.onNode(hasSetTextAction() and hasText(label))

    private fun addTask(title: String, description: String = "") {
        waitForText("New task")
        compose.onNodeWithText("New task").performClick()
        waitForText("Add task")
        field("Title").performTextInput(title)
        if (description.isNotEmpty()) field("Description").performTextInput(description)
        compose.onNodeWithText("Add task").performClick()
        waitForNoText("Add task")          // back on the list (save is async)
        waitForText(title)
    }

    private fun screenshot(name: String) {
        runCatching {
            compose.waitForIdle()
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            TestStorage().openOutputFile("screenshots/$name.png").use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }.onFailure { Log.w("AppFlowTest", "Screenshot $name failed", it) }
    }

    // ---------- tests ----------

    @Test fun addTask_appearsInList() {
        addTask("Buy milk $id", "Two litres, low fat")
        compose.onNodeWithText("Buy milk $id").assertExists()
        screenshot("01_task_list")
    }

    @Test fun search_filtersTheList() {
        addTask("Alpha $id")
        addTask("Beta $id")
        compose.onNode(hasSetTextAction()).performTextInput("Alpha $id")
        waitForNoText("Beta $id")          // debounced Room query swapped in
        compose.onNodeWithText("Alpha $id").assertExists()
        screenshot("02_search")
    }

    @Test fun editTask_changesPriority() {
        addTask("Edit me $id")
        compose.onNodeWithText("Edit me $id").performClick()
        waitForText("Save changes")
        compose.onNodeWithText("High").performClick()
        screenshot("03_task_detail")
        compose.onNodeWithText("Save changes").performClick()
        waitForNoText("Save changes")
        waitForText("Edit me $id")
        compose.onNodeWithText("High").assertExists()
    }

    @Test fun swipeToDelete_thenUndo() {
        addTask("Swipe me $id")
        compose.onNodeWithText("Swipe me $id").performTouchInput { swipeLeft() }
        waitForText("Deleted")
        screenshot("04_undo_snackbar")
        compose.onNodeWithText("Undo").performClick()
        waitForText("Swipe me $id")
    }

    @Test fun settings_nameAppearsInGreeting() {
        compose.onNodeWithContentDescription("Settings").performClick()
        waitForText("Your name")
        field("Your name").performTextInput("Asha")
        compose.onNodeWithText("Save").performClick()
        screenshot("05_settings")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Hi, Asha")
        screenshot("06_greeting")
    }

    @Test fun focusSession_showsLiveBannerAndStops() {
        addTask("Focus task $id")
        compose.onNodeWithText("Focus task $id").performClick()
        waitForText("Start focus")
        compose.onNodeWithText("Start focus", substring = true).performClick()
        waitForText("left")                // detail screen shows the live countdown
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Focusing on")         // banner driven by the Service's StateFlow
        screenshot("07_focus_banner")
        compose.onNodeWithText("Stop").performClick()
        waitForNoText("Focusing on")
    }
}
