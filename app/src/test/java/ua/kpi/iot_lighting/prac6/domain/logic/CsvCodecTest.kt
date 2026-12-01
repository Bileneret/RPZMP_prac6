package ua.kpi.iot_lighting.prac6.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord

class CsvCodecTest {

    private val record = MeasurementRecord(
        timestamp = 1_765_000_000_000,
        deviceId = 7,
        name = "Алея, «Схід»",
        zone = "Зона 1",
        powerW = 130,
        kwh = 12.345,
        isPoweredOn = true,
    )

    @Test
    fun `encode starts with header and one row`() {
        val text = CsvCodec.encode(listOf(record))
        val lines = text.trim().lines()

        assertEquals("timestamp,deviceId,name,zone,powerW,kwh,isPoweredOn", lines.first())
        assertEquals(2, lines.size)
    }

    @Test
    fun `round trip keeps all fields`() {
        val result = CsvCodec.decode(CsvCodec.encode(listOf(record)))

        assertNull(result.error)
        assertEquals(0, result.skippedRows)
        assertEquals(listOf(record), result.records)
    }

    @Test
    fun `quotes and line breaks inside name survive`() {
        val tricky = record.copy(name = "Сектор \"А\"\nдруга лінія")
        val result = CsvCodec.decode(CsvCodec.encode(listOf(tricky)))

        assertNull(result.error)
        assertEquals(tricky.name, result.records.single().name)
    }

    @Test
    fun `byte order mark is ignored`() {
        val result = CsvCodec.decode("\uFEFF" + CsvCodec.encode(listOf(record)))

        assertNull(result.error)
        assertEquals(1, result.records.size)
    }

    @Test
    fun `comma decimal separator is accepted`() {
        val text = CsvCodec.encode(listOf(record)).replace("12.345", "\"12,345\"")
        val result = CsvCodec.decode(text)

        assertNull(result.error)
        assertEquals(12.345, result.records.single().kwh, 0.0001)
    }

    @Test
    fun `unknown header returns error and no records`() {
        val result = CsvCodec.decode("a,b,c\n1,2,3")

        assertTrue(result.records.isEmpty())
        assertTrue(result.error!!.contains("заголовок"))
    }

    @Test
    fun `broken rows are skipped and counted`() {
        val text = CsvCodec.encode(listOf(record)) +
            "\nnot-a-number,2,Без імені,Зона,100,1.0,true\n"

        val result = CsvCodec.decode(text)

        assertNull(result.error)
        assertEquals(1, result.records.size)
        assertEquals(1, result.skippedRows)
    }

    @Test
    fun `empty file returns error`() {
        assertTrue(CsvCodec.decode("   ").error!!.contains("порожній"))
        assertTrue(CsvCodec.decode("").error!!.contains("порожній"))
    }

    @Test
    fun `file with header only returns error about missing records`() {
        val result = CsvCodec.decode("timestamp,deviceId,name,zone,powerW,kwh,isPoweredOn\n")

        assertTrue(result.records.isEmpty())
        assertTrue(result.error!!.contains("немає коректних записів"))
    }

    @Test
    fun `ukrainian true and false are accepted`() {
        val text = CsvCodec.encode(listOf(record.copy(isPoweredOn = false)))
            .replace("false", "ні")

        assertEquals(false, CsvCodec.decode(text).records.single().isPoweredOn)
    }

    @Test
    fun `negative power is rejected`() {
        val text = CsvCodec.encode(listOf(record)).replace(",130,", ",-130,")

        assertEquals(1, CsvCodec.decode(text).skippedRows)
    }
}
