package com.nerdflanders.simpletodo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nerdflanders.simpletodo.data.Reminder
import com.nerdflanders.simpletodo.ui.ListScreen
import com.nerdflanders.simpletodo.ui.ReminderListState
import com.nerdflanders.simpletodo.ui.TodoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ListScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun deletionRequiresConfirmationAndCompletionUsesTheSelectedId() {
        var deleted: Long? = null
        var completed: Long? = null
        compose.setContent {
            TodoTheme {
                ListScreen(
                    state = ReminderListState(items = listOf(Reminder(7, "Buy milk", 1))),
                    busyIds = emptySet(),
                    onComplete = { completed = it },
                    onDelete = { deleted = it },
                    onRetry = {},
                )
            }
        }
        compose.onNodeWithText("Overdue").assertIsDisplayed()
        compose.onNodeWithContentDescription("Complete Buy milk").performClick()
        compose.runOnIdle { assertEquals(7L, completed) }
        compose.onNodeWithContentDescription("Delete Buy milk").performClick()
        compose.onNodeWithText("Delete reminder?").assertIsDisplayed()
        compose.runOnIdle { assertEquals(null, deleted) }
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Delete reminder?").assertDoesNotExist()
        compose.onNodeWithContentDescription("Delete Buy milk").performClick()
        compose.onNodeWithText("Delete", useUnmergedTree = true).performClick()
        compose.runOnIdle { assertEquals(7L, deleted) }
    }
}
