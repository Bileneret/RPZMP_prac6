package ua.kpi.iot_lighting.prac6.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.iot_lighting.prac6.domain.model.AttachmentKind
import ua.kpi.iot_lighting.prac6.domain.model.AttachmentRules
import ua.kpi.iot_lighting.prac6.domain.model.AttachmentSort
import ua.kpi.iot_lighting.prac6.domain.model.DeviceAttachment
import ua.kpi.iot_lighting.prac6.domain.repository.AttachmentRepository
import ua.kpi.iot_lighting.prac6.domain.repository.LightingRepository

/** Стан екрана вкладень світильника (ПЗ23). */
data class MediaUiState(
    val deviceName: String = "",
    val attachments: List<DeviceAttachment> = emptyList(),
    val kind: AttachmentKind? = null,
    val sort: AttachmentSort = AttachmentSort.DATE_DESC,
    val isBusy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
) {
    val photos: List<DeviceAttachment> get() = attachments.filter { it.kind == AttachmentKind.PHOTO }
    val documents: List<DeviceAttachment> get() = attachments.filter { it.kind == AttachmentKind.DOCUMENT }
}

private data class MediaExtras(
    val kind: AttachmentKind? = null,
    val sort: AttachmentSort = AttachmentSort.DATE_DESC,
    val isBusy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

/**
 * Фото й документи одного світильника (ПЗ23).
 *
 * Вкладення приходять потоком із Room, тому після додавання, перейменування
 * чи видалення список оновлюється без ручного перезапиту.
 */
class MediaViewModel(
    private val deviceId: Long,
    private val attachments: AttachmentRepository,
    lightingRepository: LightingRepository,
) : ViewModel() {

    private val extras = MutableStateFlow(MediaExtras())

    private val deviceName = lightingRepository.observeDevices().map { devices ->
        devices.firstOrNull { it.id == deviceId }?.name.orEmpty()
    }

    val state: StateFlow<MediaUiState> = combine(
        attachments.observe(deviceId),
        extras,
        deviceName,
    ) { items, extra, name ->
        MediaUiState(
            deviceName = name,
            attachments = AttachmentRules.filterAndSort(items, extra.kind, extra.sort),
            kind = extra.kind,
            sort = extra.sort,
            isBusy = extra.isBusy,
            message = extra.message,
            error = extra.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MediaUiState())

    fun setKind(kind: AttachmentKind?) {
        extras.update { it.copy(kind = kind) }
    }

    fun setSort(sort: AttachmentSort) {
        extras.update { it.copy(sort = sort) }
    }

    fun add(uri: Uri, displayName: String, mime: String) {
        viewModelScope.launch {
            extras.update { it.copy(isBusy = true, error = null, message = null) }
            attachments.add(deviceId, uri, displayName, mime)
                .onSuccess { attachment ->
                    extras.update {
                        it.copy(isBusy = false, message = "Додано ${attachment.displayName}")
                    }
                }
                .onFailure { error ->
                    extras.update {
                        it.copy(isBusy = false, error = error.message ?: "Не вдалося додати файл")
                    }
                }
        }
    }

    fun rename(id: Long, name: String) {
        viewModelScope.launch {
            attachments.rename(id, name)
                .onSuccess {
                    extras.update { it.copy(message = "Назву змінено") }
                }
                .onFailure { error ->
                    extras.update { it.copy(error = error.message ?: "Не вдалося перейменувати файл") }
                }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            attachments.delete(id)
                .onSuccess {
                    extras.update { it.copy(message = "Вкладення видалено") }
                }
                .onFailure { error ->
                    extras.update { it.copy(error = error.message ?: "Не вдалося видалити файл") }
                }
        }
    }

    fun clearMessage() {
        extras.update { it.copy(message = null) }
    }

    fun clearError() {
        extras.update { it.copy(error = null) }
    }
}
