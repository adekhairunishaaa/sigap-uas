package com.sigap.app.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/** Penyimpanan preferensi ringan (SharedPreferences). */
object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("sigap_prefs", Context.MODE_PRIVATE)

    fun remindersEnabled(c: Context) = sp(c).getBoolean("reminders", true)
    fun setRemindersEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean("reminders", v).apply()

    fun shakeEnabled(c: Context) = sp(c).getBoolean("shake", false)
    fun setShakeEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean("shake", v).apply()

    fun themeMode(c: Context) = sp(c).getInt("theme", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    fun setThemeMode(c: Context, v: Int) = sp(c).edit().putInt("theme", v).apply()

    /** Waktu (ms) terakhir pengguna menandai tas siaga sudah dicek. 0 = belum pernah. */
    fun lastCheckup(c: Context) = sp(c).getLong("last_checkup", 0L)
    fun setLastCheckup(c: Context, v: Long) = sp(c).edit().putLong("last_checkup", v).apply()
}
