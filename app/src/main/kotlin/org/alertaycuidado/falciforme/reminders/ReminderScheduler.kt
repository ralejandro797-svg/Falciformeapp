package org.alertaycuidado.falciforme.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.alertaycuidado.falciforme.data.local.CareReminderRecord
import org.alertaycuidado.falciforme.data.repository.PatientRecordsRepository
import org.alertaycuidado.falciforme.domain.Phase2ClinicalTools

object ReminderScheduler {

    const val CHANNEL_ID = "cuidados_falciformes_recordatorios"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    private const val SNOOZE_REQUEST_OFFSET = 50_000
    private const val SNOOZE_DELAY_MS = 15L * 60L * 1000L

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Recordatorios de cuidado",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Recordatorios locales de medicación indicada y citas médicas anuales."
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleReminder(
        context: Context,
        record: CareReminderRecord,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        cancelReminder(appContext, record.id)
        if (!record.isEnabled || record.id <= 0L) return

        val triggerAtMillis = Phase2ClinicalTools.computeNextReminderTriggerMillis(
            frequency = record.frequency,
            hour = record.hour,
            minute = record.minute,
            targetDateIso = record.targetDate,
            nowMillis = nowMillis
        ) ?: return

        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildBroadcastPendingIntent(appContext, record.id)

        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun scheduleSnooze15Min(context: Context, reminderId: Long) {
        if (reminderId <= 0L) return
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val snoozeIntent = Intent(appContext, ReminderAlarmReceiver::class.java).apply {
            action = "org.alertaycuidado.falciforme.REMINDER_SNOOZE_$reminderId"
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_IS_SNOOZE, true)
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            SNOOZE_REQUEST_OFFSET + reminderId.toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + SNOOZE_DELAY_MS,
                pi
            )
        }
    }

    fun cancelReminder(context: Context, reminderId: Long) {
        if (reminderId <= 0L) return
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildBroadcastPendingIntent(appContext, reminderId)
        val snoozeIntent = Intent(appContext, ReminderAlarmReceiver::class.java).apply {
            action = "org.alertaycuidado.falciforme.REMINDER_SNOOZE_$reminderId"
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_IS_SNOOZE, true)
        }
        val snoozePi = PendingIntent.getBroadcast(
            appContext,
            SNOOZE_REQUEST_OFFSET + reminderId.toInt(),
            snoozeIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            snoozePi?.let {
                alarmManager.cancel(it)
                it.cancel()
            }
        }
    }

    fun rescheduleAllEnabled(context: Context, repository: PatientRecordsRepository) {
        val now = System.currentTimeMillis()
        repository.getAllReminders()
            .filter { it.isEnabled }
            .forEach { scheduleReminder(context, it, now) }
    }

    private fun buildBroadcastPendingIntent(context: Context, reminderId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = "org.alertaycuidado.falciforme.REMINDER_TRIGGER_$reminderId"
            putExtra(EXTRA_REMINDER_ID, reminderId)
        }
        return PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
