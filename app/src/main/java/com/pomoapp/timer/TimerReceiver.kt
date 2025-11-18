package com.pomoapp.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            TimerService.ACTION_START_NEXT -> {
                // Start next timer session
                val serviceIntent = Intent(context, TimerService::class.java).apply {
                    action = TimerService.ACTION_START_NEXT
                }
                context.startService(serviceIntent)
            }
        }
    }
}
