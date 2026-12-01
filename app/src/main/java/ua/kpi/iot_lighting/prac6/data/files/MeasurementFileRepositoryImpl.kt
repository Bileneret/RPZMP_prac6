package ua.kpi.iot_lighting.prac6.data.files

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ua.kpi.iot_lighting.prac6.domain.logic.CsvCodec
import ua.kpi.iot_lighting.prac6.domain.logic.JsonCodec
import ua.kpi.iot_lighting.prac6.domain.model.DatasetFormat
import ua.kpi.iot_lighting.prac6.domain.model.ExportedFile
import ua.kpi.iot_lighting.prac6.domain.model.ImportedDataset
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord
import ua.kpi.iot_lighting.prac6.domain.repository.MeasurementFileRepository
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Файловий репозиторій ПЗ22.
 *
 * Експорт пише у `filesDir/exports`, імпорт копіює вибраний файл
 * у `filesDir/imports`. Обидві теки приватні для застосунку, тому
 * жодних дозволів на сховище не потрібно.
 */
class MeasurementFileRepositoryImpl(
    context: Context,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : MeasurementFileRepository {

    private val appContext = context.applicationContext

    private fun exportsDir(): File =
        File(appContext.filesDir, EXPORTS_DIR).apply { mkdirs() }

    private fun importsDir(): File =
        File(appContext.filesDir, IMPORTS_DIR).apply { mkdirs() }

    override suspend fun export(
        records: List<MeasurementRecord>,
        format: DatasetFormat,
        periodDays: Int,
    ): ExportedFile = withContext(io) {
        val stamp = LocalDateTime.now().format(FILE_STAMP)
        val name = "measurements_${periodDays}d_$stamp.${format.extension}"
        val file = File(exportsDir(), name)
        val payload = when (format) {
            // BOM допомагає Excel відкрити кирилицю без «крякозябр».
            DatasetFormat.CSV -> "\uFEFF" + CsvCodec.encode(records)
            DatasetFormat.JSON -> JsonCodec.encode(records, periodDays)
        }
        file.writeText(payload, Charsets.UTF_8)
        file.toExported(format)
    }

    override suspend fun listFiles(): List<ExportedFile> = withContext(io) {
        exportsDir().listFiles()
            .orEmpty()
            .filter { it.isFile && it.extension.lowercase() in SUPPORTED }
            .sortedByDescending { it.lastModified() }
            .map { file ->
                file.toExported(
                    if (file.extension.equals("json", ignoreCase = true)) {
                        DatasetFormat.JSON
                    } else {
                        DatasetFormat.CSV
                    },
                )
            }
    }

    override suspend fun read(file: ExportedFile): ImportedDataset = withContext(io) {
        val target = File(file.path)
        if (!target.exists()) throw IOException("Файл не знайдено: ${file.name}")
        decode(file.name, file.format, target.readText(Charsets.UTF_8))
    }

    override suspend fun import(fileName: String, bytes: ByteArray): ImportedDataset =
        withContext(io) {
            if (bytes.isEmpty()) throw IOException("Вибраний файл порожній")
            if (bytes.size > MAX_IMPORT_BYTES) {
                throw IOException(
                    "Файл завеликий: ${bytes.size / 1024} КБ, максимум ${MAX_IMPORT_BYTES / 1024} КБ",
                )
            }
            val format = formatOf(fileName) ?: throw IOException(
                "Підтримуються лише файли .csv та .json",
            )
            val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
            val copy = File(importsDir(), "${System.currentTimeMillis()}_$safeName")
            copy.writeBytes(bytes)
            decode(safeName, format, bytes.toString(Charsets.UTF_8))
        }

    override suspend fun delete(file: ExportedFile) = withContext(io) {
        val target = File(file.path).canonicalFile
        val root = exportsDir().canonicalFile
        if (target.parentFile == root) {
            target.delete()
        }
        Unit
    }

    private fun decode(
        fileName: String,
        format: DatasetFormat,
        text: String,
    ): ImportedDataset {
        val result = when (format) {
            DatasetFormat.CSV -> CsvCodec.decode(text)
            DatasetFormat.JSON -> JsonCodec.decode(text)
        }
        result.error?.let { throw IOException(it) }
        return ImportedDataset(
            fileName = fileName,
            format = format,
            records = result.records,
            skippedRows = result.skippedRows,
        )
    }

    private fun formatOf(fileName: String): DatasetFormat? = when {
        fileName.endsWith(".csv", ignoreCase = true) -> DatasetFormat.CSV
        fileName.endsWith(".json", ignoreCase = true) -> DatasetFormat.JSON
        else -> null
    }

    private fun File.toExported(format: DatasetFormat) = ExportedFile(
        name = name,
        path = absolutePath,
        sizeBytes = length(),
        modifiedAt = lastModified(),
        format = format,
    )

    companion object {
        private const val EXPORTS_DIR = "exports"
        private const val IMPORTS_DIR = "imports"
        private const val MAX_IMPORT_BYTES = 5 * 1024 * 1024
        private val SUPPORTED = setOf("csv", "json")
        private val FILE_STAMP: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    }
}
