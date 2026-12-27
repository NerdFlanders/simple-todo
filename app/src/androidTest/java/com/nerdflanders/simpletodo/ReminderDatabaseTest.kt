package com.nerdflanders.simpletodo

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nerdflanders.simpletodo.data.Reminder
import com.nerdflanders.simpletodo.data.ReminderDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<TodoApplication>()
    private val name = "reminder-persistence-test.db"
    private var database = Room.databaseBuilder(context, ReminderDatabase::class.java, name).build()

    @After
    fun cleanUp() {
        database.close()
        context.deleteDatabase(name)
    }

    @Test
    fun remindersSurviveDatabaseReopenAndSupportCompletionAndDeletion() = runBlocking {
        context.deleteDatabase(name)
        val dao = database.reminders()
        val later = dao.insert(Reminder(text = "Later", dueAt = 200))
        val earlier = dao.insert(Reminder(text = "Earlier", dueAt = 100))
        dao.complete(earlier)
        database.close()
        database = Room.databaseBuilder(context, ReminderDatabase::class.java, name).build()
        val reopened = database.reminders()
        assertEquals(listOf(earlier, later), reopened.observeAll().first().map { it.id })
        assertEquals(true, reopened.find(earlier)?.completed)
        assertEquals(listOf(later), reopened.pending().map { it.id })
        reopened.delete(later)
        assertNull(reopened.find(later))
    }
}
