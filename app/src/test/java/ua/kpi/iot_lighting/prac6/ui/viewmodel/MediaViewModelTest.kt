package ua.kpi.iot_lighting.prac6.ui.viewmodel

import android.net.Uri
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ua.kpi.iot_lighting.prac6.MainDispatcherRule
import ua.kpi.iot_lighting.prac6.domain.model.AttachmentKind
import ua.kpi.iot_lighting.prac6.domain.model.AttachmentSort
import ua.kpi.iot_lighting.prac6.domain.model.DeviceAttachment
import ua.kpi.iot_lighting.prac6.domain.model.LightDevice
import ua.kpi.iot_lighting.prac6.domain.repository.AttachmentRepository
import ua.kpi.iot_lighting.prac6.testing.FakeLightingRepository

@OptIn(ExperimentalCoroutinesApi::class)
class MediaViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val device = LightDevice(5L, "Ліхтар парку", "Парк", 80, isPoweredOn = true)
    private val lighting = FakeLightingRepository()

    private fun photo(id: Long, name: String, addedAt: Long) = DeviceAttachment(
        id = id,
        deviceId = 5,
        displayName = name,
        storedPath = "/tmp/$name",
        mime = "image/jpeg",
        sizeBytes = 2048,
        kind = AttachmentKind.PHOTO,
        addedAt = addedAt,
    )

    private fun document(id: Long, name: String, addedAt: Long) = DeviceAttachment(
        id = id,
        deviceId = 5,
        displayName = name,
        storedPath = "/tmp/$name",
        mime = "application/pdf",
        sizeBytes = 4096,
        kind = AttachmentKind.DOCUMENT,
        addedAt = addedAt,
    )

    private fun viewModel(repository: FakeAttachments): MediaViewModel {
        lighting.setDevices(listOf(device))
        return MediaViewModel(5L, repository, lighting)
    }

    @Test
    fun `state exposes device name and attachments`() = runTest {
        val repository = FakeAttachments(listOf(photo(1, "a.jpg", 10)))
        val vm = viewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }

        assertEquals("Ліхтар парку", vm.state.value.deviceName)
        assertEquals(1, vm.state.value.attachments.size)
    }

    @Test
    fun `filter keeps only photos`() = runTest {
        val repository = FakeAttachments(
            listOf(photo(1, "a.jpg", 10), document(2, "act.pdf", 20)),
        )
        val vm = viewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }

        vm.setKind(AttachmentKind.PHOTO)

        assertEquals(listOf("a.jpg"), vm.state.value.attachments.map { it.displayName })
    }

    @Test
    fun `sort by name is applied`() = runTest {
        val repository = FakeAttachments(
            listOf(photo(1, "beta.jpg", 10), photo(2, "Alpha.jpg", 20)),
        )
        val vm = viewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }

        vm.setSort(AttachmentSort.NAME_ASC)

        assertEquals(listOf("Alpha.jpg", "beta.jpg"), vm.state.value.attachments.map { it.displayName })
    }

    @Test
    fun `rename updates name`() = runTest {
        val repository = FakeAttachments(listOf(photo(1, "a.jpg", 10)))
        val vm = viewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }

        vm.rename(1, "Оновлена назва.jpg")

        assertEquals("Оновлена назва.jpg", vm.state.value.attachments.single().displayName)
    }

    @Test
    fun `rename with slash reports error`() = runTest {
        val repository = FakeAttachments(listOf(photo(1, "a.jpg", 10)))
        val vm = viewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }

        vm.rename(1, "папка/файл.jpg")

        assertTrue(vm.state.value.error!!.contains("не може містити"))
    }

    @Test
    fun `delete removes attachment`() = runTest {
        val repository = FakeAttachments(listOf(photo(1, "a.jpg", 10), photo(2, "b.jpg", 20)))
        val vm = viewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }

        vm.delete(1)

        assertEquals(listOf("b.jpg"), vm.state.value.attachments.map { it.displayName })
        assertTrue(vm.state.value.message!!.contains("видалено"))
    }

    private class FakeAttachments(
        initial: List<DeviceAttachment>,
    ) : AttachmentRepository {
        private val flow = MutableStateFlow(initial)

        override fun observe(deviceId: Long): Flow<List<DeviceAttachment>> = flow

        override fun observeAll(): Flow<List<DeviceAttachment>> = flow

        override suspend fun add(
            deviceId: Long,
            uri: Uri,
            displayName: String,
            mime: String,
        ): Result<DeviceAttachment> {
            val item = DeviceAttachment(
                id = (flow.value.maxOfOrNull { it.id } ?: 0L) + 1,
                deviceId = deviceId,
                displayName = displayName,
                storedPath = "/tmp/$displayName",
                mime = mime,
                sizeBytes = 1024,
                kind = AttachmentKind.PHOTO,
                addedAt = 100,
            )
            flow.value = flow.value + item
            return Result.success(item)
        }

        override suspend fun rename(id: Long, name: String): Result<Unit> {
            ua.kpi.iot_lighting.prac6.domain.model.AttachmentRules.validateName(name)?.let {
                return Result.failure(IllegalArgumentException(it))
            }
            flow.value = flow.value.map { if (it.id == id) it.copy(displayName = name) else it }
            return Result.success(Unit)
        }

        override suspend fun delete(id: Long): Result<Unit> {
            flow.value = flow.value.filterNot { it.id == id }
            return Result.success(Unit)
        }
    }
}
