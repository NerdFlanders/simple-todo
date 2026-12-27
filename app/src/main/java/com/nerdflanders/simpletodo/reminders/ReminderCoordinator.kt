package com.nerdflanders.simpletodo.reminders

import android.util.Log
import com.nerdflanders.simpletodo.data.Reminder
import com.nerdflanders.simpletodo.data.ReminderDao
import com.nerdflanders.simpletodo.data.validatedText
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface ReminderDelivery {
    fun schedule(reminder: Reminder): String?
    fun cancel(id: Long)
    fun notify(reminder: Reminder): Boolean
}

data class SaveResult(val reminder: Reminder, val warning: String?)

class ReminderCoordinator(
    private val dao: ReminderDao,
    private val delivery: ReminderDelivery,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()

    suspend fun add(text: String, dueAt: Long): SaveResult = mutex.withLock {
        val reminder = Reminder(text = validatedText(text), dueAt = dueAt)
        val saved = reminder.copy(id = dao.insert(reminder))
        val warning = if (dueAt > now()) scheduleSafely(saved) else null
        SaveResult(saved, warning)
    }

    suspend fun complete(id: Long): String? = mutex.withLock {
        dao.complete(id)
        cancelSafely(id)
    }

    suspend fun delete(id: Long): String? = mutex.withLock {
        dao.delete(id)
        cancelSafely(id)
    }

    suspend fun reconcile(): String? = mutex.withLock {
        var warning: String? = null
        dao.pending().filter { it.dueAt > now() }.forEach {
            scheduleSafely(it)?.let { issue -> warning = issue }
        }
        warning
    }

    suspend fun deliver(id: Long) = mutex.withLock {
        val reminder = dao.find(id) ?: return@withLock
        if (reminder.completed || reminder.notified) return@withLock
        if (reminder.dueAt > now()) {
            scheduleSafely(reminder)
        } else if (delivery.notify(reminder)) {
            dao.markNotified(id)
        }
    }

    private fun scheduleSafely(reminder: Reminder): String? = try {
        delivery.schedule(reminder)
    } catch (error: RuntimeException) {
        Log.e("ReminderCoordinator", "Unable to schedule reminder ${reminder.id}", error)
        "Its alert could not be scheduled. Open the app to retry."
    }

    private fun cancelSafely(id: Long): String? = try {
        delivery.cancel(id)
        null
    } catch (error: RuntimeException) {
        Log.e("ReminderCoordinator", "Unable to cancel reminder $id", error)
        "Reminder updated, but its displayed notification could not be cleared."
    }
}
