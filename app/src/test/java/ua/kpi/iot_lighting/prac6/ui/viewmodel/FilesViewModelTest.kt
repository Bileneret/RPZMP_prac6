package ua.kpi.iot_lighting.prac6.ui.viewmodel

import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ua.kpi.iot_lighting.prac6.MainDispatcherRule
import ua.kpi.iot_lighting.prac6.domain.model.DatasetFormat
import ua.kpi.iot_lighting.prac6.domain.model.ExportedFile
import ua.kpi.iot_lighting.prac6.domain.model.ImportedDataset
import ua.kpi.iot_lighting.prac6.domain.model.LightDevice
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord
import ua.kpi.iot_lighting.prac6.domain.repository.MeasurementFileRepository
import ua.kpi.iot_lighting.prac6.testing.FakeLightingRepository
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class FilesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val lighting = FakeLightingRepository()
    private val files = FakeMeasurementFiles()

    private fun viewModel(): FilesViewModel {
        lighting.setDevices(
            listOf(LightDevice(1L, "Магістраль", "Вулиця", 150, isPoweredOn = true)),
        )
        return FilesViewModel(files, lighting)
    }

    @Test
    fun `initial state loads stored files`() = runTest {
        val vm = viewModel()

        assertEquals(1, vm.state.value.files.size)
        assertEquals(14, vm.state.value.days)
    }

    @Test
    fun `period change is reflected in state`() = runTest {
        val vm = viewModel()

        vm.setPeriod(30)

        assertEquals(30, vm.state.value.days)
    }

    @Test
    fun `export csv stores file and shows message`() = runTest {
        val vm = viewModel()

        vm.export(DatasetFormat.CSV)

        val state = vm.state.value
        assertNull(state.error)
        assertTrue(state.message!!.contains("Збережено"))
        assertTrue(state.files.any { it.name.endsWith(".csv") })
        assertEquals(DatasetFormat.CSV, files.lastFormat)
    }

    @Test
    fun `export failure is shown as error`() = runTest {
        files.exportError = "диск переповнений"
        val vm = viewModel()

        vm.export(DatasetFormat.JSON)

        assertEquals("диск переповнений", vm.state.value.error)
        assertTrue(vm.state.value.message == null)
    }

    @Test
    fun `imported dataset becomes summary`() = runTest {
        val vm = viewModel()
        val zone = ZoneId.of("Europe/Kyiv")
        val first = LocalDate.of(2026, 11, 30)
        val records = listOf(
            MeasurementRecord(
                timestamp = first.atTime(23, 0).atZone(zone).toInstant().toEpochMilli(),
                deviceId = 1,
                name = "A",
                zone = "Зона 1",
                powerW = 100,
                kwh = 4.5,
                isPoweredOn = true,
            ),
        )
        files.importResult = ImportedDataset("sample.csv", DatasetFormat.CSV, records, 1)

        vm.import("sample.csv", byteArrayOf(1, 2, 3))

        val state = vm.state.value
        assertEquals(1, state.dataset?.records?.size)
        assertEquals(1, state.summary?.days)
        assertEquals(4.5, state.summary?.totalKwh ?: 0.0, 0.001)
        assertTrue(state.message!!.contains("пропущено"))
    }

    @Test
    fun `period change filters loaded dataset`() = runTest {
        val vm = viewModel()
        val zone = ZoneId.of("Europe/Kyiv")
        val first = LocalDate.of(2026, 11, 1)
        val records = (0..9).map { offset ->
            MeasurementRecord(
                timestamp = first.plusDays(offset.toLong())
                    .atTime(23, 0).atZone(zone).toInstant().toEpochMilli(),
                deviceId = 1,
                name = "A",
                zone = "Зона 1",
                powerW = 100,
                kwh = 1.0,
                isPoweredOn = true,
            )
        }
        files.importResult = ImportedDataset("ten.csv", DatasetFormat.CSV, records, 0)

        vm.import("ten.csv", byteArrayOf(1))
        assertEquals(10, vm.state.value.dataset?.records?.size)

        vm.setPeriod(7)

        assertEquals(7, vm.state.value.dataset?.records?.size)
        assertEquals(7, vm.state.value.summary?.days)
        assertEquals(7.0, vm.state.value.summary?.totalKwh ?: 0.0, 0.001)
    }

    @Test
    fun `broken import keeps previous dataset and reports error`() = runTest {
        files.importError = "Невідомий заголовок CSV"
        val vm = viewModel()

        vm.import("broken.csv", byteArrayOf(1))

        assertEquals("Невідомий заголовок CSV", vm.state.value.error)
        assertNull(vm.state.value.dataset)
    }

    @Test
    fun `delete removes file from list`() = runTest {
        val vm = viewModel()

        vm.deleteFile(vm.state.value.files.first())

        assertTrue(vm.state.value.files.isEmpty())
        assertTrue(vm.state.value.message!!.contains("Видалено"))
    }

    private class FakeMeasurementFiles : MeasurementFileRepository {
        private val stored = mutableListOf(
            ExportedFile("measurements_14d.csv", "/tmp/a.csv", 2048, 1_765_000_000_000, DatasetFormat.CSV),
        )
        var exportError: String? = null
        var importError: String? = null
        var importResult: ImportedDataset? = null
        var lastFormat: DatasetFormat? = null

        override suspend fun export(
            records: List<MeasurementRecord>,
            format: DatasetFormat,
            periodDays: Int,
        ): ExportedFile {
            exportError?.let { throw IOException(it) }
            lastFormat = format
            val file = ExportedFile(
                name = "measurements_${periodDays}d.${format.extension}",
                path = "/tmp/export.${format.extension}",
                sizeBytes = 1024,
                modifiedAt = 1_765_000_100_000,
                format = format,
            )
            stored += file
            return file
        }

        override suspend fun listFiles(): List<ExportedFile> = stored.toList()

        override suspend fun read(file: ExportedFile): ImportedDataset =
            importResult ?: throw IOException("Файл не знайдено")

        override suspend fun import(fileName: String, bytes: ByteArray): ImportedDataset {
            importError?.let { throw IOException(it) }
            return importResult ?: throw IOException("Немає даних")
        }

        override suspend fun delete(file: ExportedFile) {
            stored.removeAll { it.name == file.name }
        }
    }
}
