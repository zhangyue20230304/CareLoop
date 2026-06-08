package com.pet.desktop.careloop.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.pet.desktop.R

class MedicationReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED -> MedicationReminderScheduler.scheduleDaily(context)
            MedicationReminderScheduler.ACTION_CONFIRM_MEDICINE -> {
                CareLoopHabitStore.markMedicineConfirmed(context, source = "notification_confirm")
                cancelNotification(context)
                MedicationReminderScheduler.scheduleDaily(context)
            }
            MedicationReminderScheduler.ACTION_SNOOZE_MEDICINE -> {
                cancelNotification(context)
                MedicationReminderScheduler.scheduleSnooze(context)
            }
            MedicationReminderScheduler.ACTION_DAILY_REMINDER -> {
                MedicationReminderScheduler.scheduleDaily(context)
                showReminderIfNeeded(context)
            }
            MedicationReminderScheduler.ACTION_SNOOZE_REMINDER -> showReminderIfNeeded(context)
            else -> MedicationReminderScheduler.scheduleDaily(context)
        }
    }

    private fun showReminderIfNeeded(context: Context) {
        if (CareLoopHabitStore.isMedicineConfirmedToday(context)) return
        showNotification(context)
        runCatching {
            context.startActivity(
                Intent(context, MedicationReminderActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
            )
        }
    }

    private fun showNotification(context: Context) {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(manager)

        val popupIntent = PendingIntent.getActivity(
            appContext,
            21003,
            Intent(appContext, MedicationReminderActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val confirmIntent = PendingIntent.getBroadcast(
            appContext,
            21004,
            Intent(appContext, MedicationReminderReceiver::class.java).apply {
                action = MedicationReminderScheduler.ACTION_CONFIRM_MEDICINE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozeIntent = PendingIntent.getBroadcast(
            appContext,
            21005,
            Intent(appContext, MedicationReminderReceiver::class.java).apply {
                action = MedicationReminderScheduler.ACTION_SNOOZE_MEDICINE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(appContext, MedicationReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.pet_placeholder)
            .setContentTitle("用药确认")
            .setContentText("到用药确认时间了，请按平时安排确认一下。")
            .setStyle(NotificationCompat.BigTextStyle().bigText("到用药确认时间了，请按平时安排确认一下。如果已经吃过，点“已经吃药”；想晚一点，我10分钟后再提醒您。"))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setSound(soundUri)
            .setContentIntent(popupIntent)
            .setFullScreenIntent(popupIntent, true)
            .setAutoCancel(false)
            .addAction(android.R.drawable.checkbox_on_background, "已经吃药", confirmIntent)
            .addAction(android.R.drawable.ic_popup_sync, "稍后提醒", snoozeIntent)
            .build()
        manager.notify(MedicationReminderScheduler.NOTIFICATION_ID, notification)
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val channel = NotificationChannel(
            MedicationReminderScheduler.CHANNEL_ID,
            "用药确认提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "每天按设置时间提醒确认用药"
            setSound(
                soundUri,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        fun cancelNotification(context: Context) {
            val manager = context.applicationContext
                .getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(MedicationReminderScheduler.NOTIFICATION_ID)
        }
    }
}
