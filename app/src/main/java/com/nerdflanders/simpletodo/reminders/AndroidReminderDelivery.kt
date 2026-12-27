package com.nerdflanders.simpletodo.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.nerdflanders.simpletodo.MainActivity
import com.nerdflanders.simpletodo.R
import com.nerdflanders.simpletodo.data.Reminder

data class AlertCapability(val notificationsEnabled: Boolean, val exact: Boolean) {
    val warning: String?
        get() = when {
            !notificationsEnabled -> "Notifications are disabled. Reminders are still saved."
            !exact -> "Alert timing is approximate. Allow exact alarms for on-time reminders."
            else -> null
        }
}

class AndroidReminderDelivery(private val context: Context) : ReminderDelivery {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    init {
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alerts for your scheduled reminders"
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            },
        )
    }

    fun capability(): AlertCapability = AlertCapability(
        notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            notifications.getNotificationChannel(CHANNEL).importance != NotificationManager.IMPORTANCE_NONE,
        exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms(),
    )

    override fun schedule(reminder: Reminder): String? {
        val capability = capability()
        if (!capability.notificationsEnabled) {
            cancel(reminder.id)
            return capability.warning
        }
        val intent = alarmIntent(reminder.id, PendingIntent.FLAG_UPDATE_CURRENT)!!
        if (capability.exact) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.dueAt, intent)
            } catch (error: SecurityException) {
                android.util.Log.w("ReminderDelivery", "Exact-alarm access changed while scheduling", error)
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.dueAt, intent)
                return "Alert timing is approximate. Allow exact alarms for on-time reminders."
            }
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.dueAt, intent)
        }
        return capability.warning
    }

    override fun cancel(id: Long) {
        alarmIntent(id, PendingIntent.FLAG_NO_CREATE)?.let {
            alarms.cancel(it)
            it.cancel()
        }
        notifications.cancel(id.toString(), NOTIFICATION_ID)
    }

    override fun notify(reminder: Reminder): Boolean {
        if (!capability().notificationsEnabled) return false
        val openList = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .setAction(MainActivity.ACTION_SHOW_LIST)
                .setData("simpletodo://notification/${reminder.id}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle("Reminder")
            .setContentText(reminder.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.text))
            .setContentIntent(openList)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        notifications.notify(reminder.id.toString(), NOTIFICATION_ID, notification)
        return true
    }

    private fun alarmIntent(id: Long, flag: Int): PendingIntent? = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, AlarmReceiver::class.java)
            .setData("simpletodo://alarm/$id".toUri())
            .putExtra(EXTRA_ID, id),
        flag or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val CHANNEL = "reminders"
        const val EXTRA_ID = "reminder_id"
        private const val NOTIFICATION_ID = 1
    }
}
