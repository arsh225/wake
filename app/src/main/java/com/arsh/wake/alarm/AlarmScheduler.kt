package com.arsh.wake.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.arsh.wake.MainActivity
import com.arsh.wake.data.Alarm

object AlarmScheduler {
    const val EXTRA_ID = "alarm_id"
    const val EXTRA_SNOOZE = "alarm_snooze"

    fun schedule(context: Context, alarm: Alarm) {
        val at = alarm.nextTriggerAt
            ?: NextAlarm.next(alarm.hour, alarm.minute, alarm.days, System.currentTimeMillis())
        scheduleAt(context, alarm.id, at, snooze = false)
    }

    fun scheduleAt(context: Context, alarmId: Long, triggerAt: Long, snooze: Boolean) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val operation = pending(context, alarmId, snooze)
        val showIntent = PendingIntent.getActivity(
            context,
            (alarmId xor 0x1234).toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            return
        }
        runCatching {
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), operation)
        }.onFailure {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
        }
    }

    fun cancel(context: Context, alarmId: Long) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.cancel(pending(context, alarmId, snooze = false))
        manager.cancel(pending(context, alarmId, snooze = true))
    }

    private fun pending(context: Context, alarmId: Long, snooze: Boolean): PendingIntent {
        var code = (alarmId xor (alarmId ushr 32)).toInt()
        if (snooze) code = code xor 0x5A5A5A5A
        val intent = Intent(context, AlarmReceiver::class.java)
            .putExtra(EXTRA_ID, alarmId)
            .putExtra(EXTRA_SNOOZE, snooze)
        return PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
