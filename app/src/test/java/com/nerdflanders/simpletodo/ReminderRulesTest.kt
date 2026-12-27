package com.nerdflanders.simpletodo

import com.nerdflanders.simpletodo.data.Reminder
import com.nerdflanders.simpletodo.data.groupReminders
import com.nerdflanders.simpletodo.data.initialSchedule
import com.nerdflanders.simpletodo.data.validatedText
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class ReminderRulesTest {
    @Test
    fun roundsToStrictlyFutureFiveMinuteBoundary() {
        assertEquals(
            LocalDateTime.parse("2026-12-27T15:10"),
            initialSchedule(LocalDateTime.parse("2026-12-27T15:05")),
        )
        assertEquals(
            LocalDateTime.parse("2026-12-27T15:05"),
            initialSchedule(LocalDateTime.parse("2026-12-27T15:04:59")),
        )
    }

    @Test
    fun roundingCarriesTheDateAcrossMidnight() {
        assertEquals(
            LocalDateTime.parse("2027-01-01T00:00"),
            initialSchedule(LocalDateTime.parse("2026-12-31T23:59:30")),
        )
    }

    @Test
    fun trimsEnteredReminder() {
        assertEquals("Buy milk", validatedText(" \nBuy milk\t "))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsWhitespaceOnlyReminder() {
        validatedText(" \n\t ")
    }

    @Test
    fun groupsIncompleteThenCompletedWithStableChronologicalOrder() {
        val reminders = listOf(
            Reminder(4, "later", 120),
            Reminder(3, "same time second", 100),
            Reminder(5, "done", 10, completed = true),
            Reminder(2, "same time first", 100),
            Reminder(1, "overdue", 99),
        )
        val groups = groupReminders(reminders, 100)
        assertEquals(listOf(1L), groups.overdue.map { it.id })
        assertEquals(listOf(2L, 3L, 4L), groups.upcoming.map { it.id })
        assertEquals(listOf(5L), groups.completed.map { it.id })
        assertEquals(listOf(1L, 2L, 3L), groupReminders(reminders, 101).overdue.map { it.id })
    }
}
