package ua.kpi.iot_lighting.prac6.data.files

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ua.kpi.iot_lighting.prac6.domain.model.DatasetFormat
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord

@RunWith(AndroidJUnit4::class)
class MeasurementFileRepositoryImplTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val repository = MeasurementFileRepositoryImpl(context)

    private val records = listOf(
        MeasurementRecord(1_765_000_000_000, 1, "Магістраль, 1", "Вулиця", 150, 12.5, true),
    )

    @After
    fun tearDown() {
        File(context.filesDir, "exports").deleteRecursively()
        File(context.filesDir, "imports").deleteRecursively()
    }

    @Test
    fun exportCsvWritesFileAndReadsBack() = runBlocking {
        val exported = repository.export(records, DatasetFormat.CSV, periodDays = 7)

        assertTrue(File(exported.path).exists())
        assertTrue(exported.name.endsWith(".csv"))
        assertEquals(DatasetFormat.CSV, exported.format)

        val dataset = repository.read(exported)
        assertEquals(1, dataset.records.size)
        assertEquals("Магістраль, 1", dataset.records.single().name)
        assertEquals(12.5, dataset.records.single().kwh, 0.001)
    }

    @Test
    fun exportJsonRoundTrip() = runBlocking {
        val exported = repository.export(records, DatasetFormat.JSON, periodDays = 14)

        val dataset = repository.read(exported)

        assertEquals(DatasetFormat.JSON, dataset.format)
        assertEquals(1, dataset.records.size)
    }

    @Test
    fun importCopiesFileIntoStorage() = runBlocking {
        val exported = repository.export(records, DatasetFormat.CSV, periodDays = 7)
        val bytes = File(exported.path).readBytes()

        val dataset = repository.import("copy.csv", bytes)

        assertEquals("copy.csv", dataset.fileName)
        assertEquals(1, dataset.records.size)
        assertTrue(File(context.filesDir, "imports").listFiles().orEmpty().isNotEmpty())
    }

    @Test
    fun importRejectsUnknownExtension() = runBlocking {
        val result = runCatching { repository.import("notes.txt", byteArrayOf(1, 2, 3)) }

        assertTrue(result.isFailure)
    }

    @Test
    fun importRejectsEmptyFile() = runBlocking {
        val result = runCatching { repository.import("empty.csv", ByteArray(0)) }

        assertTrue(result.isFailure)
    }

    @Test
    fun deleteRemovesExportedFile() = runBlocking {
        val exported = repository.export(records, DatasetFormat.CSV, periodDays = 7)

        repository.delete(exported)

        assertFalse(File(exported.path).exists())
        assertTrue(repository.listFiles().none { it.name == exported.name })
    }
}
