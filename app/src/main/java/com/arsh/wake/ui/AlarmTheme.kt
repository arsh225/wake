package com.arsh.wake.ui

import androidx.compose.ui.graphics.Color
import com.arsh.wake.ui.theme.Amber

data class AlarmTheme(val name: String, val top: Color, val glow: Color)

/** Lock-screen backgrounds, one per alarm. */
val AlarmThemes = listOf(
    AlarmTheme("Dawn", Color(0xFF241706), Amber),
    AlarmTheme("Ember", Color(0xFF2A0E0A), Color(0xFFFF6B4A)),
    AlarmTheme("Midnight", Color(0xFF0A1026), Color(0xFF5B8CFF)),
    AlarmTheme("Forest", Color(0xFF071A12), Color(0xFF4ADE80)),
    AlarmTheme("Mono", Color(0xFF141414), Color(0xFFB8B8B8)),
)

fun alarmTheme(index: Int): AlarmTheme = AlarmThemes[index.coerceIn(0, AlarmThemes.lastIndex)]
