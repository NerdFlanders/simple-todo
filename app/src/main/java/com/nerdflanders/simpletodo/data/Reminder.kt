package com.nerdflanders.simpletodo.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val dueAt: Long,
    val completed: Boolean = false,
    val notified: Boolean = false,
)

fun initialSchedule(now: LocalDateTime): LocalDateTime =
    now.truncatedTo(ChronoUnit.MINUTES).plusMinutes((5 - now.minute % 5).toLong())

fun validatedText(text: String): String {
    val trimmed = text.trim()
    require(trimmed.isNotEmpty()) { "Write a reminder first." }
    return trimmed
}

data class ReminderGroups(
    val overdue: List<Reminder>,
    val upcoming: List<Reminder>,
    val completed: List<Reminder>,
)

fun groupReminders(reminders: List<Reminder>, now: Long): ReminderGroups {
    val ordered = reminders.sortedWith(compareBy<Reminder> { it.dueAt }.thenBy { it.id })
    return ReminderGroups(
        overdue = ordered.filter { !it.completed && it.dueAt < now },
        upcoming = ordered.filter { !it.completed && it.dueAt >= now },
        completed = ordered.filter { it.completed },
    )
}
