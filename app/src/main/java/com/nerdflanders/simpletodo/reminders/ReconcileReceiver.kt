package com.nerdflanders.simpletodo.reminders

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.nerdflanders.simpletodo.TodoApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ReconcileReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        val pending = goAsync()
        val app = context.applicationContext as TodoApplication
        app.backgroundScope.launch {
            try {
                app.coordinator.reconcile()?.let { Log.w("ReconcileReceiver", it) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("ReconcileReceiver", "Unable to restore reminder alarms", error)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val ACTIONS = buildSet {
            add(Intent.ACTION_BOOT_COMPLETED)
            add(Intent.ACTION_TIME_CHANGED)
            add(Intent.ACTION_TIMEZONE_CHANGED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
            }
        }
    }
}
