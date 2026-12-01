package ua.kpi.iot_lighting.prac6.domain.repository

import ua.kpi.iot_lighting.prac6.domain.model.DatasetFormat
import ua.kpi.iot_lighting.prac6.domain.model.ExportedFile
import ua.kpi.iot_lighting.prac6.domain.model.ImportedDataset
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord

/**
 * Файли з вимірюваннями (ПЗ22).
 *
 * Репозиторій працює з байтами й метаданими, а вибір файлу через SAF
 * лишається в UI. Завдяки цьому логіку експорту та розбору можна
 * перевіряти без пристрою.
 */
interface MeasurementFileRepository {

    suspend fun export(
        records: List<MeasurementRecord>,
        format: DatasetFormat,
        periodDays: Int,
    ): ExportedFile

    suspend fun listFiles(): List<ExportedFile>

    suspend fun read(file: ExportedFile): ImportedDataset

    /** Розбирає байти, обрани користувачем через SAF, і копіює їх у сховище. */
    suspend fun import(fileName: String, bytes: ByteArray): ImportedDataset

    suspend fun delete(file: ExportedFile)
}
