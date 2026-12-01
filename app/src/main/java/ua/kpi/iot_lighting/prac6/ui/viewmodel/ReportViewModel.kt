package ua.kpi.iot_lighting.prac6.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.iot_lighting.prac6.domain.logic.EnergyAnalytics
import ua.kpi.iot_lighting.prac6.domain.logic.ReportGenerator
import ua.kpi.iot_lighting.prac6.domain.model.ReportData
import ua.kpi.iot_lighting.prac6.domain.model.ReportOptions
import ua.kpi.iot_lighting.prac6.domain.repository.AlertRepository
import ua.kpi.iot_lighting.prac6.domain.repository.AttachmentRepository
import ua.kpi.iot_lighting.prac6.domain.repository.LightingRepository
import java.io.File

/** Стан генерації PDF-звіту (ПЗ24). */
data class ReportUiState(
    val options: ReportOptions = ReportOptions(),
    val isGenerating: Boolean = false,
    val file: File? = null,
    val error: String? = null,
)

/**
 * Асинхронна генерація PDF (ПЗ24).
 *
 * Дані знімаються один раз на початку генерації, тому звіт відповідає
 * моменту натискання кнопки, навіть якщо мережа оновиться посередині.
 */
class ReportViewModel(
    private val lightingRepository: LightingRepository,
    private val alertsRepository: AlertRepository,
    private val attachments: AttachmentRepository,
    private val generator: ReportGenerator,
) : ViewModel() {

    private val _state = MutableStateFlow(ReportUiState())
    val state: StateFlow<ReportUiState> = _state.asStateFlow()

    fun setPeriod(days: Int) {
        _state.update { it.copy(options = it.options.copy(periodDays = days)) }
    }

    fun setSummary(enabled: Boolean) = updateOptions { it.copy(includeSummary = enabled) }
    fun setDevices(enabled: Boolean) = updateOptions { it.copy(includeDevices = enabled) }
    fun setChart(enabled: Boolean) = updateOptions { it.copy(includeChart = enabled) }
    fun setAlerts(enabled: Boolean) = updateOptions { it.copy(includeAlerts = enabled) }
    fun setAttachments(enabled: Boolean) = updateOptions { it.copy(includeAttachments = enabled) }

    fun generate() {
        if (_state.value.isGenerating) return
        viewModelScope.launch {
            _state.update { it.copy(isGenerating = true, error = null, file = null) }
            runCatching {
                val devices = lightingRepository.observeDevices().first()
                check(devices.isNotEmpty()) { "Немає вузлів для звіту" }
                val alerts = alertsRepository.observeEvents().first()
                val items = attachments.observeAll().first()
                val data = ReportData(
                    options = _state.value.options,
                    generatedAt = System.currentTimeMillis(),
                    devices = devices,
                    summary = EnergyAnalytics.summary(devices, _state.value.options.periodDays),
                    alerts = alerts,
                    attachments = items,
                    deviceNames = devices.associate { it.id to it.name },
                )
                generator.generate(data)
            }.onSuccess { file ->
                _state.update { it.copy(isGenerating = false, file = file) }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        isGenerating = false,
                        error = error.message ?: "Не вдалося створити PDF",
                    )
                }
            }
        }
    }

    fun clearResult() {
        _state.update { it.copy(file = null) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private fun updateOptions(transform: (ReportOptions) -> ReportOptions) {
        _state.update { it.copy(options = transform(it.options)) }
    }
}
