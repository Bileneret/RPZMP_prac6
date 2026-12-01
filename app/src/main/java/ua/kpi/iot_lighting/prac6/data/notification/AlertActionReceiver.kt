package ua.kpi.iot_lighting.prac6.data.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ua.kpi.iot_lighting.prac6.Prac6Application

/**
 * Обробляє кнопки «Підтвердити» і «Відкласти» прямо зі сповіщення,
 * без відкриття застосунку. Стан події одразу оновлюється в Room,
 * тому екран сповіщень синхронізується автоматично.
 */
class AlertActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getLongExtra(AlertActions.EXTRA_EVENT_ID, -1L)
        if (eventId <= 0L) return

        val container = (context.applicationContext as Prac6Application).container
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    AlertActions.ACTION_ACKNOWLEDGE ->
                        container.alertsRepository.acknowledge(eventId)

                    AlertActions.ACTION_SNOOZE ->
                        container.alertsRepository.snooze(
                            eventId,
                            AlertActions.SNOOZE_MINUTES,
                        )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
