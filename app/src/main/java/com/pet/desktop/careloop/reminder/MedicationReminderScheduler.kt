package com.pet.desktop.careloop.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar
import java.util.Locale

object MedicationReminderScheduler {
    const val ACTION_DAILY_REMINDER = "com.pet.desktop.careloop.MEDICATION_DAILY_REMINDER"
    const val ACTION_SNOOZE_REMINDER = "com.pet.desktop.careloop.MEDICATION_SNOOZE_REMINDER"
    const val ACTION_CONFIRM_MEDICINE = "com.pet.desktop.careloop.MEDICATION_CONFIRM"
    const val ACTION_SNOOZE_MEDICINE = "com.pet.desktop.careloop.MEDICATION_SNOOZE"

    const val NOTIFICATION_ID = 2100
    const val CHANNEL_ID = "careloop_medication_reminder"

    private const val REQUEST_DAILY = 21001
    private const val REQUEST_SNOOZE = 21002
    private const val SNOOZE_DELAY_MS = 10 * 60 * 1000L
    private const val PREFS_NAME = "careloop"
    private const val KEY_REMINDER_HOUR = "medication_reminder_hour"
    private const val KEY_REMINDER_MINUTE = "medication_reminder_minute"
    private const val DEFAULT_HOUR = 21
    private const val DEFAULT_MINUTE = 0

    fun scheduleDaily(context: Context, now: Long = System.currentTimeMillis()) {
        scheduleAt(
            context = context,
            triggerAtMillis = nextDailyReminderTime(context, now),
            action = ACTION_DAILY_REMINDER,
            requestCode = REQUEST_DAILY
        )
    }

    fun saveDailyReminderTime(context: Context, hour: Int, minute: Int) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_REMINDER_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_REMINDER_MINUTE, minute.coerceIn(0, 59))
            .apply()
        scheduleDaily(context)
    }

    fun reminderHour(context: Context): Int =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_REMINDER_HOUR, DEFAULT_HOUR)
            .coerceIn(0, 23)

    fun reminderMinute(context: Context): Int =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_REMINDER_MINUTE, DEFAULT_MINUTE)
            .coerceIn(0, 59)

    fun reminderTimeText(context: Context): String =
        "%02d:%02d".format(Locale.CHINA, reminderHour(context), reminderMinute(context))

    fun scheduleSnooze(context: Context, now: Long = System.currentTimeMillis()) {
        scheduleAt(
            context = context,
            triggerAtMillis = now + SNOOZE_DELAY_MS,
            action = ACTION_SNOOZE_REMINDER,
            requestCode = REQUEST_SNOOZE
        )
    }

    private fun scheduleAt(
        context: Context,
        triggerAtMillis: Long,
        action: String,
        requestCode: Int
    ) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val operation = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            Intent(appContext, MedicationReminderReceiver::class.java).apply { this.action = action },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }

    private fun nextDailyReminderTime(context: Context, now: Long): Long {
        val calendar = Calendar.getInstance(Locale.CHINA).apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, reminderHour(context))
            set(Calendar.MINUTE, reminderMinute(context))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
        }
        return calendar.timeInMillis
    }
}
