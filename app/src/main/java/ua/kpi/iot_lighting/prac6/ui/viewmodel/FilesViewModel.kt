package ua.kpi.iot_lighting.prac6.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.iot_lighting.prac6.domain.logic.EnergyAnalytics
import ua.kpi.iot_lighting.prac6.domain.logic.MeasurementAnalytics
import ua.kpi.iot_lighting.prac6.domain.logic.MeasurementExport
import ua.kpi.iot_lighting.prac6.domain.model.DatasetFormat
import ua.kpi.iot_lighting.prac6.domain.model.EnergySummary
import ua.kpi.iot_lighting.prac6.domain.model.ExportedFile
import ua.kpi.iot_lighting.prac6.domain.model.ImportedDataset
import ua.kpi.iot_lighting.prac6.domain.model.MeasurementRecord
import ua.kpi.iot_lighting.prac6.domain.repository.LightingRepository
import ua.kpi.iot_lighting.prac6.domain.repository.MeasurementFileRepository

/** Стан екрана файлів (ПЗ22). */
data class FilesUiState(
    val days: Int = EnergyAnalytics.DEFAULT_DAYS,
    val files: List<ExportedFile> = emptyList(),
    val dataset: ImportedDataset? = null,
    val summary: EnergySummary? = null,
    val isBusy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

/**
 * Експорт, імпорт і перегляд наборів вимірювань (ПЗ22).
 *
 * ViewModel не торкається ContentResolver: екран читає байти з SAF
 * і передає їх сюди. Так само репозиторій можна підмінити у тестах.
 */
class FilesViewModel(
    private val files: MeasurementFileRepository,
    lightingRepository: LightingRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(FilesUiState())
    val state: StateFlow<FilesUiState> = _state.asStateFlow()

    private val devices = lightingRepository.observeDevices()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var loadedDataset: ImportedDataset? = null
    private var loadedRecords: List<MeasurementRecord> = emptyList()

    init {
        refresh()
    }

    fun setPeriod(days: Int) {
        _state.update { it.copy(days = days) }
        // Якщо набір уже відкритий, період застосовується і до нього.
        rebuildLoadedDataset()
    }

    fun refresh() {
        viewModelScope.launch {
            runCatching { files.listFiles() }
                .onSuccess { list -> _state.update { it.copy(files = list) } }
                .onFailure { error ->
                    _state.update { it.copy(error = error.message ?: "Не вдалося прочитати список") }
                }
        }
    }

    fun export(format: DatasetFormat) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, error = null, message = null) }
            runCatching {
                val records = MeasurementExport.records(devices.value, _state.value.days)
                check(records.isNotEmpty()) { "Немає вузлів для експорту" }
                files.export(records, format, _state.value.days)
            }.onSuccess { file ->
                val list = files.listFiles()
                _state.update {
                    it.copy(
                        isBusy = false,
                        files = list,
                        message = "Збережено ${file.name} (${file.sizeBytes / 1024} КБ)",
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(isBusy = false, error = error.message ?: "Не вдалося експортувати дані")
                }
            }
        }
    }

    fun import(fileName: String, bytes: ByteArray) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, error = null, message = null) }
            runCatching { files.import(fileName, bytes) }
                .onSuccess { dataset -> applyDataset(dataset) }
                .onFailure { error ->
                    _state.update {
                        it.copy(isBusy = false, error = error.message ?: "Не вдалося прочитати файл")
                    }
                }
        }
    }

    fun openFile(file: ExportedFile) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, error = null, message = null) }
            runCatching { files.read(file) }
                .onSuccess { dataset -> applyDataset(dataset) }
                .onFailure { error ->
                    _state.update {
                        it.copy(isBusy = false, error = error.message ?: "Не вдалося відкрити файл")
                    }
                }
        }
    }

    fun deleteFile(file: ExportedFile) {
        viewModelScope.launch {
            runCatching {
                files.delete(file)
                files.listFiles()
            }.onSuccess { list ->
                _state.update {
                    it.copy(files = list, message = "Видалено ${file.name}")
                }
            }.onFailure { error ->
                _state.update { it.copy(error = error.message ?: "Не вдалося видалити файл") }
            }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    /** Показує помилку, яку екран отримав ще до звернення до репозиторію. */
    fun fail(message: String) {
        _state.update { it.copy(isBusy = false, error = message) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private fun applyDataset(dataset: ImportedDataset) {
        loadedDataset = dataset
        loadedRecords = dataset.records
        rebuildLoadedDataset()
    }

    /** Перераховує відкритий набір під вибраний період. */
    private fun rebuildLoadedDataset() {
        val dataset = loadedDataset ?: return
        val days = _state.value.days
        val filtered = MeasurementAnalytics.filterByPeriod(loadedRecords, days)
        val summary = MeasurementAnalytics.summary(filtered)
        val skipped = if (dataset.skippedRows > 0) {
            ", пропущено рядків: ${dataset.skippedRows}"
        } else {
            ""
        }
        _state.update {
            it.copy(
                isBusy = false,
                dataset = dataset.copy(records = filtered),
                summary = summary,
                message = "Імпортовано ${filtered.size} записів за $days днів$skipped",
            )
        }
    }
}
