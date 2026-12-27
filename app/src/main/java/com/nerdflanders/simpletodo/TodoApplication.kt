package com.nerdflanders.simpletodo

import android.app.Application
import androidx.room.Room
import com.nerdflanders.simpletodo.data.ReminderDatabase
import com.nerdflanders.simpletodo.reminders.AndroidReminderDelivery
import com.nerdflanders.simpletodo.reminders.ReminderCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TodoApplication : Application() {
    val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val database by lazy {
        Room.databaseBuilder(this, ReminderDatabase::class.java, "reminders.db").build()
    }
    val delivery by lazy { AndroidReminderDelivery(this) }
    val coordinator by lazy { ReminderCoordinator(database.reminders(), delivery) }
}
