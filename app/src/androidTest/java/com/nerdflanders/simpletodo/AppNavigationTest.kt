package com.nerdflanders.simpletodo

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import com.nerdflanders.simpletodo.ui.ReminderViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class AppNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchOpensKeyboardAndNavigationAndRecreationPreserveDraft() {
        compose.onNodeWithText("Reminder").assertIsFocused()
        compose.waitUntil(10_000) {
            ViewCompat.getRootWindowInsets(compose.activity.window.decorView)
                ?.isVisible(WindowInsetsCompat.Type.ime()) == true
        }
        compose.onNodeWithText("Reminder").performTextInput("Unsaved draft")
        compose.onNodeWithContentDescription("Show reminders").performClick()
        compose.onNodeWithContentDescription("Add a reminder").performClick()
        compose.onNodeWithText("Reminder").assertIsFocused().assertTextContains("Unsaved draft")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Reminder").assertIsFocused().assertTextContains("Unsaved draft")
    }

    @Test
    fun realInsertionKeepsEntryFocusedAndListSupportsCompletionAndDeletion() {
        val app = compose.activity.application as TodoApplication
        val reminderText = "Entry test ${System.nanoTime()}"
        try {
            compose.runOnIdle {
                ViewModelProvider(compose.activity)[ReminderViewModel::class.java]
                    .setDate(LocalDate.now().minusDays(1))
            }
            compose.onNodeWithText("Reminder").performTextInput(reminderText)
            compose.onNodeWithContentDescription("Add reminder").performClick()
            compose.onNodeWithText("Reminder added.").assertIsDisplayed()
            compose.onNodeWithText("Reminder").assertIsFocused()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
            compose.onNodeWithContentDescription("Show reminders").performClick()
            compose.onNodeWithText("Overdue").assertIsDisplayed()
            compose.onNodeWithText(reminderText).assertIsDisplayed()
            compose.onNodeWithContentDescription("Complete $reminderText").performClick()
            compose.onAllNodesWithText("Completed", useUnmergedTree = true)[0].assertIsDisplayed()
            compose.onNodeWithContentDescription("Delete $reminderText").performClick()
            compose.onNodeWithText("Delete", useUnmergedTree = true).performClick()
            compose.onNodeWithText(reminderText).assertDoesNotExist()
        } finally {
            runBlocking {
                app.database.reminders().observeAll().first()
                    .filter { it.text == reminderText }
                    .forEach { app.coordinator.delete(it.id) }
            }
        }
    }
}
