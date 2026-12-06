package com.arsh.wake.data

enum class Mission(val title: String) { MATH("Math"), TYPE("Typing"), SHAKE("Shake") }

enum class Difficulty(val title: String) { EASY("Easy"), MEDIUM("Medium"), HARD("Hard") }

data class Alarm(
    val id: Long,
    val hour: Int,
    val minute: Int,
    val days: Set<Int> = emptySet(), // ISO: 1 = Monday, 7 = Sunday
    val label: String = "",
    val mission: Mission = Mission.MATH,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val enabled: Boolean = true,
    val snoozeEnabled: Boolean = true,
    val theme: Int = 0,
    val nextTriggerAt: Long? = null,
) {
    fun timeText(use24h: Boolean = true): String =
        if (use24h) clockText(true) else "${clockText(false)} $amPm"

    fun clockText(use24h: Boolean = true): String =
        if (use24h) "%02d:%02d".format(hour, minute) else "%d:%02d".format(hour12, minute)

    val hour12: Int get() = ((hour + 11) % 12) + 1
    val amPm: String get() = if (hour < 12) "AM" else "PM"

    fun repeatText(): String = when {
        days.isEmpty() -> "Once"
        days.size == 7 -> "Every day"
        days == WEEKDAYS -> "Weekdays"
        days == WEEKEND -> "Weekends"
        else -> days.sorted().joinToString(" ") { DAY_LABELS[it - 1] }
    }

    companion object {
        val DAY_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val WEEKDAYS = setOf(1, 2, 3, 4, 5)
        val WEEKEND = setOf(6, 7)
    }
}
