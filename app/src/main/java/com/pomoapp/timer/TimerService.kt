package com.pomoapp.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.preference.PreferenceManager

class TimerService : Service() {
    private var countDownTimer: CountDownTimer? = null
    private var isRunning = false
    private var isPaused = false
    private var isWorkSession = true
    private var remainingTimeMs: Long = 0
    private var totalTimeMs: Long = 0

    private lateinit var notificationManager: NotificationManager
    private lateinit var audioManager: AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTimer()
            ACTION_PAUSE -> pauseTimer()
            ACTION_RESUME -> resumeTimer()
            ACTION_RESET -> resetTimer()
            ACTION_SKIP -> skipSession()
            ACTION_GET_STATE -> broadcastCurrentState()
            ACTION_START_NEXT -> startNextSession()
        }
        return START_STICKY
    }

    private fun startTimer() {
        if (isRunning && !isPaused) return

        if (!isPaused) {
            // Starting fresh timer
            val prefs = PreferenceManager.getDefaultSharedPreferences(this)
            val workMinutes = prefs.getString("work_duration", "25")?.toIntOrNull() ?: 25
            val breakMinutes = prefs.getString("break_duration", "5")?.toIntOrNull() ?: 5

            totalTimeMs = if (isWorkSession) {
                workMinutes * 60 * 1000L
            } else {
                breakMinutes * 60 * 1000L
            }
            remainingTimeMs = totalTimeMs
        }

        isRunning = true
        isPaused = false

        countDownTimer = object : CountDownTimer(remainingTimeMs, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                remainingTimeMs = millisUntilFinished
                broadcastTimerUpdate()
                updateNotification()
            }

            override fun onFinish() {
                onTimerComplete()
            }
        }.start()

        startForeground(NOTIFICATION_ID, createTimerNotification())
    }

    private fun pauseTimer() {
        isPaused = true
        isRunning = false
        countDownTimer?.cancel()
        updateNotification()
        broadcastTimerUpdate()
    }

    private fun resumeTimer() {
        if (isPaused) {
            startTimer()
        }
    }

    private fun resetTimer() {
        countDownTimer?.cancel()
        isRunning = false
        isPaused = false

        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val workMinutes = prefs.getString("work_duration", "25")?.toIntOrNull() ?: 25

        totalTimeMs = workMinutes * 60 * 1000L
        remainingTimeMs = totalTimeMs
        isWorkSession = true

        broadcastTimerUpdate()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun skipSession() {
        countDownTimer?.cancel()
        isWorkSession = !isWorkSession
        isPaused = false
        startTimer()
    }

    private fun startNextSession() {
        // Switch session type
        isWorkSession = !isWorkSession
        isPaused = false

        // Start the new session
        startTimer()
    }

    private fun onTimerComplete() {
        isRunning = false
        releaseAudioFocus()

        // Show alarm activity
        showAlarmActivity()

        // Show alarm notification
        showAlarmNotification()

        // Broadcast finish
        val intent = Intent(ACTION_TIMER_FINISHED)
        sendBroadcast(intent)

        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun showAlarmActivity() {
        val intent = Intent(this, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_IS_WORK, isWorkSession)
        }
        startActivity(intent)
    }

    private fun showAlarmNotification() {
        // Request audio focus to duck media
        requestAudioFocus()

        val message = if (isWorkSession) {
            getString(R.string.work_session_complete)
        } else {
            getString(R.string.break_session_complete)
        }

        val nextMessage = if (isWorkSession) {
            getString(R.string.time_to_break)
        } else {
            getString(R.string.time_to_work)
        }

        // Create intent for starting next session
        val startNextIntent = Intent(this, TimerReceiver::class.java).apply {
            action = ACTION_START_NEXT
        }
        val startNextPendingIntent = PendingIntent.getBroadcast(
            this,
            0,
            startNextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, ALARM_CHANNEL_ID)
            .setContentTitle(message)
            .setContentText(nextMessage)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVibrate(longArrayOf(0, 500, 200, 500, 200, 500))
            .addAction(
                android.R.drawable.ic_media_play,
                getString(R.string.start_next_session),
                startNextPendingIntent
            )
            .build()

        notificationManager.notify(ALARM_NOTIFICATION_ID, notification)
    }

    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(audioAttributes)
                .setAcceptsDelayedFocusGain(false)
                .setWillPauseWhenDucked(false)
                .build()

            audioManager.requestAudioFocus(audioFocusRequest!!)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_ALARM,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
    }

    private fun releaseAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let {
                audioManager.abandonAudioFocusRequest(it)
            }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }

    private fun createTimerNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val sessionType = if (isWorkSession) {
            getString(R.string.work_time)
        } else {
            getString(R.string.break_time)
        }

        val minutes = (remainingTimeMs / 1000) / 60
        val seconds = (remainingTimeMs / 1000) % 60
        val timeString = String.format("%02d:%02d", minutes, seconds)

        return NotificationCompat.Builder(this, TIMER_CHANNEL_ID)
            .setContentTitle("$sessionType - $timeString")
            .setContentText(if (isRunning) "Timer running" else "Timer paused")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun updateNotification() {
        if (isRunning || isPaused) {
            notificationManager.notify(NOTIFICATION_ID, createTimerNotification())
        }
    }

    private fun broadcastTimerUpdate() {
        val intent = Intent(ACTION_TIMER_UPDATE).apply {
            putExtra(EXTRA_REMAINING_MS, remainingTimeMs)
            putExtra(EXTRA_TOTAL_MS, totalTimeMs)
            putExtra(EXTRA_IS_WORK, isWorkSession)
            putExtra(EXTRA_IS_RUNNING, isRunning)
        }
        sendBroadcast(intent)
    }

    private fun broadcastCurrentState() {
        broadcastTimerUpdate()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Timer notification channel
            val timerChannel = NotificationChannel(
                TIMER_CHANNEL_ID,
                getString(R.string.timer_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.timer_channel_description)
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(timerChannel)

            // Alarm notification channel
            val alarmChannel = NotificationChannel(
                ALARM_CHANNEL_ID,
                getString(R.string.alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.alarm_channel_description)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
            }
            notificationManager.createNotificationChannel(alarmChannel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
        releaseAudioFocus()
    }

    companion object {
        const val ACTION_START = "com.pomoapp.timer.ACTION_START"
        const val ACTION_PAUSE = "com.pomoapp.timer.ACTION_PAUSE"
        const val ACTION_RESUME = "com.pomoapp.timer.ACTION_RESUME"
        const val ACTION_RESET = "com.pomoapp.timer.ACTION_RESET"
        const val ACTION_SKIP = "com.pomoapp.timer.ACTION_SKIP"
        const val ACTION_GET_STATE = "com.pomoapp.timer.ACTION_GET_STATE"
        const val ACTION_START_NEXT = "com.pomoapp.timer.ACTION_START_NEXT"
        const val ACTION_TIMER_UPDATE = "com.pomoapp.timer.ACTION_TIMER_UPDATE"
        const val ACTION_TIMER_FINISHED = "com.pomoapp.timer.ACTION_TIMER_FINISHED"

        const val EXTRA_REMAINING_MS = "remaining_ms"
        const val EXTRA_TOTAL_MS = "total_ms"
        const val EXTRA_IS_WORK = "is_work"
        const val EXTRA_IS_RUNNING = "is_running"

        private const val NOTIFICATION_ID = 1
        private const val ALARM_NOTIFICATION_ID = 2
        private const val TIMER_CHANNEL_ID = "timer_channel"
        private const val ALARM_CHANNEL_ID = "alarm_channel"
    }
}
