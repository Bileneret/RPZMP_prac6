package ua.kpi.iot_lighting.prac6.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class ResourceMathTest {

    @Test
    fun `percent is limited to range`() {
        assertEquals(25f, ResourceMath.percent(50, 200), 0.001f)
        assertEquals(0f, ResourceMath.percent(10, 0), 0.001f)
        assertEquals(100f, ResourceMath.percent(300, 200), 0.001f)
    }

    @Test
    fun `cpu percent uses tick delta and elapsed time`() {
        assertEquals(100f, ResourceMath.cpuPercent(0, 100, 1000), 0.001f)
        assertEquals(50f, ResourceMath.cpuPercent(0, 50, 1000), 0.001f)
        assertEquals(25f, ResourceMath.cpuPercent(100, 150, 2000), 0.001f)
    }

    @Test
    fun `cpu percent handles bad input`() {
        assertEquals(0f, ResourceMath.cpuPercent(0, 100, 0), 0.001f)
        assertEquals(0f, ResourceMath.cpuPercent(100, 50, 1000), 0.001f)
    }

    @Test
    fun `network rate is bytes per second`() {
        assertEquals(2048L, ResourceMath.rate(0, 2048, 1000))
        assertEquals(1024L, ResourceMath.rate(1000, 3048, 2000))
    }

    @Test
    fun `network rate ignores counter reset`() {
        assertEquals(0L, ResourceMath.rate(5000, 100, 1000))
        assertEquals(0L, ResourceMath.rate(0, 100, 0))
    }

    @Test
    fun `byte formatting uses readable units`() {
        assertEquals("512 Б", ResourceMath.formatBytes(512))
        assertEquals("2 КБ", ResourceMath.formatBytes(2048))
        assertEquals("5 МБ", ResourceMath.formatBytes(5L * 1024 * 1024))
        assertEquals("2.0 ГБ", ResourceMath.formatBytes(2L * 1024 * 1024 * 1024))
    }

    @Test
    fun `rate and frequency formatting`() {
        assertEquals("2 КБ/с", ResourceMath.formatRate(2048))
        assertEquals("1804 МГц", ResourceMath.formatFrequency(1804))
    }
}
