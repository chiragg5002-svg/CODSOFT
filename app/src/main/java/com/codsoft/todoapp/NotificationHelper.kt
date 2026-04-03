package com.codsoft.todoapp

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object NotificationHelper {

    fun scheduleNotification(
        context: Context,
        taskId: Int,
        taskTitle: String,
        date: String,
        time: String
    ) {
        try {
            // Parse date and time
            val dateParts = date.split("/")
            val timeParts = time.split(":")
            val amPm = time.takeLast(2)

            if (dateParts.size < 3 || timeParts.size < 2) return

            val day = dateParts[0].trim().toInt()
            val month = dateParts[1].trim().toInt() - 1
            val year = dateParts[2].trim().toInt()

            var hour = timeParts[0].trim().toInt()
            val minutePart = timeParts[1].trim()
            val minute = minutePart.replace("AM", "").replace("PM", "").trim().toInt()

            if (amPm.contains("PM") && hour != 12) hour += 12
            if (amPm.contains("AM") && hour == 12) hour = 0

            val calendar = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.MONTH, month)
                set(Calendar.YEAR, year)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
            }

            // Don't schedule if time has passed
            if (calendar.timeInMillis <= System.currentTimeMillis()) return

            val intent = Intent(context, NotificationReceiver::class.java).apply {
                putExtra("task_title", taskTitle)
                putExtra("task_id", taskId)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context, taskId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE)
                    as AlarmManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelNotification(context: Context, taskId: Int) {
        val intent = Intent(context, NotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, taskId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE)
                as AlarmManager
        alarmManager.cancel(pendingIntent)
    }
}