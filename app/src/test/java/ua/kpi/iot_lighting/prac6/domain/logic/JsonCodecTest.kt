package ua.kpi.iot_lighting.prac6.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord

class JsonCodecTest {

    private val records = listOf(
        MeasurementRecord(1_765_000_000_000, 1, "Вулиця, 1", "Зона А", 100, 10.5, true),
        MeasurementRecord(1_765_086_400_000, 2, "Парк", "Зона Б", 80, 5.25, false),
    )

    @Test
    fun `encode writes version and records`() {
        val text = JsonCodec.encode(records, periodDays = 7, exportedAt = 42L)

        assertTrue(text.contains("\"version\""))
        assertTrue(text.contains("\"periodDays\""))
        assertTrue(text.contains("\"records\""))
        assertTrue(text.contains("\"Зона А\""))
    }

    @Test
    fun `round trip keeps all records`() {
        val result = JsonCodec.decode(JsonCodec.encode(records, 14))

        assertNull(result.error)
        assertEquals(0, result.skippedRows)
        assertEquals(records, result.records)
    }

    @Test
    fun `invalid json returns error`() {
        assertTrue(JsonCodec.decode("{not json").error!!.contains("Некоректний JSON"))
        assertTrue(JsonCodec.decode("   ").error!!.contains("порожній"))
    }

    @Test
    fun `missing records array returns error`() {
        val result = JsonCodec.decode("""{"version":1,"periodDays":7}""")

        assertTrue(result.error!!.contains("records"))
    }

    @Test
    fun `unsupported version is rejected`() {
        val result = JsonCodec.decode("""{"version":99,"records":[]}""")

        assertTrue(result.error!!.contains("версія"))
    }

    @Test
    fun `broken record is skipped without failing whole file`() {
        val text = """
            {
              "version": 1,
              "records": [
                {"timestamp": 1, "deviceId": 1, "name": "A", "zone": "Z", "powerW": 10, "kwh": 1.5, "isPoweredOn": true},
                {"timestamp": "oops", "deviceId": 2, "powerW": 10}
              ]
            }
        """.trimIndent()

        val result = JsonCodec.decode(text)

        assertNull(result.error)
        assertEquals(1, result.records.size)
        assertEquals(1, result.skippedRows)
    }

    @Test
    fun `record without optional name is accepted`() {
        val text = """
            {"version":1,"records":[
              {"timestamp":5,"deviceId":2,"powerW":20,"kwh":2.0,"isPoweredOn":false}
            ]}
        """.trimIndent()

        val record = JsonCodec.decode(text).records.single()

        assertEquals("", record.name)
        assertEquals("", record.zone)
    }

    @Test
    fun `negative energy is skipped`() {
        val text = """
            {"version":1,"records":[
              {"timestamp":5,"deviceId":2,"powerW":20,"kwh":-2.0,"isPoweredOn":false}
            ]}
        """.trimIndent()

        val result = JsonCodec.decode(text)

        assertTrue(result.records.isEmpty())
        assertEquals(1, result.skippedRows)
    }
}
