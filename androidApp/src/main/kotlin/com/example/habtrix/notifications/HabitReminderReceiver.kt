package com.example.habtrix.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class HabitReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        NotificationScheduler.sendNotificationNow(context)

        val prefs = context.getSharedPreferences("habtrix_settings_prefs", Context.MODE_PRIVATE)
        val hour = prefs.getInt("reminder_hour", 20)
        val minute = prefs.getInt("reminder_minute", 0)

        NotificationScheduler.scheduleDailyReminder(context, hour, minute)
    }
}
