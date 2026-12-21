package org.alertaycuidado.falciforme.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.alertaycuidado.falciforme.MainActivity
import org.alertaycuidado.falciforme.R
import org.alertaycuidado.falciforme.data.local.ReminderFrequency
import org.alertaycuidado.falciforme.data.repository.PatientRecordsRepository

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return
        val isSnooze = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_SNOOZE, false)

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.ensureNotificationChannel(appContext)
                val repository = PatientRecordsRepository(appContext)
                val record = repository.getReminderById(reminderId) ?: return@launch
                if (!record.isEnabled) return@launch

                showReminderNotification(
                    context = appContext,
                    reminderId = record.id,
                    title = record.title,
                    categoryLabel = record.category.label,
                    note = record.note
                )

                if (!isSnooze) {
                    when (record.frequency) {
                        ReminderFrequency.DAILY, ReminderFrequency.ANNUAL_DATE -> {
                            // Margen de 65 s para avanzar con seguridad al siguiente ciclo.
                            ReminderScheduler.scheduleReminder(
                                context = appContext,
                                record = record,
                                nowMillis = System.currentTimeMillis() + 65_000L
                            )
                        }
                        ReminderFrequency.SPECIFIC_DATE -> {
                            repository.updateReminderEnabled(record.id, false)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showReminderNotification(
        context: Context,
        reminderId: Long,
        title: String,
        categoryLabel: String,
        note: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = buildString {
            append(categoryLabel)
            if (note.isNotBlank()) {
                append(": ")
                append(note.trim())
            } else {
                append(" · Sigue siempre la pauta indicada por tu médico.")
            }
        }

        val markTakenIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_MARK_TAKEN
            putExtra(ReminderScheduler.EXTRA_REMINDER_ID, reminderId)
        }
        val markTakenPi = PendingIntent.getBroadcast(
            context,
            20_000 + reminderId.toInt(),
            markTakenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_SNOOZE_15M
            putExtra(ReminderScheduler.EXTRA_REMINDER_ID, reminderId)
        }
        val snoozePi = PendingIntent.getBroadcast(
            context,
            30_000 + reminderId.toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_care)
            .setContentTitle("Recordatorio: $title")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "✅ Ya la tomé", markTakenPi)
            .addAction(0, "⏰ Posponer 15 min", snoozePi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
        }
    }
}
