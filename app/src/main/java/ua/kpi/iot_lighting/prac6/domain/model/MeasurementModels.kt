package ua.kpi.iot_lighting.prac6.domain.model

/** Формат файлу з вимірюваннями (ПЗ22). */
enum class DatasetFormat {
    CSV,
    JSON;

    val extension: String get() = name.lowercase()
}

/**
 * Один запис вимірювання для експорту та імпорту (ПЗ22).
 *
 * @property timestamp момент вимірювання в мілісекундах епохи
 * @property kwh спожита енергія за добу для цього вузла
 */
data class MeasurementRecord(
    val timestamp: Long,
    val deviceId: Long,
    val name: String,
    val zone: String,
    val powerW: Int,
    val kwh: Double,
    val isPoweredOn: Boolean,
)

/** Результат розбору файлу: записи, пропущені рядки й текст помилки. */
data class DatasetDecodeResult(
    val records: List<MeasurementRecord>,
    val skippedRows: Int,
    val error: String?,
)

/** Файл, який застосунок зберіг у внутрішньому сховищі. */
data class ExportedFile(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val modifiedAt: Long,
    val format: DatasetFormat,
)

/** Набір, завантажений з CSV або JSON, разом із походженням. */
data class ImportedDataset(
    val fileName: String,
    val format: DatasetFormat,
    val records: List<MeasurementRecord>,
    val skippedRows: Int,
)
