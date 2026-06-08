package com.pet.desktop.sensor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

class SystemStateMonitor(
    private val context: Context,
    private val onEvent: (SensorEvent, Long) -> Unit
) {
    private var scope: CoroutineScope? = null
    private var isScreenOn = true
    var onScreenStateChanged: ((Boolean) -> Unit)? = null

    private val greetedPeriods = mutableSetOf<SensorEvent.TimePeriod>()
    private var lastBatteryLow = false
    private var lastCharging = false

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val pct = (level * 100) / scale
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

            if (charging && !lastCharging) {
                onEvent(SensorEvent.BatteryCharging, 0)
            }
            lastCharging = charging

            if (pct <= 20 && !lastBatteryLow) {
                lastBatteryLow = true
                onEvent(SensorEvent.BatteryLow(pct), 10 * 60 * 1000)
            } else if (pct > 20) {
                lastBatteryLow = false
            }
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            isScreenOn = intent.action == Intent.ACTION_SCREEN_ON
            onScreenStateChanged?.invoke(isScreenOn)
        }
    }

    fun start(coroutineScope: CoroutineScope) {
        scope = coroutineScope

        context.registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        context.registerReceiver(screenReceiver, screenFilter)

        coroutineScope.launch { timeCheckLoop() }
    }

    fun stop() {
        try { context.unregisterReceiver(batteryReceiver) } catch (_: Exception) {}
        try { context.unregisterReceiver(screenReceiver) } catch (_: Exception) {}
    }

    fun checkIdle(lastInteractionTime: Long) {
        val idleMinutes = (System.currentTimeMillis() - lastInteractionTime) / 60_000
        if (idleMinutes >= 60) {
            onEvent(SensorEvent.LongIdle(idleMinutes.toInt()), 60 * 60 * 1000)
        }
    }

    private suspend fun timeCheckLoop() {
        val scope = scope ?: return
        while (scope.isActive) {
            delay(30 * 60 * 1000)
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val period = when (hour) {
                in 6..8 -> SensorEvent.TimePeriod.MORNING
                in 11..12 -> SensorEvent.TimePeriod.NOON
                in 22..23 -> SensorEvent.TimePeriod.EVENING
                in 0..4 -> SensorEvent.TimePeriod.LATE_NIGHT
                else -> null
            }

            if (period != null && period !in greetedPeriods) {
                greetedPeriods.add(period)
                onEvent(SensorEvent.TimeGreeting(period), 0)
            }

            // Reset greeted periods at 5am
            if (hour == 5) greetedPeriods.clear()
        }
    }
}
