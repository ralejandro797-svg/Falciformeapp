package org.alertaycuidado.falciforme.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.alertaycuidado.falciforme.data.repository.PatientRecordsRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return

        val appContext = context.applicationContext
        val action = intent.action
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_MARK_TAKEN -> {
                        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.forLanguageTag("es-MX"))
                            .format(Date())
                        PatientRecordsRepository(appContext).markReminderCompletedNow(reminderId, stamp)
                    }
                    ACTION_SNOOZE_15M -> {
                        ReminderScheduler.scheduleSnooze15Min(appContext, reminderId)
                    }
                }
                runCatching {
                    NotificationManagerCompat.from(appContext).cancel(reminderId.toInt())
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_TAKEN = "org.alertaycuidado.falciforme.ACTION_REMINDER_MARK_TAKEN"
        const val ACTION_SNOOZE_15M = "org.alertaycuidado.falciforme.ACTION_REMINDER_SNOOZE_15M"
    }
}
