package com.pet.desktop

import android.app.Application
import com.pet.desktop.careloop.reminder.MedicationReminderScheduler
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PetApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MedicationReminderScheduler.scheduleDaily(this)
    }
}
