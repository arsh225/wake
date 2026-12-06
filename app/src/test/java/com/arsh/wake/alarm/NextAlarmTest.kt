package com.arsh.wake.alarm

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class NextAlarmTest {

    private val zone = ZoneId.of("Europe/London")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun `one shot later today stays today`() {
        val next = NextAlarm.next(7, 30, emptySet(), at(2026, 3, 2, 6, 0), zone)
        assertEquals(at(2026, 3, 2, 7, 30), next)
    }

    @Test
    fun `one shot already passed moves to tomorrow`() {
        val next = NextAlarm.next(7, 30, emptySet(), at(2026, 3, 2, 8, 0), zone)
        assertEquals(at(2026, 3, 3, 7, 30), next)
    }

    @Test
    fun `exact match is strictly after`() {
        val next = NextAlarm.next(7, 30, emptySet(), at(2026, 3, 2, 7, 30), zone)
        assertEquals(at(2026, 3, 3, 7, 30), next)
    }

    @Test
    fun `weekday alarm on friday evening rolls to monday`() {
        val next = NextAlarm.next(7, 0, setOf(1, 2, 3, 4, 5), at(2026, 3, 6, 8, 0), zone)
        assertEquals(at(2026, 3, 9, 7, 0), next)
    }

    @Test
    fun `weekend alarm on friday rolls to saturday`() {
        val next = NextAlarm.next(9, 0, setOf(6, 7), at(2026, 3, 6, 8, 0), zone)
        assertEquals(at(2026, 3, 7, 9, 0), next)
    }

    @Test
    fun `single weekday already passed rolls a week`() {
        val next = NextAlarm.next(7, 0, setOf(1), at(2026, 3, 2, 8, 0), zone)
        assertEquals(at(2026, 3, 9, 7, 0), next)
    }

    @Test
    fun `single weekday still ahead stays today`() {
        val next = NextAlarm.next(7, 0, setOf(1), at(2026, 3, 2, 6, 0), zone)
        assertEquals(at(2026, 3, 2, 7, 0), next)
    }
}
