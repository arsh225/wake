package com.arsh.wake.alarm

import java.time.Instant
import java.time.ZoneId

object NextAlarm {
    /**
     * First occurrence of [hour]:[minute] on one of [days] strictly after [after].
     * Empty [days] means a one-shot alarm: the next matching clock time.
     */
    fun next(
        hour: Int,
        minute: Int,
        days: Set<Int>,
        after: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val base = Instant.ofEpochMilli(after).atZone(zone)
        for (offset in 0..7) {
            val date = base.toLocalDate().plusDays(offset.toLong())
            if (days.isNotEmpty() && date.dayOfWeek.value !in days) continue
            val candidate = date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
            if (candidate > after) return candidate
        }
        return base.plusDays(7).withHour(hour).withMinute(minute).toInstant().toEpochMilli()
    }
}
