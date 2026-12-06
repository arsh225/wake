package com.arsh.wake.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmTimeTest {
    private fun alarm(hour: Int, minute: Int) = Alarm(id = 1, hour = hour, minute = minute)

    @Test
    fun midnightIs12Am() {
        assertEquals("12:05 AM", alarm(0, 5).timeText(use24h = false))
    }

    @Test
    fun afternoonIs12Hour() {
        assertEquals("1:07 PM", alarm(13, 7).timeText(use24h = false))
    }

    @Test
    fun noonIs12Pm() {
        assertEquals("12:00 PM", alarm(12, 0).timeText(use24h = false))
    }

    @Test
    fun twentyFourHourIsPadded() {
        assertEquals("00:05", alarm(0, 5).timeText(use24h = true))
    }
}
