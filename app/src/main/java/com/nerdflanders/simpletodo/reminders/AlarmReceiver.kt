package com.nerdflanders.simpletodo.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.nerdflanders.simpletodo.TodoApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(AndroidReminderDelivery.EXTRA_ID, -1)
        if (id <= 0) {
            Log.e("AlarmReceiver", "Received alarm without a valid reminder ID")
            return
        }
        val pending = goAsync()
        val app = context.applicationContext as TodoApplication
        app.backgroundScope.launch {
            try {
                app.coordinator.deliver(id)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("AlarmReceiver", "Unable to deliver reminder $id", error)
            } finally {
                pending.finish()
            }
        }
    }
}
