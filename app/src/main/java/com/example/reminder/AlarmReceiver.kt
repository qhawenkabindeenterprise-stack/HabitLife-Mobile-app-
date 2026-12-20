package com.example.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.local.RememberItemsManager

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val manager = ReminderManager(context)
            ReminderManager.getFiveMinuteReminderIds(context).forEach { habitId ->
                val title = ReminderManager.getFiveMinuteTaskTitle(context, habitId) ?: "Task Check-In"
                manager.scheduleNextFiveMinuteTrigger(habitId, title)
            }
            RememberItemsManager.getItems(context).forEach { item ->
                if (item.reminderEnabled && !item.isDone && !item.reminderTime.isNullOrBlank()) {
                    manager.scheduleRememberItemNotification(item)
                }
            }
            if (RememberItemsManager.isTwoMinuteNotifyEnabled(context)) {
                manager.scheduleNextTwoMinuteRememberTrigger()
            }
            return
        }

        if (intent.getBooleanExtra(EXTRA_REMEMBER_TWO_MIN_LOOP, false)) {
            if (RememberItemsManager.isTwoMinuteNotifyEnabled(context)) {
                val manager = ReminderManager(context)
                val pushedCount = manager.pushBeforeLeavingRememberNotifications()
                if (pushedCount > 0) {
                    manager.scheduleNextTwoMinuteRememberTrigger()
                }
            }
            return
        }

        val rememberItemId = intent.getStringExtra(EXTRA_REMEMBER_ITEM_ID)
        if (!rememberItemId.isNullOrBlank()) {
            val item = RememberItemsManager.getItems(context).firstOrNull { it.id == rememberItemId }
            if (item == null || item.isDone || !item.reminderEnabled) {
                return
            }
        }

        val fiveMinHabitId = intent.getLongExtra(EXTRA_FIVE_MIN_HABIT_ID, -1L)
        if (fiveMinHabitId > 0L) {
            // Stop repeating automatically if task was completed or disabled
            if (!ReminderManager.isFiveMinuteReminderEnabled(context, fiveMinHabitId)) {
                return
            }
            val taskTitle = intent.getStringExtra(EXTRA_FIVE_MIN_TASK_TITLE)
                ?: ReminderManager.getFiveMinuteTaskTitle(context, fiveMinHabitId)
                ?: "Task Check-In"
            ReminderManager(context).scheduleNextFiveMinuteTrigger(fiveMinHabitId, taskTitle)
        }

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Habit Life Reminder"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Time to check in with your daily habits and stay on streak!"
        val notificationId = intent.getIntExtra(EXTRA_ID, 1001)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create Channel if Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Habit Life Routine Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily habit check-ins, 5-minute task reminders, and timer alarms"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Tap opens MainActivity
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notificationManager.notify(notificationId, notification)
    }

    companion object {
        const val CHANNEL_ID = "ascend_habit_reminders"
        const val EXTRA_TITLE = "extra_alarm_title"
        const val EXTRA_MESSAGE = "extra_alarm_message"
        const val EXTRA_ID = "extra_alarm_id"
        const val EXTRA_FIVE_MIN_HABIT_ID = "extra_five_min_habit_id"
        const val EXTRA_FIVE_MIN_TASK_TITLE = "extra_five_min_task_title"
        const val EXTRA_REMEMBER_ITEM_ID = "extra_remember_item_id"
        const val EXTRA_REMEMBER_TWO_MIN_LOOP = "extra_remember_two_min_loop"
    }
}
