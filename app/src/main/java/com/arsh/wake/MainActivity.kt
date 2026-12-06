package com.arsh.wake

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.arsh.wake.alarm.AlarmScheduler
import com.arsh.wake.alarm.NextAlarm
import com.arsh.wake.data.Alarm
import com.arsh.wake.data.AlarmRepo
import com.arsh.wake.data.Prefs
import com.arsh.wake.data.Weather
import com.arsh.wake.data.WeatherRepo
import com.arsh.wake.ui.AlarmEditor
import com.arsh.wake.ui.HomeScreen
import com.arsh.wake.ui.theme.WakeTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var alarms by mutableStateOf<List<Alarm>>(emptyList())
    private var use24h by mutableStateOf(true)
    private var weather by mutableStateOf<Weather?>(null)
    private var weatherEnabled by mutableStateOf(false)
    private var notificationsAllowed by mutableStateOf(true)
    private var exactAllowed by mutableStateOf(true)
    private var fullScreenAllowed by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refresh()
        setContent {
            WakeTheme {
                WakeApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        maybeRefreshWeather()
    }

    private fun refresh() {
        alarms = AlarmRepo.all(this).sortedWith(compareBy({ it.hour }, { it.minute }))
        use24h = Prefs.use24h(this)
        weatherEnabled = Prefs.weatherEnabled(this)
        weather = WeatherRepo.cached(this)
        notificationsAllowed = Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        exactAllowed = Build.VERSION.SDK_INT < 31 ||
            getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
        fullScreenAllowed = Build.VERSION.SDK_INT < 34 ||
            getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() == true
    }

    private fun maybeRefreshWeather() {
        if (!weatherEnabled || !WeatherRepo.hasPermission(this)) return
        val cached = weather
        val stale = cached == null ||
            cached.at < Prefs.dismissedAt(this) ||
            System.currentTimeMillis() - cached.at > 15 * 60_000
        if (!stale) return
        lifecycleScope.launch {
            WeatherRepo.refresh(this@MainActivity)?.let { weather = it }
        }
    }

    private fun enableWeather() {
        Prefs.setWeatherEnabled(this, true)
        weatherEnabled = true
        lifecycleScope.launch {
            WeatherRepo.refresh(this@MainActivity)?.let { weather = it }
        }
    }

    private fun toggleWeather() {
        if (weatherEnabled) {
            Prefs.setWeatherEnabled(this, false)
            weatherEnabled = false
            weather = null
        } else if (WeatherRepo.hasPermission(this)) {
            enableWeather()
        }
    }

    private fun save(alarm: Alarm) {
        if (alarm.enabled) {
            val next = NextAlarm.next(alarm.hour, alarm.minute, alarm.days, System.currentTimeMillis())
            AlarmScheduler.scheduleAt(this, alarm.id, next, snooze = false)
            AlarmRepo.upsert(this, alarm.copy(nextTriggerAt = next))
        } else {
            AlarmScheduler.cancel(this, alarm.id)
            AlarmRepo.upsert(this, alarm.copy(nextTriggerAt = null))
        }
        refresh()
    }

    private fun delete(alarm: Alarm) {
        AlarmScheduler.cancel(this, alarm.id)
        AlarmRepo.delete(this, alarm.id)
        refresh()
    }

    @Composable
    private fun WakeApp() {
        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
        var editorOpen by remember { mutableStateOf(false) }
        var editing by remember { mutableStateOf<Alarm?>(null) }

        val settingsLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { refresh() }
        val notificationsLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { refresh() }
        val locationLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { result ->
            if (result[Manifest.permission.ACCESS_COARSE_LOCATION] == true) enableWeather() else refresh()
        }

        fun openSettings(action: String) {
            val uri = Uri.parse("package:$packageName")
            runCatching { settingsLauncher.launch(Intent(action, uri)) }
                .onFailure {
                    settingsLauncher.launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
                }
        }

        LaunchedEffect(Unit) {
            if (Build.VERSION.SDK_INT >= 33 && !notificationsAllowed) {
                notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        LaunchedEffect(Unit) {
            while (true) {
                now = System.currentTimeMillis()
                delay(1000)
            }
        }

        HomeScreen(
            alarms = alarms,
            now = now,
            use24h = use24h,
            weather = weather,
            weatherEnabled = weatherEnabled,
            notificationsAllowed = notificationsAllowed,
            exactAlarmAllowed = exactAllowed,
            fullScreenAllowed = fullScreenAllowed,
            onToggle24h = { enabled ->
                Prefs.setUse24h(this, enabled)
                use24h = enabled
            },
            onToggleWeather = {
                if (!weatherEnabled && !WeatherRepo.hasPermission(this)) {
                    locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION))
                } else {
                    toggleWeather()
                }
            },
            onEnableNotifications = {
                if (Build.VERSION.SDK_INT >= 33) {
                    notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                }
            },
            onEnableExactAlarm = {
                if (Build.VERSION.SDK_INT >= 31) {
                    openSettings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                } else {
                    openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                }
            },
            onEnableFullScreen = {
                if (Build.VERSION.SDK_INT >= 34) {
                    openSettings(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                } else {
                    openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                }
            },
            onToggle = { alarm -> save(alarm.copy(enabled = !alarm.enabled)) },
            onEdit = {
                editing = it
                editorOpen = true
            },
            onNew = {
                editing = null
                editorOpen = true
            },
        )

        if (editorOpen) {
            AlarmEditor(
                initial = editing,
                use24h = use24h,
                onDismiss = { editorOpen = false },
                onSave = {
                    save(it)
                    editorOpen = false
                },
                onDelete = {
                    delete(it)
                    editorOpen = false
                },
            )
        }
    }
}
