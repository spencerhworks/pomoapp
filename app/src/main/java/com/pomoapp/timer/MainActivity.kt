package com.pomoapp.timer

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.pomoapp.timer.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var isRunning = false
    private var isWorkSession = true

    private val timerUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                TimerService.ACTION_TIMER_UPDATE -> {
                    val remainingMs = intent.getLongExtra(TimerService.EXTRA_REMAINING_MS, 0)
                    val totalMs = intent.getLongExtra(TimerService.EXTRA_TOTAL_MS, 1)
                    val isWork = intent.getBooleanExtra(TimerService.EXTRA_IS_WORK, true)
                    val running = intent.getBooleanExtra(TimerService.EXTRA_IS_RUNNING, false)

                    updateUI(remainingMs, totalMs, isWork, running)
                }
                TimerService.ACTION_TIMER_FINISHED -> {
                    isRunning = false
                    updateButtonStates()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NOTIFICATION_PERMISSION_CODE
                )
            }
        }

        setupClickListeners()
        updateButtonStates()

        // Register broadcast receiver
        val filter = IntentFilter().apply {
            addAction(TimerService.ACTION_TIMER_UPDATE)
            addAction(TimerService.ACTION_TIMER_FINISHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(timerUpdateReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(timerUpdateReceiver, filter)
        }

        // Check if service is running
        checkServiceState()
    }

    private fun setupClickListeners() {
        binding.startPauseButton.setOnClickListener {
            if (isRunning) {
                pauseTimer()
            } else {
                startTimer()
            }
        }

        binding.resetButton.setOnClickListener {
            resetTimer()
        }

        binding.skipButton.setOnClickListener {
            skipSession()
        }

        binding.settingsButton.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    private fun startTimer() {
        val intent = Intent(this, TimerService::class.java).apply {
            action = TimerService.ACTION_START
        }
        startService(intent)
        isRunning = true
        updateButtonStates()
    }

    private fun pauseTimer() {
        val intent = Intent(this, TimerService::class.java).apply {
            action = TimerService.ACTION_PAUSE
        }
        startService(intent)
        isRunning = false
        updateButtonStates()
    }

    private fun resetTimer() {
        val intent = Intent(this, TimerService::class.java).apply {
            action = TimerService.ACTION_RESET
        }
        startService(intent)
        isRunning = false
        updateButtonStates()
    }

    private fun skipSession() {
        val intent = Intent(this, TimerService::class.java).apply {
            action = TimerService.ACTION_SKIP
        }
        startService(intent)
    }

    private fun checkServiceState() {
        val intent = Intent(this, TimerService::class.java).apply {
            action = TimerService.ACTION_GET_STATE
        }
        startService(intent)
    }

    private fun updateUI(remainingMs: Long, totalMs: Long, isWork: Boolean, running: Boolean) {
        isWorkSession = isWork
        isRunning = running

        // Update timer text
        val minutes = (remainingMs / 1000) / 60
        val seconds = (remainingMs / 1000) % 60
        binding.timerText.text = String.format("%02d:%02d", minutes, seconds)

        // Update session type
        binding.sessionTypeText.text = if (isWork) {
            getString(R.string.work_time)
        } else {
            getString(R.string.break_time)
        }

        // Update colors
        val color = if (isWork) {
            ContextCompat.getColor(this, R.color.work_color)
        } else {
            ContextCompat.getColor(this, R.color.break_color)
        }
        binding.timerText.setTextColor(color)

        // Update progress
        val progress = ((totalMs - remainingMs).toFloat() / totalMs * 100).toInt()
        binding.progressBar.progress = progress

        // Update progress bar color
        val progressDrawable = binding.progressBar.progressDrawable as? LayerDrawable
        progressDrawable?.getDrawable(1)?.setTint(color)

        updateButtonStates()
    }

    private fun updateButtonStates() {
        if (isRunning) {
            binding.startPauseButton.text = getString(R.string.pause)
            binding.skipButton.visibility = View.VISIBLE
        } else {
            binding.startPauseButton.text = getString(R.string.start)
            binding.skipButton.visibility = View.GONE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(timerUpdateReceiver)
    }

    companion object {
        private const val NOTIFICATION_PERMISSION_CODE = 100
    }
}
