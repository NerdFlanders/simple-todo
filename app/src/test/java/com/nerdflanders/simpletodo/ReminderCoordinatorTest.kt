package com.nerdflanders.simpletodo

import com.nerdflanders.simpletodo.data.Reminder
import com.nerdflanders.simpletodo.data.ReminderDao
import com.nerdflanders.simpletodo.reminders.ReminderCoordinator
import com.nerdflanders.simpletodo.reminders.ReminderDelivery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderCoordinatorTest {
    private val dao = MemoryDao()
    private val delivery = FakeDelivery()
    private var now = 100L
    private val coordinator = ReminderCoordinator(dao, delivery) { now }

    @Test
    fun savesPastReminderWithoutImmediateAlarmOrNotification() = runTest {
        val result = coordinator.add(" past ", 90)
        assertEquals("past", dao.find(result.reminder.id)?.text)
        assertTrue(delivery.scheduled.isEmpty())
        assertTrue(delivery.notified.isEmpty())
    }

    @Test
    fun permissionWarningDoesNotLoseSavedReminder() = runTest {
        delivery.warning = "Notifications disabled"
        val result = coordinator.add("future", 200)
        assertEquals("Notifications disabled", result.warning)
        assertNotNull(dao.find(result.reminder.id))
    }

    @Test
    fun schedulingFailureIsReportedAfterDurableInsertion() = runTest {
        delivery.failSchedule = true
        val result = coordinator.add("future", 200)
        assertNotNull(result.warning)
        assertNotNull(dao.find(result.reminder.id))
    }

    @Test
    fun storageFailureDoesNotScheduleAnAlert() = runTest {
        dao.failInsert = true
        try {
            coordinator.add("future", 200)
            throw AssertionError("Expected storage failure")
        } catch (_: IllegalStateException) {
            assertTrue(delivery.scheduled.isEmpty())
        }
    }

    @Test
    fun completeAndDeleteCancelAlertsAndPreventDelivery() = runTest {
        val complete = coordinator.add("complete", 200).reminder
        val delete = coordinator.add("delete", 200).reminder
        coordinator.complete(complete.id)
        coordinator.delete(delete.id)
        now = 300
        coordinator.deliver(complete.id)
        coordinator.deliver(delete.id)
        assertEquals(listOf(complete.id, delete.id), delivery.cancelled)
        assertTrue(dao.find(complete.id)!!.completed)
        assertNull(dao.find(delete.id))
        assertTrue(delivery.notified.isEmpty())
    }

    @Test
    fun deliveredReminderIsNotAlertedAgainDuringReconciliation() = runTest {
        val reminder = coordinator.add("future", 200).reminder
        now = 200
        coordinator.deliver(reminder.id)
        coordinator.deliver(reminder.id)
        now = 100
        delivery.scheduled.clear()
        coordinator.reconcile()
        assertEquals(listOf(reminder.id), delivery.notified)
        assertTrue(dao.find(reminder.id)!!.notified)
        assertTrue(delivery.scheduled.isEmpty())
    }

    @Test
    fun earlyOrStaleAlarmIsRescheduledRatherThanDelivered() = runTest {
        val reminder = coordinator.add("future", 200).reminder
        delivery.scheduled.clear()
        coordinator.deliver(reminder.id)
        assertEquals(listOf(reminder.id), delivery.scheduled)
        assertTrue(delivery.notified.isEmpty())
        assertFalse(dao.find(reminder.id)!!.notified)
    }

    @Test
    fun disabledNotificationDoesNotFalselyMarkReminderDelivered() = runTest {
        val reminder = coordinator.add("future", 200).reminder
        delivery.notificationsEnabled = false
        now = 200
        coordinator.deliver(reminder.id)
        assertTrue(delivery.notified.isEmpty())
        assertFalse(dao.find(reminder.id)!!.notified)
    }

    @Test
    fun reconciliationRestoresOnlyFutureIncompleteUndeliveredReminders() = runTest {
        coordinator.add("past", 90)
        val future = coordinator.add("future", 200).reminder
        val completed = coordinator.add("complete", 200).reminder
        coordinator.complete(completed.id)
        delivery.scheduled.clear()
        coordinator.reconcile()
        assertEquals(listOf(future.id), delivery.scheduled)
    }

    private class FakeDelivery : ReminderDelivery {
        val scheduled = mutableListOf<Long>()
        val cancelled = mutableListOf<Long>()
        val notified = mutableListOf<Long>()
        var warning: String? = null
        var failSchedule = false
        var notificationsEnabled = true
        override fun schedule(reminder: Reminder): String? {
            check(!failSchedule) { "Alarm service failed" }
            scheduled += reminder.id
            return warning
        }
        override fun cancel(id: Long) { cancelled += id }
        override fun notify(reminder: Reminder): Boolean {
            if (!notificationsEnabled) return false
            notified += reminder.id
            return true
        }
    }

    private class MemoryDao : ReminderDao {
        private val data = MutableStateFlow<List<Reminder>>(emptyList())
        private var nextId = 1L
        var failInsert = false
        override fun observeAll() = data
        override suspend fun find(id: Long) = data.value.find { it.id == id }
        override suspend fun pending() = data.value.filter { !it.completed && !it.notified }
        override suspend fun insert(reminder: Reminder): Long {
            check(!failInsert) { "Storage failed" }
            val id = nextId++
            data.value += reminder.copy(id = id)
            return id
        }
        override suspend fun complete(id: Long) {
            data.value = data.value.map { if (it.id == id) it.copy(completed = true) else it }
        }
        override suspend fun markNotified(id: Long) {
            data.value = data.value.map { if (it.id == id) it.copy(notified = true) else it }
        }
        override suspend fun delete(id: Long) {
            data.value = data.value.filterNot { it.id == id }
        }
    }
}
