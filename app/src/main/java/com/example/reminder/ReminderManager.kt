package com.example.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import java.util.Calendar
import java.util.Locale

data class ScheduledAlarmOutcome(
    val systemClockAppLaunched: Boolean,
    val exactAlarmScheduled: Boolean,
    val formattedTime: String,
    val statusMessage: String
)

class ReminderManager(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleHabitAlarm(
        habitId: Long,
        title: String,
        timeString: String // "HH:mm"
    ) {
        val parts = timeString.split(":")
        if (parts.size != 2) return
        val hour = parts[0].toIntOrNull() ?: 9
        val minute = parts[1].toIntOrNull() ?: 0

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_TITLE, "Habit Life: $title")
            putExtra(AlarmReceiver.EXTRA_MESSAGE, "Time for your daily commitment: $title. Keep your streak alive!")
            putExtra(AlarmReceiver.EXTRA_ID, habitId.toInt())
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            habitId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleAlarmCompat(calendar.timeInMillis, pendingIntent)
    }

    fun cancelHabitAlarm(habitId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            habitId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        cancelFiveMinuteTaskReminder(habitId)
    }

    /**
     * Enables a repeating 5-minute reminder for the specified task until it is logged done.
     */
    fun enableFiveMinuteTaskReminder(
        habitId: Long,
        title: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val prefs = fiveMinutePrefs(context)
        val ids = getFiveMinuteReminderIds(context).toMutableSet()
        ids.add(habitId)
        prefs.edit()
            .putStringSet(KEY_ACTIVE_5MIN_IDS, ids.map { it.toString() }.toSet())
            .putString("$KEY_TASK_TITLE_PREFIX$habitId", title)
            .apply()

        scheduleNextFiveMinuteTrigger(
            habitId = habitId,
            title = title,
            triggerAtMillis = nowMillis + FIVE_MINUTES_MILLIS
        )
    }

    fun scheduleNextFiveMinuteTrigger(
        habitId: Long,
        title: String,
        triggerAtMillis: Long = System.currentTimeMillis() + FIVE_MINUTES_MILLIS
    ) {
        val requestCode = fiveMinuteRequestCode(habitId)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_TITLE, "Task Reminder (5m): $title")
            putExtra(
                AlarmReceiver.EXTRA_MESSAGE,
                "\"$title\" is not logged done yet. Reminding you every 5 minutes until completed."
            )
            putExtra(AlarmReceiver.EXTRA_ID, requestCode)
            putExtra(AlarmReceiver.EXTRA_FIVE_MIN_HABIT_ID, habitId)
            putExtra(AlarmReceiver.EXTRA_FIVE_MIN_TASK_TITLE, title)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmCompat(triggerAtMillis, pendingIntent)
    }

    fun cancelFiveMinuteTaskReminder(habitId: Long) {
        val prefs = fiveMinutePrefs(context)
        val ids = getFiveMinuteReminderIds(context).toMutableSet()
        ids.remove(habitId)
        prefs.edit()
            .putStringSet(KEY_ACTIVE_5MIN_IDS, ids.map { it.toString() }.toSet())
            .remove("$KEY_TASK_TITLE_PREFIX$habitId")
            .apply()

        val requestCode = fiveMinuteRequestCode(habitId)
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(requestCode)
    }

    fun toggleFiveMinuteTaskReminder(habitId: Long, title: String): Boolean {
        return if (isFiveMinuteReminderEnabled(context, habitId)) {
            cancelFiveMinuteTaskReminder(habitId)
            false
        } else {
            enableFiveMinuteTaskReminder(habitId, title)
            true
        }
    }

    /**
     * Schedules an alarm using Android's AlarmClock API (ACTION_SET_ALARM) plus
     * an exact AlarmManager backup trigger so it works even on minimal emulator images.
     */
    fun scheduleTimerClockAlarm(
        hour24: Int,
        minute: Int,
        message: String
    ): ScheduledAlarmOutcome {
        val safeHour = hour24.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val cleanMessage = message.trim().ifBlank { "Habit Life Timer Alarm" }
        val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", safeHour, safeMinute)

        // Schedule in-app exact alarm backup via AlarmManager
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val alarmIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_TITLE, "Alarm ($formattedTime)")
            putExtra(AlarmReceiver.EXTRA_MESSAGE, cleanMessage)
            putExtra(AlarmReceiver.EXTRA_ID, TIMER_ALARM_REQUEST_CODE)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            TIMER_ALARM_REQUEST_CODE,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val exactScheduled = scheduleAlarmCompat(calendar.timeInMillis, pendingIntent)

        // Invoke Android AlarmClock API
        val clockIntent = buildSetAlarmIntent(safeHour, safeMinute, cleanMessage)
        val launchedClockApp = try {
            if (clockIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(clockIntent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }

        val status = if (launchedClockApp) {
            "Alarm set for $formattedTime via Android Alarm API"
        } else if (exactScheduled) {
            "Exact device alarm scheduled for $formattedTime ($cleanMessage)"
        } else {
            "Alarm scheduled for $formattedTime"
        }

        return ScheduledAlarmOutcome(
            systemClockAppLaunched = launchedClockApp,
            exactAlarmScheduled = exactScheduled,
            formattedTime = formattedTime,
            statusMessage = status
        )
    }

    private fun scheduleAlarmCompat(triggerAtMillis: Long, pendingIntent: PendingIntent): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
            true
        } catch (_: SecurityException) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun triggerTestNotification(
        title: String = "Habit Life Alert",
        message: String = "Your discipline check-in is ready! 1 streak point waiting."
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                AlarmReceiver.CHANNEL_ID,
                "Habit & Routine Alarms",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            9999,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, AlarmReceiver.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(9999, notification)
    }

    companion object {
        const val FIVE_MINUTES_MILLIS = 5 * 60 * 1000L
        private const val PREFS_FIVE_MIN = "habit_5min_reminders"
        private const val KEY_ACTIVE_5MIN_IDS = "active_5min_habit_ids"
        private const val KEY_TASK_TITLE_PREFIX = "task_title_"
        private const val FIVE_MIN_REQUEST_OFFSET = 50_000
        private const val TIMER_ALARM_REQUEST_CODE = 88_001

        private fun fiveMinutePrefs(context: Context) =
            context.applicationContext.getSharedPreferences(PREFS_FIVE_MIN, Context.MODE_PRIVATE)

        fun fiveMinuteRequestCode(habitId: Long): Int =
            FIVE_MIN_REQUEST_OFFSET + (habitId.toInt() and 0x7FFF)

        fun getFiveMinuteReminderIds(context: Context): Set<Long> {
            val raw = fiveMinutePrefs(context).getStringSet(KEY_ACTIVE_5MIN_IDS, emptySet()) ?: emptySet()
            return raw.mapNotNull { it.toLongOrNull() }.toSet()
        }

        fun isFiveMinuteReminderEnabled(context: Context, habitId: Long): Boolean {
            return habitId in getFiveMinuteReminderIds(context)
        }

        fun getFiveMinuteTaskTitle(context: Context, habitId: Long): String? {
            return fiveMinutePrefs(context).getString("$KEY_TASK_TITLE_PREFIX$habitId", null)
        }

        fun buildSetAlarmIntent(hour24: Int, minute: Int, message: String): Intent {
            return Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour24.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, message.trim().ifBlank { "Habit Life Timer Alarm" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
