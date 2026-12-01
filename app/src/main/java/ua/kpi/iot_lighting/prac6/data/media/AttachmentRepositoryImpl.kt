package ua.kpi.iot_lighting.prac6.data.media

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import ua.kpi.iot_lighting.prac6.data.local.DeviceAttachmentDao
import ua.kpi.iot_lighting.prac6.data.local.DeviceAttachmentEntity
import ua.kpi.iot_lighting.prac6.domain.model.AttachmentKind
import ua.kpi.iot_lighting.prac6.domain.model.AttachmentRules
import ua.kpi.iot_lighting.prac6.domain.model.DeviceAttachment
import ua.kpi.iot_lighting.prac6.domain.repository.AttachmentRepository
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * Копіює вибрані фото й документи у внутрішнє сховище (ПЗ23).
 *
 * Photo Picker і SAF віддають Uri з тимчасовим доступом. Якщо лише
 * зберегти Uri, після перезапуску файл може стати недоступним, тому
 * вміст одразу копіюється в `filesDir/attachments`.
 */
class AttachmentRepositoryImpl(
    context: Context,
    private val dao: DeviceAttachmentDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : AttachmentRepository {

    private val appContext = context.applicationContext

    override fun observe(deviceId: Long): Flow<List<DeviceAttachment>> =
        dao.observeForDevice(deviceId).map { list -> list.map { it.toDomain() } }

    override fun observeAll(): Flow<List<DeviceAttachment>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun add(
        deviceId: Long,
        uri: Uri,
        displayName: String,
        mime: String,
    ): Result<DeviceAttachment> = withContext(io) {
        runCatching {
            val safeName = AttachmentRules.sanitizeName(displayName)
            val resolvedMime = mime.ifBlank { appContext.contentResolver.getType(uri).orEmpty() }
            val kind = AttachmentRules.kindFor(resolvedMime, safeName)
                ?: error("Підтримуються фотографії, PDF та DOCX")

            val dir = File(appContext.filesDir, ATTACHMENTS_DIR).apply { mkdirs() }
            val extension = safeName.substringAfterLast('.', "")
                .ifBlank { defaultExtension(kind, resolvedMime) }
            val stored = File(dir, "${UUID.randomUUID()}.$extension")

            val stream = appContext.contentResolver.openInputStream(uri)
                ?: error("Не вдалося відкрити вибраний файл")
            stream.use { input ->
                stored.outputStream().use { output -> input.copyTo(output) }
            }
            if (stored.length() == 0L) {
                stored.delete()
                error("Вибраний файл порожній")
            }
            if (stored.length() > AttachmentRules.MAX_FILE_BYTES) {
                stored.delete()
                error("Файл завеликий: максимум 20 МБ")
            }

            val entity = DeviceAttachmentEntity(
                deviceId = deviceId,
                displayName = safeName,
                storedPath = stored.absolutePath,
                mime = resolvedMime,
                sizeBytes = stored.length(),
                kind = kind.name,
                addedAt = System.currentTimeMillis(),
            )
            val id = dao.insert(entity)
            entity.copy(id = id).toDomain()
        }
    }

    override suspend fun rename(id: Long, name: String): Result<Unit> = withContext(io) {
        runCatching {
            AttachmentRules.validateName(name)?.let { error(it) }
            dao.rename(id, name.trim())
        }
    }

    override suspend fun delete(id: Long): Result<Unit> = withContext(io) {
        runCatching {
            val entity = dao.findById(id) ?: return@runCatching
            val file = File(entity.storedPath)
            val root = File(appContext.filesDir, ATTACHMENTS_DIR).canonicalFile
            if (file.canonicalFile.parentFile == root) {
                file.delete()
            }
            dao.deleteById(id)
        }
    }

    private fun defaultExtension(kind: AttachmentKind, mime: String): String {
        val normalized = mime.lowercase(Locale.ROOT)
        return when {
            normalized == "application/pdf" -> "pdf"
            normalized.contains("wordprocessingml") -> "docx"
            normalized == "image/png" -> "png"
            normalized == "image/webp" -> "webp"
            kind == AttachmentKind.PHOTO -> "jpg"
            else -> "bin"
        }
    }

    private fun DeviceAttachmentEntity.toDomain() = DeviceAttachment(
        id = id,
        deviceId = deviceId,
        displayName = displayName,
        storedPath = storedPath,
        mime = mime,
        sizeBytes = sizeBytes,
        kind = runCatching { AttachmentKind.valueOf(kind) }.getOrDefault(AttachmentKind.DOCUMENT),
        addedAt = addedAt,
    )

    companion object {
        const val ATTACHMENTS_DIR = "attachments"
    }
}
