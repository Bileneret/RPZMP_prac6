package ua.kpi.iot_lighting.prac6.domain.logic

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import ua.kpi.iot_lighting.prac6.domain.model.DatasetDecodeResult
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord

/**
 * Читання та запис JSON з вимірюваннями (ПЗ22).
 *
 * JSON розбирається через дерево об'єктів, а не через відображення
 * на data-клас: так відсутнє поле дає зрозумілу помилку або пропуск
 * рядка, а не NullPointerException під час роботи.
 */
object JsonCodec {

    const val VERSION = 1

    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun encode(
        records: List<MeasurementRecord>,
        periodDays: Int,
        exportedAt: Long = System.currentTimeMillis(),
    ): String {
        val root = JsonObject().apply {
            addProperty("version", VERSION)
            addProperty("exportedAt", exportedAt)
            addProperty("periodDays", periodDays)
        }
        val array = JsonArray()
        records.forEach { record ->
            array.add(
                JsonObject().apply {
                    addProperty("timestamp", record.timestamp)
                    addProperty("deviceId", record.deviceId)
                    addProperty("name", record.name)
                    addProperty("zone", record.zone)
                    addProperty("powerW", record.powerW)
                    addProperty("kwh", record.kwh)
                    addProperty("isPoweredOn", record.isPoweredOn)
                },
            )
        }
        root.add("records", array)
        return gson.toJson(root)
    }

    fun decode(text: String): DatasetDecodeResult {
        if (text.isBlank()) {
            return DatasetDecodeResult(emptyList(), 0, "Файл порожній")
        }
        val root = runCatching { JsonParser.parseString(text).asJsonObject }.getOrNull()
            ?: return DatasetDecodeResult(emptyList(), 0, "Некоректний JSON: очікується об'єкт")
        val version = root.get("version")?.takeIf { it.isJsonPrimitive }?.asInt ?: VERSION
        if (version != VERSION) {
            return DatasetDecodeResult(
                emptyList(),
                0,
                "Непідтримувана версія JSON: $version (очікується $VERSION)",
            )
        }
        val array = root.getAsJsonArray("records")
            ?: return DatasetDecodeResult(emptyList(), 0, "У JSON немає масиву records")

        var skipped = 0
        val records = mutableListOf<MeasurementRecord>()
        array.forEach { element ->
            val record = parseRecord(element as? JsonObject)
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

    private fun parseRecord(obj: JsonObject?): MeasurementRecord? {
        if (obj == null) return null
        val timestamp = obj.get("timestamp")?.asLongOrNull() ?: return null
        val deviceId = obj.get("deviceId")?.asLongOrNull() ?: return null
        val powerW = obj.get("powerW")?.asIntOrNull() ?: return null
        val kwh = obj.get("kwh")?.asDoubleOrNull() ?: return null
        val powered = obj.get("isPoweredOn")?.asBooleanOrNull() ?: return null
        if (powerW < 0 || kwh < 0) return null
        return MeasurementRecord(
            timestamp = timestamp,
            deviceId = deviceId,
            name = obj.get("name")?.asStringOrNull().orEmpty(),
            zone = obj.get("zone")?.asStringOrNull().orEmpty(),
            powerW = powerW,
            kwh = kwh,
            isPoweredOn = powered,
        )
    }

    private fun com.google.gson.JsonElement?.asLongOrNull(): Long? {
        val element = this ?: return null
        if (!element.isJsonPrimitive) return null
        return runCatching { element.asLong }.getOrNull()
    }

    private fun com.google.gson.JsonElement?.asIntOrNull(): Int? {
        val element = this ?: return null
        if (!element.isJsonPrimitive) return null
        return runCatching { element.asInt }.getOrNull()
    }

    private fun com.google.gson.JsonElement?.asDoubleOrNull(): Double? {
        val element = this ?: return null
        if (!element.isJsonPrimitive) return null
        return runCatching { element.asDouble }.getOrNull()
    }

    private fun com.google.gson.JsonElement?.asBooleanOrNull(): Boolean? {
        val element = this ?: return null
        if (!element.isJsonPrimitive) return null
        return runCatching { element.asBoolean }.getOrNull()
    }

    private fun com.google.gson.JsonElement?.asStringOrNull(): String? {
        val element = this ?: return null
        if (!element.isJsonPrimitive) return null
        return runCatching { element.asString }.getOrNull()
    }
}
