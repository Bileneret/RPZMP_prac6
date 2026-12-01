package ua.kpi.iot_lighting.prac6.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.iot_lighting.prac6.domain.logic.ResourceMath
import ua.kpi.iot_lighting.prac6.domain.model.ResourceSnapshot
import ua.kpi.iot_lighting.prac6.domain.repository.ResourceRepository

/** Стан екрана ресурсів (ПЗ26). */
data class ResourcesUiState(
    val snapshot: ResourceSnapshot? = null,
    val cpuHistory: List<Float> = emptyList(),
    val memoryHistory: List<Float> = emptyList(),
    val networkHistory: List<Float> = emptyList(),
)

/**
 * Опитування ресурсів (ПЗ26).
 *
 * Цикл стартує лише коли екран видимий, а історія тримає останні
 * 40 вимірювань для спарклайнів. Після виходу з екрана job скасовується.
 */
class ResourcesViewModel(
    private val repository: ResourceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ResourcesUiState())
    val state: StateFlow<ResourcesUiState> = _state.asStateFlow()

    private var job: Job? = null

    fun start(intervalMillis: Long = 1500L) {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            repository.observe(intervalMillis).collect { snapshot ->
                _state.update { previous ->
                    previous.copy(
                        snapshot = snapshot,
                        cpuHistory = (previous.cpuHistory + snapshot.cpuAppPercent)
                            .takeLast(HISTORY_SIZE),
                        memoryHistory = (
                            previous.memoryHistory +
                                ResourceMath.percent(
                                    snapshot.memoryUsedBytes,
                                    snapshot.memoryTotalBytes,
                                )
                            ).takeLast(HISTORY_SIZE),
                        networkHistory = (
                            previous.networkHistory + snapshot.networkRxBytesPerSec.toFloat()
                            ).takeLast(HISTORY_SIZE),
                    )
                }
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    override fun onCleared() {
        stop()
        super.onCleared()
    }

    companion object {
        const val HISTORY_SIZE = 40
    }
}
