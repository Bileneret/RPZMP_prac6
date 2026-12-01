package ua.kpi.iot_lighting.prac6.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.iot_lighting.prac6.domain.model.LightDevice
import java.time.LocalDate
import java.time.ZoneId

class MeasurementExportTest {

    private val devices = listOf(
        LightDevice(1L, "Магістраль", "Вулиця", 150, isPoweredOn = true),
        LightDevice(2L, "Парк", "Парк", 80, isPoweredOn = false),
    )
    private val today = LocalDate.of(2026, 12, 1)
    private val zone = ZoneId.of("Europe/Kyiv")

    @Test
    fun `records cover every device and day`() {
        val records = MeasurementExport.records(devices, days = 7, today = today, zoneId = zone)

        assertEquals(14, records.size)
        assertEquals(2, records.map { it.deviceId }.distinct().size)
        assertEquals(7, records.map { it.timestamp }.distinct().size)
    }

    @Test
    fun `energy matches analytics model`() {
        val records = MeasurementExport.records(devices, days = 3, today = today, zoneId = zone)
        val firstDay = today.minusDays(2)
        val device = devices.first()
        val record = records.first { it.deviceId == device.id && it.timestamp == timestampOf(firstDay) }

        assertEquals(EnergyAnalytics.dailyKwh(device, firstDay), record.kwh, 0.0001)
    }

    @Test
    fun `timestamps grow from oldest to newest`() {
        val records = MeasurementExport.records(devices, days = 4, today = today, zoneId = zone)
        val timestamps = records.map { it.timestamp }.distinct()

        assertEquals(timestamps.sorted(), timestamps)
    }

    @Test
    fun `period is clamped to supported range`() {
        assertEquals(0, MeasurementExport.records(emptyList(), days = 100).size)
        assertEquals(2, MeasurementExport.records(devices, days = 0).size)
        assertTrue(MeasurementExport.records(devices, days = 200).size <= 90 * devices.size)
    }

    private fun timestampOf(date: LocalDate): Long =
        date.atTime(23, 0).atZone(zone).toInstant().toEpochMilli()
}
