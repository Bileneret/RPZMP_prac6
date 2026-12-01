package ua.kpi.iot_lighting.prac6.domain.logic

import ua.kpi.iot_lighting.prac6.domain.model.EnergyPoint
import ua.kpi.iot_lighting.prac6.domain.model.EnergySummary
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord
import ua.kpi.iot_lighting.prac6.domain.model.ZoneEnergy
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Зведення імпортованого набору для графіків (ПЗ22).
 *
 * Той самий [EnergySummary], що й для живих даних, тому імпортований
 * файл показується тими ж компонентами MPAndroidChart без окремого
 * екрана.
 */
object MeasurementAnalytics {

    /**
     * Лишає записи за останні [days] днів від найновішого вимірювання.
     *
     * Імпортований файл може містити довший період, ніж вибраний на екрані,
     * тому межа рахується від максимальної дати в наборі, а не від поточної.
     */
    fun filterByPeriod(records: List<MeasurementRecord>, days: Int): List<MeasurementRecord> {
        if (records.isEmpty()) return emptyList()
        val period = days.coerceAtLeast(1)
        val anchor = records.maxOf { it.timestamp }
        val from = anchor - (period - 1) * MILLIS_PER_DAY
        return records.filter { it.timestamp >= from }
    }

    fun summary(
        records: List<MeasurementRecord>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): EnergySummary {
        if (records.isEmpty()) {
            return EnergySummary(
                days = 0,
                points = emptyList(),
                zones = emptyList(),
                totalKwh = 0.0,
                averageKwh = 0.0,
                peakKwh = 0.0,
                peakDate = null,
            )
        }

        val byDate = records.groupBy {
            Instant.ofEpochMilli(it.timestamp).atZone(zoneId).toLocalDate()
        }
        val points = byDate.entries
            .sortedBy { it.key }
            .map { (date, items) -> EnergyPoint(date, roundToTenth(items.sumOf { it.kwh })) }
        val zones = records
            .groupBy { it.zone.ifBlank { "Без зони" } }
            .map { (zone, items) -> ZoneEnergy(zone, roundToTenth(items.sumOf { it.kwh })) }
            .sortedByDescending { it.kwh }

        val values = points.map { it.kwh }
        val peak = values.maxOrNull() ?: 0.0
        return EnergySummary(
            days = points.size,
            points = points,
            zones = zones,
            totalKwh = roundToTenth(values.sum()),
            averageKwh = roundToTenth(values.average()),
            peakKwh = peak,
            peakDate = points.firstOrNull { it.kwh == peak }?.date,
        )
    }

    private const val MILLIS_PER_DAY = 24L * 60 * 60 * 1000

    private fun roundToTenth(value: Double): Double =
        (value * 10).roundToInt() / 10.0
}
