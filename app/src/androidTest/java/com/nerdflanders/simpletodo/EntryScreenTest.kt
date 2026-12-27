package com.nerdflanders.simpletodo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.nerdflanders.simpletodo.ui.EntryScreen
import com.nerdflanders.simpletodo.ui.TodoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class EntryScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun startsFocusedAndSupportsRepeatedEntryWithoutLosingSchedule() {
        val inserted = mutableListOf<String>()
        compose.setContent {
            var text by remember { mutableStateOf("") }
            var focus by remember { mutableStateOf(0) }
            TodoTheme {
                EntryScreen(
                    text = text,
                    date = LocalDate.of(2026, 12, 27),
                    time = LocalTime.of(14, 30),
                    saving = false,
                    focusRequest = focus,
                    onTextChange = { text = it },
                    onDateChange = {},
                    onTimeChange = {},
                    onAdd = { inserted += text; text = ""; focus++ },
                )
            }
        }
        compose.onNodeWithText("Reminder").assertIsFocused().performTextInput("First")
        compose.onNodeWithContentDescription("Add reminder").performClick()
        compose.onNodeWithText("Reminder").assertIsFocused().performTextInput("Second")
        compose.onNodeWithContentDescription("Add reminder").performClick()
        compose.runOnIdle { assertEquals(listOf("First", "Second"), inserted) }
        compose.onNodeWithText("Reminder").assertIsFocused()
    }

    @Test
    fun clockDialSelectsHourThenMinuteAndCancelPreservesConfirmedTime() {
        var selected: LocalTime? = null
        compose.setContent {
            var time by remember { mutableStateOf(LocalTime.of(2, 30)) }
            TodoTheme {
                EntryScreen(
                    text = "",
                    date = LocalDate.of(2026, 12, 27),
                    time = time,
                    saving = false,
                    focusRequest = 0,
                    onTextChange = {},
                    onDateChange = {},
                    onTimeChange = { time = it; selected = it },
                    onAdd = {},
                )
            }
        }
        compose.onNodeWithText("Time:", substring = true).performClick()
        compose.onNodeWithContentDescription("3 o'clock", useUnmergedTree = true).performClick()
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithContentDescription("10 minutes", useUnmergedTree = true)
                .fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithContentDescription("10 minutes", useUnmergedTree = true).performClick()
        compose.onNodeWithText("OK").performClick()
        compose.runOnIdle { assertEquals(LocalTime.of(3, 10), selected) }

        compose.onNodeWithText("Time:", substring = true).performClick()
        compose.onNodeWithContentDescription("5 o'clock", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(LocalTime.of(3, 10), selected) }
    }
}
