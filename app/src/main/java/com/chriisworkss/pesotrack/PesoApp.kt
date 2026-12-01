package com.chriisworkss.pesotrack

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.chriisworkss.pesotrack.data.*
import com.chriisworkss.pesotrack.security.PinVault
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class PesoApp : Application() {
    val ledger by lazy { LedgerRepository(PesoDatabase.open(this)) }
    val preferences by lazy { SettingsRepository(this) }
    val pin by lazy { PinVault(this) }
    lateinit var presentation: PresentationPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        presentation = PresentationPreferences(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("due", "Payment reminders", NotificationManager.IMPORTANCE_DEFAULT)
        )
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("ledger-schedule", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ScheduleWorker>(12, TimeUnit.HOURS).build())
    }
}

class ScheduleWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as PesoApp
        return try {
            app.ledger.initialize()
            val today = LocalDate.now().toEpochDay()
            app.ledger.postDue(today)
            val settings = app.preferences.values(app.pin.enabled).first()
            val hasPermission = Build.VERSION.SDK_INT < 33 ||
                app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (settings.reminders && hasPermission && app.ledger.snapshot().bills.any {
                    it.active && it.nextDay <= today + 2
                }) {
                val announced = app.getSharedPreferences("reminders", Context.MODE_PRIVATE)
                if (announced.getLong("day", Long.MIN_VALUE) != today) {
                    val launch = PendingIntent.getActivity(app, 0, Intent(app, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                    val notice = NotificationCompat.Builder(app, "due")
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("PesoTrack reminder").setContentText("Open PesoTrack to review upcoming payments.")
                        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setContentIntent(launch).setAutoCancel(true).build()
                    app.getSystemService(NotificationManager::class.java).notify(1, notice)
                    announced.edit().putLong("day", today).apply()
                }
            }
            Result.success()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
