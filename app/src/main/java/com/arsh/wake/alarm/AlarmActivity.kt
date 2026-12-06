package com.arsh.wake.alarm

import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.arsh.wake.data.Alarm
import com.arsh.wake.data.AlarmRepo
import com.arsh.wake.data.Prefs
import com.arsh.wake.data.WeatherRepo
import com.arsh.wake.ui.AlarmScreen
import com.arsh.wake.ui.theme.WakeTheme

class AlarmActivity : ComponentActivity() {

    private var currentAlarm by mutableStateOf<Alarm?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        getSystemService(KeyguardManager::class.java)?.requestDismissKeyguard(this, null)

        currentAlarm = load(intent)
        val use24h = Prefs.use24h(this)
        val weather = WeatherRepo.cached(this)
        setContent {
            WakeTheme {
                AlarmScreen(
                    alarm = currentAlarm,
                    use24h = use24h,
                    weather = weather,
                    onSolved = {
                        Prefs.markDismissed(this)
                        AlarmService.stop(this)
                        finishAndRemoveTask()
                    },
                    onSnooze = { id ->
                        AlarmService.snooze(this, id)
                        finishAndRemoveTask()
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentAlarm = load(intent)
    }

    private fun load(intent: Intent): Alarm? {
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, -1L)
        return if (id == -1L) null else AlarmRepo.find(this, id)
    }
}
