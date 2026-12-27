package com.nerdflanders.simpletodo

import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationDeliveryTest {
    @Test
    fun futureAlarmDeliversNotificationAndCompletionClearsIt() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<TodoApplication>()
        val capability = app.delivery.capability()
        assumeTrue("Enable notifications and exact alarms to exercise delivery", capability.notificationsEnabled && capability.exact)
        val manager = app.getSystemService(NotificationManager::class.java)
        val reminder = app.coordinator.add("Instrumentation reminder", System.currentTimeMillis() + 2_000).reminder
        try {
            val deadline = System.currentTimeMillis() + 20_000
            while (System.currentTimeMillis() < deadline &&
                (manager.activeNotifications.none { it.tag == reminder.id.toString() } ||
                    app.database.reminders().find(reminder.id)?.notified != true)
            ) {
                delay(100)
            }
            assertTrue("Scheduled alert was not delivered", manager.activeNotifications.any { it.tag == reminder.id.toString() })
            assertTrue(app.database.reminders().find(reminder.id)!!.notified)
            app.coordinator.complete(reminder.id)
            assertTrue(manager.activeNotifications.none { it.tag == reminder.id.toString() })
        } finally {
            app.coordinator.delete(reminder.id)
        }
    }
}
