package com.arsh.wake.data

import android.content.Context
import android.text.format.DateFormat

object Prefs {
    private const val FILE = "wake_store"
    private const val KEY_24H = "use24h"
    private const val KEY_WEATHER = "weather_enabled"
    private const val KEY_DISMISSED = "dismissed_at"

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Follows the system setting until the user overrides it in-app. */
    fun use24h(context: Context): Boolean {
        val p = prefs(context)
        return if (p.contains(KEY_24H)) p.getBoolean(KEY_24H, true) else DateFormat.is24HourFormat(context)
    }

    fun setUse24h(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_24H, value).apply()

    fun weatherEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_WEATHER, false)

    fun setWeatherEnabled(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_WEATHER, value).apply()

    fun dismissedAt(context: Context): Long = prefs(context).getLong(KEY_DISMISSED, 0L)

    fun markDismissed(context: Context) =
        prefs(context).edit().putLong(KEY_DISMISSED, System.currentTimeMillis()).apply()
}
