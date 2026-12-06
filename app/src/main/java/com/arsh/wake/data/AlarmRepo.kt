package com.arsh.wake.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object AlarmRepo {
    private const val PREFS = "wake_store"
    private const val KEY = "alarms_v1"
    private val lock = Any()

    fun all(context: Context): List<Alarm> = synchronized(lock) { read(context) }

    fun find(context: Context, id: Long): Alarm? = all(context).firstOrNull { it.id == id }

    fun upsert(context: Context, alarm: Alarm): List<Alarm> = synchronized(lock) {
        val list = read(context).toMutableList()
        val index = list.indexOfFirst { it.id == alarm.id }
        if (index >= 0) list[index] = alarm else list.add(alarm)
        write(context, list)
        list
    }

    fun delete(context: Context, id: Long): List<Alarm> = synchronized(lock) {
        val list = read(context).filterNot { it.id == id }
        write(context, list)
        list
    }

    fun replaceAll(context: Context, alarms: List<Alarm>): Unit = synchronized(lock) {
        write(context, alarms)
    }

    private fun read(context: Context): List<Alarm> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    add(
                        Alarm(
                            id = o.getLong("id"),
                            hour = o.getInt("hour"),
                            minute = o.getInt("minute"),
                            days = o.optJSONArray("days")?.let { days ->
                                buildSet { for (j in 0 until days.length()) add(days.getInt(j)) }
                            } ?: emptySet(),
                            label = o.optString("label", ""),
                            mission = runCatching { Mission.valueOf(o.optString("mission", "MATH")) }
                                .getOrDefault(Mission.MATH),
                            difficulty = runCatching { Difficulty.valueOf(o.optString("difficulty", "MEDIUM")) }
                                .getOrDefault(Difficulty.MEDIUM),
                            enabled = o.optBoolean("enabled", true),
                            snoozeEnabled = o.optBoolean("snoozeEnabled", true),
                            theme = o.optInt("theme", 0),
                            nextTriggerAt = if (o.has("nextTriggerAt") && !o.isNull("nextTriggerAt")) {
                                o.getLong("nextTriggerAt")
                            } else {
                                null
                            },
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun write(context: Context, alarms: List<Alarm>) {
        val array = JSONArray()
        alarms.forEach { alarm ->
            array.put(JSONObject().apply {
                put("id", alarm.id)
                put("hour", alarm.hour)
                put("minute", alarm.minute)
                put("days", JSONArray(alarm.days.sorted()))
                put("label", alarm.label)
                put("mission", alarm.mission.name)
                put("difficulty", alarm.difficulty.name)
                put("enabled", alarm.enabled)
                put("snoozeEnabled", alarm.snoozeEnabled)
                put("theme", alarm.theme)
                put("nextTriggerAt", alarm.nextTriggerAt ?: JSONObject.NULL)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, array.toString())
            .apply()
    }
}
