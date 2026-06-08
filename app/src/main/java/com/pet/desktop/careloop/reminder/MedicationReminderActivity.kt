package com.pet.desktop.careloop.reminder

import android.app.Activity
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.pet.desktop.R

class MedicationReminderActivity : Activity() {
    private var ringtone: Ringtone? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        playReminderSound()
        setContentView(buildContentView())
    }

    override fun onDestroy() {
        stopReminderSound()
        super.onDestroy()
    }

    private fun buildContentView(): LinearLayout {
        val density = resources.displayMetrics.density
        val rootPadding = (22 * density).toInt()
        val cardPadding = (20 * density).toInt()
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(rootPadding, rootPadding, rootPadding, rootPadding)
            setBackgroundColor(ContextCompat.getColor(context, R.color.care_bg))

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(cardPadding, cardPadding, cardPadding, cardPadding)
                setBackgroundResource(R.drawable.card_bg)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )

                addView(TextView(context).apply {
                    text = "用药确认"
                    textSize = 24f
                    setTextColor(ContextCompat.getColor(context, R.color.care_text))
                    gravity = Gravity.CENTER_HORIZONTAL
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                })

                addView(TextView(context).apply {
                    text = "到用药确认时间了，请按平时安排确认一下。"
                    textSize = 17f
                    setTextColor(ContextCompat.getColor(context, R.color.care_text))
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(0, (14 * density).toInt(), 0, 0)
                })

                addView(TextView(context).apply {
                    text = "如果已经吃过，点“已经吃药”；想晚一点，我10分钟后再提醒您。"
                    textSize = 14f
                    setTextColor(ContextCompat.getColor(context, R.color.care_text_muted))
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(0, (8 * density).toInt(), 0, (16 * density).toInt())
                })

                addView(Button(context).apply {
                    text = "已经吃药"
                    textSize = 17f
                    isAllCaps = false
                    setTextColor(ContextCompat.getColor(context, R.color.white))
                    setBackgroundResource(R.drawable.button_primary_bg)
                    backgroundTintList = android.content.res.ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.care_primary)
                    )
                    setOnClickListener { confirmMedicine() }
                }, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (54 * density).toInt()
                ))

                addView(Button(context).apply {
                    text = "稍后提醒"
                    textSize = 16f
                    isAllCaps = false
                    setTextColor(ContextCompat.getColor(context, R.color.care_text))
                    setBackgroundResource(R.drawable.button_secondary_bg)
                    backgroundTintList = android.content.res.ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.care_card)
                    )
                    setOnClickListener { snoozeReminder() }
                }, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (52 * density).toInt()
                ).apply {
                    topMargin = (10 * density).toInt()
                })
            })
        }
    }

    private fun confirmMedicine() {
        CareLoopHabitStore.markMedicineConfirmed(this, source = "popup_confirm")
        MedicationReminderReceiver.cancelNotification(this)
        MedicationReminderScheduler.scheduleDaily(this)
        Toast.makeText(this, "已记录：用药确认 1/1次", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun snoozeReminder() {
        MedicationReminderReceiver.cancelNotification(this)
        MedicationReminderScheduler.scheduleSnooze(this)
        Toast.makeText(this, "好，10分钟后再提醒您。", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun playReminderSound() {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return
        ringtone = RingtoneManager.getRingtone(applicationContext, uri)?.apply { play() }
    }

    private fun stopReminderSound() {
        runCatching { ringtone?.stop() }
        ringtone = null
    }
}
