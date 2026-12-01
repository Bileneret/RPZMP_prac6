package ua.kpi.iot_lighting.prac6.ui.viewmodel

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ua.kpi.iot_lighting.prac6.MainDispatcherRule
import ua.kpi.iot_lighting.prac6.domain.model.ResourceSnapshot
import ua.kpi.iot_lighting.prac6.domain.repository.ResourceRepository

@OptIn(ExperimentalCoroutinesApi::class)
class ResourcesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun snapshot(cpu: Float, used: Long, rx: Long) = ResourceSnapshot(
        cpuAppPercent = cpu,
        cpuCoreFreqMHz = listOf(1804, 1804),
        memoryUsedBytes = used,
        memoryTotalBytes = 100,
        batteryPercent = 80,
        batteryTempC = 31f,
        storageFreeBytes = 500,
        storageTotalBytes = 1000,
        networkRxBytesPerSec = rx,
        networkTxBytesPerSec = 10,
        timestamp = 1,
    )

    @Test
    fun `collects history from repository`() = runTest {
        val repository = object : ResourceRepository {
            override fun observe(intervalMillis: Long): Flow<ResourceSnapshot> = flowOf(
                snapshot(10f, 50, 100),
                snapshot(20f, 90, 200),
                snapshot(30f, 70, 300),
            )
        }
        val vm = ResourcesViewModel(repository)

        vm.start(intervalMillis = 0)

        val state = vm.state.value
        assertEquals(3, state.cpuHistory.size)
        assertEquals(30f, state.cpuHistory.last(), 0.001f)
        assertEquals(3, state.networkHistory.size)
        assertEquals(70f, state.memoryHistory.last(), 0.001f)
        assertEquals(80, state.snapshot?.batteryPercent)
    }

    @Test
    fun `history keeps only last entries`() = runTest {
        val many = (1..60).map { snapshot(it.toFloat(), 50, it.toLong()) }
        val repository = object : ResourceRepository {
            override fun observe(intervalMillis: Long): Flow<ResourceSnapshot> = flowOf(*many.toTypedArray())
        }
        val vm = ResourcesViewModel(repository)

        vm.start(0)

        assertEquals(ResourcesViewModel.HISTORY_SIZE, vm.state.value.cpuHistory.size)
        assertEquals(60f, vm.state.value.cpuHistory.last(), 0.001f)
    }

    @Test
    fun `start twice does not duplicate collection`() = runTest {
        var subscriptions = 0
        val repository = object : ResourceRepository {
            override fun observe(intervalMillis: Long): Flow<ResourceSnapshot> {
                subscriptions++
                return kotlinx.coroutines.flow.flow {
                    emit(snapshot(5f, 50, 10))
                    kotlinx.coroutines.awaitCancellation()
                }
            }
        }
        val vm = ResourcesViewModel(repository)

        vm.start(0)
        vm.start(0)

        assertEquals(1, subscriptions)
        assertTrue(vm.state.value.snapshot != null)
    }
}
