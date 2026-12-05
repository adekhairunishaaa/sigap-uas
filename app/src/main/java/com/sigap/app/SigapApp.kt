package com.sigap.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.appcompat.app.AppCompatDelegate
import com.sigap.app.util.Prefs
import com.sigap.app.util.ReminderWorker

class SigapApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(Prefs.themeMode(this))
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(
                ReminderWorker.CHANNEL_ID,
                getString(R.string.channel_reminder),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }
}
