package com.arsh.wake.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.arsh.wake.R
import com.arsh.wake.data.Alarm
import com.arsh.wake.data.AlarmRepo
import com.arsh.wake.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AlarmService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var rampJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopAlarm()
            ACTION_SNOOZE -> {
                val id = intent.getLongExtra(EXTRA_ID, -1L)
                if (id != -1L) {
                    AlarmScheduler.scheduleAt(this, id, System.currentTimeMillis() + SNOOZE_MS, snooze = true)
                }
                stopAlarm()
            }
            ACTION_START -> {
                val id = intent.getLongExtra(EXTRA_ID, -1L)
                if (id == -1L) stopSelf() else ring(id)
            }
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun ring(id: Long) {
        val alarm = AlarmRepo.find(this, id) ?: run {
            stopSelf()
            return
        }
        release()
        markFired(alarm)
        startForegroundCompat(buildNotification(alarm))
        acquireWakeLock()
        startSound()
        startVibration()
    }

    private fun markFired(alarm: Alarm) {
        if (alarm.days.isEmpty()) {
            AlarmRepo.upsert(this, alarm.copy(enabled = false, nextTriggerAt = null))
        } else {
            val next = NextAlarm.next(
                alarm.hour,
                alarm.minute,
                alarm.days,
                System.currentTimeMillis() + 60_000,
            )
            AlarmScheduler.scheduleAt(this, alarm.id, next, snooze = false)
            AlarmRepo.upsert(this, alarm.copy(nextTriggerAt = next))
        }
    }

    private fun buildNotification(alarm: Alarm): Notification {
        val open = PendingIntent.getActivity(
            this,
            (alarm.id xor 0x7A11).toInt(),
            Intent(this, AlarmActivity::class.java)
                .putExtra(AlarmScheduler.EXTRA_ID, alarm.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val snooze = PendingIntent.getService(
            this,
            (alarm.id xor 0x5A17).toInt(),
            Intent(this, AlarmService::class.java)
                .setAction(ACTION_SNOOZE)
                .putExtra(EXTRA_ID, alarm.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = buildString {
            append(alarm.timeText(Prefs.use24h(this@AlarmService)))
            if (alarm.label.isNotBlank()) append(" · ").append(alarm.label)
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(title)
            .setContentText("${alarm.mission.title} · ${alarm.difficulty.title} — tap to dismiss")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (alarm.snoozeEnabled) {
            builder.addAction(0, "Snooze 5 min", snooze)
        }
        return builder.build()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(CHANNEL_ID, "Ringing alarms", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Full-screen alarms that need a mission to stop"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    private fun acquireWakeLock() {
        val manager = getSystemService(PowerManager::class.java) ?: return
        wakeLock = manager
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "wake:ringing")
            .apply { acquire(15 * 60 * 1000L) }
    }

    private fun startSound() {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: return
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmService, uri)
                isLooping = true
                prepare()
                setVolume(0.25f, 0.25f)
                start()
            }
        }.getOrNull()
        rampJob = scope.launch {
            repeat(30) { step ->
                delay(1000)
                val volume = 0.25f + 0.75f * (step + 1) / 30f
                runCatching { player?.setVolume(volume, volume) }
            }
        }
    }

    private fun startVibration() {
        val device = if (Build.VERSION.SDK_INT >= 31) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        } ?: return
        device.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 500), 0))
        vibrator = device
    }

    private fun stopAlarm() {
        release()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun release() {
        rampJob?.cancel()
        rampJob = null
        runCatching { player?.stop() }
        player?.release()
        player = null
        vibrator?.cancel()
        vibrator = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    override fun onDestroy() {
        release()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.arsh.wake.action.START"
        const val ACTION_STOP = "com.arsh.wake.action.STOP"
        const val ACTION_SNOOZE = "com.arsh.wake.action.SNOOZE"
        const val EXTRA_ID = "alarm_id"
        const val CHANNEL_ID = "alarm_ringing"
        const val NOTIF_ID = 42
        const val SNOOZE_MS = 5 * 60 * 1000L

        fun startIntent(context: Context, id: Long): Intent =
            Intent(context, AlarmService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_ID, id)

        fun stop(context: Context) {
            context.startService(Intent(context, AlarmService::class.java).setAction(ACTION_STOP))
        }

        fun snooze(context: Context, id: Long) {
            context.startService(
                Intent(context, AlarmService::class.java)
                    .setAction(ACTION_SNOOZE)
                    .putExtra(EXTRA_ID, id)
            )
        }
    }
}
