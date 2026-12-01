package ua.kpi.iot_lighting.prac6.domain.model

import java.util.Locale

/** Тип вкладення світильника (ПЗ23). */
enum class AttachmentKind {
    PHOTO,
    DOCUMENT,
}

/** Сортування списку вкладень (ПЗ23). */
enum class AttachmentSort(val label: String) {
    DATE_DESC("Спочатку нові"),
    NAME_ASC("Назва (А-Я)"),
    KIND("Спочатку фото"),
}

/** Файл, прикріплений до світильника. */
data class DeviceAttachment(
    val id: Long,
    val deviceId: Long,
    val displayName: String,
    val storedPath: String,
    val mime: String,
    val sizeBytes: Long,
    val kind: AttachmentKind,
    val addedAt: Long,
)

/**
 * Правила для вкладень (ПЗ23).
 *
 * Чисті функції без Android: їх можна перевірити юніт-тестами, а екран
 * і репозиторій користуються однаковою логікою фільтра й перевірки назв.
 */
object AttachmentRules {

    private val photoExtensions = setOf("jpg", "jpeg", "png", "webp", "heic", "heif")
    private val documentExtensions = setOf("pdf", "docx", "doc")

    const val MAX_NAME_LENGTH = 80
    const val MAX_FILE_BYTES = 20L * 1024 * 1024

    /** Визначає тип за MIME, а якщо він порожній — за розширенням. */
    fun kindFor(mime: String, fileName: String): AttachmentKind? {
        val normalized = mime.lowercase(Locale.ROOT)
        when {
            normalized.startsWith("image/") -> return AttachmentKind.PHOTO
            normalized == "application/pdf" -> return AttachmentKind.DOCUMENT
            normalized.contains("wordprocessingml") -> return AttachmentKind.DOCUMENT
            normalized == "application/msword" -> return AttachmentKind.DOCUMENT
        }
        val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (extension) {
            in photoExtensions -> AttachmentKind.PHOTO
            in documentExtensions -> AttachmentKind.DOCUMENT
            else -> null
        }
    }

    /** Прибирає шлях, залишаючи лише ім'я файлу. */
    fun sanitizeName(fileName: String): String {
        val base = fileName.substringAfterLast('/').substringAfterLast('\\').trim()
        return base.ifBlank { "file" }.take(MAX_NAME_LENGTH)
    }

    /** Повертає текст помилки для нової назви або null, якщо назва коректна. */
    fun validateName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Назва не може бути порожньою"
            trimmed.length > MAX_NAME_LENGTH -> "Назва задовга, максимум $MAX_NAME_LENGTH символів"
            trimmed.any { it == '/' || it == '\\' } -> "Назва не може містити / або \\"
            else -> null
        }
    }

    fun filterAndSort(
        items: List<DeviceAttachment>,
        kind: AttachmentKind?,
        sort: AttachmentSort,
    ): List<DeviceAttachment> {
        val filtered = if (kind == null) items else items.filter { it.kind == kind }
        return when (sort) {
            AttachmentSort.DATE_DESC -> filtered.sortedByDescending { it.addedAt }
            AttachmentSort.NAME_ASC -> filtered.sortedBy { it.displayName.lowercase(Locale.ROOT) }
            AttachmentSort.KIND -> filtered.sortedWith(
                compareBy<DeviceAttachment> { it.kind.ordinal }.thenByDescending { it.addedAt },
            )
        }
    }

    fun formatSize(bytes: Long): String = when {
        bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f МБ", bytes / 1024.0 / 1024.0)
        bytes >= 1024 -> String.format(Locale.US, "%.1f КБ", bytes / 1024.0)
        else -> "$bytes Б"
    }
}
