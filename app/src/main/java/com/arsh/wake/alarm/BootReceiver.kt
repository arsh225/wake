package com.arsh.wake.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.arsh.wake.data.AlarmRepo

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in HANDLED) return
        val now = System.currentTimeMillis()
        val updated = AlarmRepo.all(context).map { alarm ->
            if (!alarm.enabled) return@map alarm
            if (alarm.days.isNotEmpty()) {
                val next = NextAlarm.next(alarm.hour, alarm.minute, alarm.days, now)
                AlarmScheduler.scheduleAt(context, alarm.id, next, snooze = false)
                alarm.copy(nextTriggerAt = next)
            } else {
                val stored = alarm.nextTriggerAt
                val next = when {
                    stored == null -> NextAlarm.next(alarm.hour, alarm.minute, alarm.days, now)
                    stored > now -> stored
                    now - stored <= GRACE_MS -> now + 2_000
                    else -> null
                }
                if (next == null) {
                    AlarmScheduler.cancel(context, alarm.id)
                    alarm.copy(enabled = false, nextTriggerAt = null)
                } else {
                    AlarmScheduler.scheduleAt(context, alarm.id, next, snooze = false)
                    alarm.copy(nextTriggerAt = next)
                }
            }
        }
        AlarmRepo.replaceAll(context, updated)
    }

    companion object {
        private const val GRACE_MS = 10 * 60 * 1000L
        private val HANDLED = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
