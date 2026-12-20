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
import com.example.data.local.RememberItem
import com.example.data.local.RememberItemsManager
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

    /**
     * Schedules a notification for a Remember/Remind item at its user-selected custom time ("HH:mm").
     */
    fun scheduleRememberItemNotification(
        item: RememberItem,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (!item.reminderEnabled || item.isDone) {
            cancelRememberItemNotification(item.id)
            return null
        }
        val triggerAtMillis = computeNextTriggerMillis(
            timeString = item.reminderTime,
            nowMillis = nowMillis
        ) ?: return null

        val requestCode = rememberItemRequestCode(item.id)
        val displayTime = RememberItemsManager.formatTimeDisplay(item.reminderTime)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_TITLE, "Remind Item: ${item.text}")
            putExtra(
                AlarmReceiver.EXTRA_MESSAGE,
                "Don't forget: ${item.text} (Notification set for $displayTime)"
            )
            putExtra(AlarmReceiver.EXTRA_ID, requestCode)
            putExtra(AlarmReceiver.EXTRA_REMEMBER_ITEM_ID, item.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmCompat(triggerAtMillis, pendingIntent)
        return triggerAtMillis
    }

    fun cancelRememberItemNotification(itemId: String) {
        val requestCode = rememberItemRequestCode(itemId)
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
        notificationManager.cancel(rememberTwoMinuteItemNotificationId(itemId))
    }

    /**
     * Enables the "Notify every 2 minutes" reminder loop on Remember Items so a notification
     * is pushed for every unchecked item that needs to be taken before leaving the house.
     */
    fun enableTwoMinuteRememberItemsReminder(nowMillis: Long = System.currentTimeMillis()) {
        RememberItemsManager.setTwoMinuteNotifyEnabled(context, true)
        val pendingItems = RememberItemsManager.getItems(context).filter { !it.isDone }
        if (pendingItems.isNotEmpty()) {
            scheduleNextTwoMinuteRememberTrigger(triggerAtMillis = nowMillis + TWO_MINUTES_MILLIS)
        }
    }

    fun scheduleNextTwoMinuteRememberTrigger(
        triggerAtMillis: Long = System.currentTimeMillis() + TWO_MINUTES_MILLIS
    ): Boolean {
        if (!RememberItemsManager.isTwoMinuteNotifyEnabled(context)) return false
        val pendingItems = RememberItemsManager.getItems(context).filter { !it.isDone }
        if (pendingItems.isEmpty()) return false

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_REMEMBER_TWO_MIN_LOOP, true)
            putExtra(AlarmReceiver.EXTRA_ID, REMEMBER_TWO_MIN_REQUEST_CODE)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REMEMBER_TWO_MIN_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return scheduleAlarmCompat(triggerAtMillis, pendingIntent)
    }

    fun cancelTwoMinuteRememberItemsReminder(clearToggleFlag: Boolean = true) {
        if (clearToggleFlag) {
            RememberItemsManager.setTwoMinuteNotifyEnabled(context, false)
        }
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REMEMBER_TWO_MIN_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        RememberItemsManager.getItems(context).forEach { item ->
            notificationManager.cancel(rememberTwoMinuteItemNotificationId(item.id))
        }
    }

    fun pushBeforeLeavingRememberNotifications(): Int {
        val pendingItems = RememberItemsManager.getItems(context).filter { !it.isDone }
        if (pendingItems.isEmpty()) return 0

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                AlarmReceiver.CHANNEL_ID,
                "Habit Life Routine Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily habit check-ins, 5-minute task reminders, and leave-home item alerts"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        pendingItems.forEach { item ->
            val notifyId = rememberTwoMinuteItemNotificationId(item.id)
            val contentIntent = PendingIntent.getActivity(
                context,
                notifyId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, AlarmReceiver.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Before Leaving: ${item.text}")
                .setContentText("Don't forget \"${item.text}\" before leaving the house (2-min reminder).")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText("Take \"${item.text}\" with you before leaving the house. Open Remember Items to mark it taken.")
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .build()
            notificationManager.notify(notifyId, notification)
        }
        return pendingItems.size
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
        const val TWO_MINUTES_MILLIS = 2 * 60 * 1000L
        private const val PREFS_FIVE_MIN = "habit_5min_reminders"
        private const val KEY_ACTIVE_5MIN_IDS = "active_5min_habit_ids"
        private const val KEY_TASK_TITLE_PREFIX = "task_title_"
        private const val FIVE_MIN_REQUEST_OFFSET = 50_000
        private const val REMEMBER_ITEM_REQUEST_OFFSET = 70_000
        private const val REMEMBER_TWO_MIN_ITEM_NOTIFY_OFFSET = 75_000
        private const val REMEMBER_TWO_MIN_REQUEST_CODE = 79_999
        private const val TIMER_ALARM_REQUEST_CODE = 88_001

        private fun fiveMinutePrefs(context: Context) =
            context.applicationContext.getSharedPreferences(PREFS_FIVE_MIN, Context.MODE_PRIVATE)

        fun fiveMinuteRequestCode(habitId: Long): Int =
            FIVE_MIN_REQUEST_OFFSET + (habitId.toInt() and 0x7FFF)

        fun rememberItemRequestCode(itemId: String): Int =
            REMEMBER_ITEM_REQUEST_OFFSET + (itemId.hashCode() and 0x7FFF)

        fun rememberTwoMinuteItemNotificationId(itemId: String): Int =
            REMEMBER_TWO_MIN_ITEM_NOTIFY_OFFSET + (itemId.hashCode() and 0x0FFF)

        fun computeNextTriggerMillis(
            timeString: String?,
            nowMillis: Long = System.currentTimeMillis()
        ): Long? {
            val (hour, minute) = RememberItemsManager.parseTimePair(timeString) ?: return null
            val calendar = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= nowMillis) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            return calendar.timeInMillis
        }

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
