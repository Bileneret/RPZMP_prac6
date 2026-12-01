package ua.kpi.iot_lighting.prac6.data.notification

import android.app.NotificationManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import ua.kpi.iot_lighting.prac6.domain.model.AlertCategory
import ua.kpi.iot_lighting.prac6.domain.model.AlertEvent
import ua.kpi.iot_lighting.prac6.domain.model.AlertLevel
import ua.kpi.iot_lighting.prac6.domain.model.AlertSource
import ua.kpi.iot_lighting.prac6.domain.model.AlertStatus
import ua.kpi.iot_lighting.prac6.domain.model.SensorType

/**
 * Реальні канали й показ сповіщень. Показ перевіряється лише коли
 * користувач/CI надав дозвіл POST_NOTIFICATIONS.
 */
@RunWith(AndroidJUnit4::class)
class AndroidAlertNotifierTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    @Test
    fun `all category channels are created`() {
        AndroidAlertNotifier(context)
        AlertCategory.entries.forEach { category ->
            assertNotNull(
                "Немає каналу ${category.channelId}",
                manager.getNotificationChannel(category.channelId),
            )
        }
    }

    @Test
    fun `notification is visible in the active list`() {
        assumeTrue(manager.areNotificationsEnabled())
        val notifier = AndroidAlertNotifier(context)
        val event = AlertEvent(
            id = 4242L,
            sensorType = SensorType.LIGHT,
            title = "Тест каналу",
            message = "Сповіщення з інструментального тесту",
            value = 1500f,
            level = AlertLevel.WARNING,
            status = AlertStatus.NEW,
            source = AlertSource.TEST,
        )
        notifier.post(event, AlertCategory.THRESHOLD)
        Thread.sleep(600)
        val visible = manager.activeNotifications.any { it.id == 4242 }
        notifier.cancel(4242L)
        assertTrue("Сповіщення не з'явилося", visible)
    }
}
