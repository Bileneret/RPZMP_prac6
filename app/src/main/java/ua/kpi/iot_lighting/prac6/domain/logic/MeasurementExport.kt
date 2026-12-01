package ua.kpi.iot_lighting.prac6.domain.logic

import ua.kpi.iot_lighting.prac6.domain.model.LightDevice
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Формує записи для експорту (ПЗ22).
 *
 * Для кожного вузла й кожного дня періоду береться та сама модель, що
 * й на екрані аналітики ([EnergyAnalytics.dailyKwh]). Тому файл містить
 * рівно ті цифри, які користувач бачить у графіках.
 */
object MeasurementExport {

    fun records(
        devices: List<LightDevice>,
        days: Int,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<MeasurementRecord> {
        val period = days.coerceIn(1, 90)
        return (period - 1 downTo 0).flatMap { offset ->
            val date = today.minusDays(offset.toLong())
            val timestamp = date.atTime(LocalTime.of(23, 0))
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
            devices.map { device ->
                MeasurementRecord(
                    timestamp = timestamp,
                    deviceId = device.id,
                    name = device.name,
                    zone = device.zone,
                    powerW = device.powerW,
                    kwh = EnergyAnalytics.dailyKwh(device, date),
                    isPoweredOn = device.isPoweredOn,
                )
            }
        }
    }
}
