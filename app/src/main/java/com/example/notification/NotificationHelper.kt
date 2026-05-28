package com.example.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.receiver.ReminderReceiver
import com.example.receiver.WaterActionReceiver

object NotificationHelper {
    const val CHANNEL_REMINDERS_ID = "water_reminders_channel"
    const val CHANNEL_ONGOING_ID = "water_ongoing_progress"
    const val ONGOING_NOTIFICATION_ID = 1001
    const val REMINDER_NOTIFICATION_ID = 1002

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nameReminders = "Water Reminders"
            val descReminders = "Notifications prompting you to drink water"
            val importanceReminders = NotificationManager.IMPORTANCE_DEFAULT
            val channelReminders = NotificationChannel(CHANNEL_REMINDERS_ID, nameReminders, importanceReminders).apply {
                description = descReminders
            }

            val nameOngoing = "Ongoing Daily Progress"
            val descOngoing = "Persistent status bar card showing today's water intake progress"
            val importanceOngoing = NotificationManager.IMPORTANCE_LOW
            val channelOngoing = NotificationChannel(CHANNEL_ONGOING_ID, nameOngoing, importanceOngoing).apply {
                description = descOngoing
                setShowBadge(false)
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channelReminders)
            notificationManager.createNotificationChannel(channelOngoing)
        }
    }

    fun showOngoingWaterProgressNotification(context: Context, currentMl: Int, goalMl: Int) {
        createNotificationChannels(context)

        val percentage = if (goalMl > 0) (currentMl * 100 / goalMl).coerceAtMost(100) else 0

        // Intent to open Main Activity
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // "Add 250ml" Action Intent
        val quickAddIntent = Intent(context, WaterActionReceiver::class.java).apply {
            action = WaterActionReceiver.ACTION_QUICK_ADD_250
        }
        val quickAddPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            quickAddIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val text = "Drank $currentMl ml of $goalMl ml ($percentage%)"

        val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Water Progress Today 💧")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setProgress(goalMl, currentMl, false)
            .addAction(
                android.R.drawable.ic_input_add,
                "Log +250ml",
                quickAddPendingIntent
            )

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(ONGOING_NOTIFICATION_ID, builder.build())
    }

    fun cancelOngoingNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(ONGOING_NOTIFICATION_ID)
    }

    fun showReminderNotification(context: Context) {
        createNotificationChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val quickAddIntent = Intent(context, WaterActionReceiver::class.java).apply {
            action = WaterActionReceiver.ACTION_QUICK_ADD_250
        }
        val quickAddPendingIntent = PendingIntent.getBroadcast(
            context,
            2,
            quickAddIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Time for standard hydration! 💧")
            .setContentText("Keep your body feeling healthy and full of energy. Log a splash now!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .addAction(
                android.R.drawable.ic_input_add,
                "Drink Glass (+250ml)",
                quickAddPendingIntent
            )

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(REMINDER_NOTIFICATION_ID, builder.build())
    }

    fun scheduleRepeatingReminders(context: Context, intervalHours: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val intervalMs = intervalHours * 60 * 60 * 1000L
        val triggerAtMs = System.currentTimeMillis() + intervalMs

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAtMs,
            intervalMs,
            pendingIntent
        )
    }

    fun cancelRepeatingReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            100,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }
}
