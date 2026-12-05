package com.sigap.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.sigap.app.MainActivity
import com.sigap.app.R
import com.sigap.app.data.model.SupplyItem
import com.sigap.app.data.repo.FirestorePaths
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Berjalan di latar belakang sekali sehari:
 * 1. Mengingatkan perlengkapan yang akan / sudah kedaluwarsa (<= 30 hari).
 * 2. Mengingatkan cek ulang tas siaga setiap 90 hari (3 bulan).
 */
class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (!Prefs.remindersEnabled(ctx)) return Result.success()
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()

        return try {
            val snap = FirestorePaths.userDoc(uid).collection("supplies").get().await()
            val items = snap.documents.mapNotNull { it.toObject(SupplyItem::class.java) }

            val urgent = items.filter { it.expiryDate != 0L && DateUtil.daysLeft(it.expiryDate) <= 30 }
            if (urgent.isNotEmpty()) {
                val names = urgent.take(3).joinToString(", ") { it.name }
                notify(
                    ID_EXPIRY,
                    ctx.getString(R.string.notif_expiry_title),
                    ctx.getString(R.string.notif_expiry_text, urgent.size, names)
                )
            }

            val last = Prefs.lastCheckup(ctx)
            if (last == 0L) {
                Prefs.setLastCheckup(ctx, System.currentTimeMillis()) // mulai hitung 90 hari
            } else if (DateUtil.daysSince(last) >= CHECKUP_DAYS) {
                notify(
                    ID_CHECKUP,
                    ctx.getString(R.string.notif_checkup_title),
                    ctx.getString(R.string.notif_checkup_text)
                )
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    @SuppressLint("MissingPermission")
    private fun notify(id: Int, title: String, text: String) {
        val ctx = applicationContext
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        val pi = PendingIntent.getActivity(
            ctx, id, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }

    companion object {
        const val CHANNEL_ID = "sigap_reminder"
        const val CHECKUP_DAYS = 90
        private const val ID_EXPIRY = 1001
        private const val ID_CHECKUP = 1002
        private const val WORK_NAME = "sigap_daily_reminder"

        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        /** Untuk demo/uji: jalankan pengecekan sekarang juga. */
        fun runNow(ctx: Context) {
            WorkManager.getInstance(ctx).enqueue(OneTimeWorkRequestBuilder<ReminderWorker>().build())
        }
    }
}
