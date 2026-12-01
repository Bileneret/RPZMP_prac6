package ua.kpi.iot_lighting.prac6.ui.viewmodel

import java.io.File
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ua.kpi.iot_lighting.prac6.MainDispatcherRule
import ua.kpi.iot_lighting.prac6.domain.logic.ReportGenerator
import ua.kpi.iot_lighting.prac6.domain.model.DeviceAttachment
import ua.kpi.iot_lighting.prac6.domain.model.LightDevice
import ua.kpi.iot_lighting.prac6.domain.model.ReportData
import ua.kpi.iot_lighting.prac6.domain.repository.AttachmentRepository
import ua.kpi.iot_lighting.prac6.testing.FakeAlertRepository
import ua.kpi.iot_lighting.prac6.testing.FakeLightingRepository

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val lighting = FakeLightingRepository()
    private val alerts = FakeAlertRepository()
    private val generator = FakeGenerator()

    private fun viewModel(): ReportViewModel {
        lighting.setDevices(
            listOf(
                LightDevice(1L, "Магістраль", "Вулиця", 150, isPoweredOn = true),
                LightDevice(2L, "Парк", "Парк", 80, isPoweredOn = false),
            ),
        )
        return ReportViewModel(lighting, alerts, EmptyAttachments, generator)
    }

    @Test
    fun `default options cover all sections`() = runTest {
        val state = viewModel().state.value.options

        assertTrue(state.includeSummary)
        assertTrue(state.includeDevices)
        assertTrue(state.includeChart)
        assertTrue(state.includeAlerts)
        assertTrue(state.includeAttachments)
        assertEquals(14, state.periodDays)
    }

    @Test
    fun `toggles change options`() = runTest {
        val vm = viewModel()

        vm.setChart(false)
        vm.setAttachments(false)
        vm.setPeriod(30)

        assertEquals(false, vm.state.value.options.includeChart)
        assertEquals(false, vm.state.value.options.includeAttachments)
        assertEquals(30, vm.state.value.options.periodDays)
    }

    @Test
    fun `generate passes snapshot to generator`() = runTest {
        val vm = viewModel()

        vm.generate()

        val data = generator.lastData!!
        assertEquals(2, data.devices.size)
        assertEquals(14, data.summary.days)
        assertNull(vm.state.value.error)
        assertEquals("report.pdf", vm.state.value.file?.name)
    }

    @Test
    fun `generate without devices reports error`() = runTest {
        lighting.setDevices(emptyList())
        val vm = ReportViewModel(lighting, alerts, EmptyAttachments, generator)

        vm.generate()

        assertTrue(vm.state.value.error!!.contains("Немає вузлів"))
        assertNull(generator.lastData)
    }

    @Test
    fun `generator failure is shown`() = runTest {
        generator.failure = "немає місця"
        val vm = viewModel()

        vm.generate()

        assertEquals("немає місця", vm.state.value.error)
    }

    @Test
    fun `clear result hides file`() = runTest {
        val vm = viewModel()
        vm.generate()

        vm.clearResult()

        assertNull(vm.state.value.file)
    }

    private class FakeGenerator : ReportGenerator {
        var lastData: ReportData? = null
        var failure: String? = null

        override suspend fun generate(data: ReportData): File {
            failure?.let { throw IOException(it) }
            lastData = data
            return File("report.pdf")
        }
    }

    private object EmptyAttachments : AttachmentRepository {
        override fun observe(deviceId: Long): Flow<List<DeviceAttachment>> =
            MutableStateFlow(emptyList())

        override fun observeAll(): Flow<List<DeviceAttachment>> = MutableStateFlow(emptyList())

        override suspend fun add(
            deviceId: Long,
            uri: android.net.Uri,
            displayName: String,
            mime: String,
        ): Result<DeviceAttachment> = Result.failure(UnsupportedOperationException())

        override suspend fun rename(id: Long, name: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun delete(id: Long): Result<Unit> = Result.success(Unit)
    }
}
