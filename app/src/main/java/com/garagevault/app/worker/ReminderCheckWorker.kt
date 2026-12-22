package com.garagevault.app.worker

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.garagevault.app.GarageVaultApplication
import com.garagevault.app.R
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class ReminderCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as GarageVaultApplication
        val repository = app.appGraph.repository
        val pending = repository.reminders()
        val now = System.currentTimeMillis()
        val soonThreshold = now + TimeUnit.DAYS.toMillis(7)

        val due = pending.first().filter {
            !it.isDone && it.dueDate in now..soonThreshold && it.lastNotifiedDate < now - TimeUnit.DAYS.toMillis(1)
        }

        if (due.isNotEmpty()) {
            notify(due.size)
            due.forEach { repository.saveReminder(it.copy(lastNotifiedDate = now)) }
        }
        return Result.success()
    }

    private fun notify(count: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Garage Vault reminders")
            .setContentText("$count upcoming reminder(s) due soon")
            .setAutoCancel(true)
            .build()
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.notify(1001, notification)
    }

    companion object {
        const val CHANNEL_ID = "garage_vault_reminders"
    }
}
