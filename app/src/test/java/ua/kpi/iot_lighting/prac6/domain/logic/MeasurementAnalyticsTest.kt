package ua.kpi.iot_lighting.prac6.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord
import java.time.LocalDate
import java.time.ZoneId

class MeasurementAnalyticsTest {

    private val zone: ZoneId = ZoneId.of("Europe/Kyiv")

    private fun at(date: LocalDate): Long =
        date.atTime(23, 0).atZone(zone).toInstant().toEpochMilli()

    private val day1 = LocalDate.of(2026, 11, 30)
    private val day2 = LocalDate.of(2026, 12, 1)

    @Test
    fun `empty list gives empty summary`() {
        val summary = MeasurementAnalytics.summary(emptyList(), zone)

        assertEquals(0, summary.days)
        assertNull(summary.peakDate)
        assertEquals(0.0, summary.totalKwh, 0.0)
    }

    @Test
    fun `records are grouped by day and sorted`() {
        val records = listOf(
            MeasurementRecord(at(day2), 1, "A", "Зона 1", 100, 10.0, true),
            MeasurementRecord(at(day1), 1, "A", "Зона 1", 100, 5.0, true),
            MeasurementRecord(at(day1), 2, "B", "Зона 2", 50, 2.5, true),
        )

        val summary = MeasurementAnalytics.summary(records, zone)

        assertEquals(2, summary.days)
        assertEquals(listOf(day1, day2), summary.points.map { it.date })
        assertEquals(7.5, summary.points[0].kwh, 0.001)
        assertEquals(10.0, summary.points[1].kwh, 0.001)
        assertEquals(17.5, summary.totalKwh, 0.001)
        assertEquals(10.0, summary.peakKwh, 0.001)
        assertEquals(day2, summary.peakDate)
    }

    @Test
    fun `zones are summed and sorted descending`() {
        val records = listOf(
            MeasurementRecord(at(day1), 1, "A", "Зона 1", 100, 3.0, true),
            MeasurementRecord(at(day1), 2, "B", "Зона 2", 50, 8.0, true),
            MeasurementRecord(at(day2), 3, "C", "Зона 2", 50, 4.0, true),
        )

        val zones = MeasurementAnalytics.summary(records, zone).zones

        assertEquals(listOf("Зона 2", "Зона 1"), zones.map { it.zone })
        assertEquals(12.0, zones[0].kwh, 0.001)
        assertEquals(3.0, zones[1].kwh, 0.001)
    }

    @Test
    fun `filter keeps only requested number of days`() {
        val records = (0..9).map { offset ->
            MeasurementRecord(
                timestamp = at(day1.plusDays(offset.toLong())),
                deviceId = 1,
                name = "A",
                zone = "Зона 1",
                powerW = 100,
                kwh = 1.0,
                isPoweredOn = true,
            )
        }

        val filtered = MeasurementAnalytics.filterByPeriod(records, days = 7)

        assertEquals(7, filtered.size)
        assertEquals(records.last().timestamp, filtered.last().timestamp)
    }

    @Test
    fun `filter returns empty list for empty input`() {
        assertEquals(emptyList<MeasurementRecord>(), MeasurementAnalytics.filterByPeriod(emptyList(), 7))
    }

    @Test
    fun `blank zone gets readable fallback`() {
        val records = listOf(
            MeasurementRecord(at(day1), 1, "A", "", 100, 1.0, true),
        )

        assertEquals("Без зони", MeasurementAnalytics.summary(records, zone).zones.single().zone)
    }
}
