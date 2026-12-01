package ua.kpi.iot_lighting.prac6.domain.logic

import ua.kpi.iot_lighting.prac6.domain.model.DatasetDecodeResult
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord
import java.util.Locale

/**
 * Читання та запис CSV з вимірюваннями (ПЗ22).
 *
 * Розбір зроблений вручну, без зовнішніх бібліотек: потрібно коректно
 * обробити лапки, коми всередині назв і рядки, зіпсовані Excel. Помилки
 * не кидають виняток назовні, а повертаються у [DatasetDecodeResult],
 * щоб екран міг показати зрозуміле повідомлення.
 */
object CsvCodec {

    val HEADER = listOf("timestamp", "deviceId", "name", "zone", "powerW", "kwh", "isPoweredOn")

    fun encode(records: List<MeasurementRecord>): String = buildString {
        appendLine(HEADER.joinToString(","))
        records.forEach { record ->
            append(field(record.timestamp.toString()))
            append(',')
            append(field(record.deviceId.toString()))
            append(',')
            append(field(record.name))
            append(',')
            append(field(record.zone))
            append(',')
            append(field(record.powerW.toString()))
            append(',')
            append(field(String.format(Locale.US, "%.3f", record.kwh)))
            append(',')
            append(field(record.isPoweredOn.toString()))
            append('\n')
        }
    }

    fun decode(raw: String): DatasetDecodeResult {
        val text = raw.removePrefix("\uFEFF")
        if (text.isBlank()) {
            return DatasetDecodeResult(emptyList(), 0, "Файл порожній")
        }
        val rows = splitRecords(text).filter { row -> row.any { it.isNotBlank() } }
        if (rows.isEmpty()) {
            return DatasetDecodeResult(emptyList(), 0, "Файл порожній")
        }
        val header = rows.first().map { it.trim().lowercase() }
        if (header != HEADER.map { it.lowercase() }) {
            return DatasetDecodeResult(
                emptyList(),
                0,
                "Невідомий заголовок CSV. Очікується: ${HEADER.joinToString(",")}",
            )
        }

        var skipped = 0
        val records = mutableListOf<MeasurementRecord>()
        rows.drop(1).forEach { cells ->
            val record = parseRow(cells)
            if (record == null) skipped++ else records += record
        }
        if (records.isEmpty()) {
            return DatasetDecodeResult(
                emptyList(),
                skipped,
                "У файлі немає коректних записів (пропущено $skipped)",
            )
        }
        return DatasetDecodeResult(records, skipped, null)
    }

    private fun parseRow(cells: List<String>): MeasurementRecord? {
        if (cells.size != HEADER.size) return null
        val timestamp = cells[0].trim().toLongOrNull() ?: return null
        val deviceId = cells[1].trim().toLongOrNull() ?: return null
        val powerW = cells[4].trim().toIntOrNull() ?: return null
        val kwh = cells[5].trim().replace(',', '.').toDoubleOrNull() ?: return null
        val powered = when (cells[6].trim().lowercase(Locale.ROOT)) {
            "true", "1", "так" -> true
            "false", "0", "ні" -> false
            else -> return null
        }
        if (powerW < 0 || kwh < 0) return null
        return MeasurementRecord(
            timestamp = timestamp,
            deviceId = deviceId,
            name = cells[2].trim(),
            zone = cells[3].trim(),
            powerW = powerW,
            kwh = kwh,
            isPoweredOn = powered,
        )
    }

    private fun field(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    /** Розбиває текст на рядки й комірки, враховуючи лапки та переноси. */
    private fun splitRecords(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < text.length) {
            val char = text[index]
            when {
                inQuotes -> when {
                    char == '"' && index + 1 < text.length && text[index + 1] == '"' -> {
                        field.append('"')
                        index++
                    }
                    char == '"' -> inQuotes = false
                    else -> field.append(char)
                }
                char == '"' -> inQuotes = true
                char == ',' -> {
                    row.add(field.toString())
                    field.clear()
                }
                char == '\r' -> Unit
                char == '\n' -> {
                    row.add(field.toString())
                    field.clear()
                    rows += row
                    row = mutableListOf()
                }
                else -> field.append(char)
            }
            index++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows += row
        }
        return rows
    }
}
