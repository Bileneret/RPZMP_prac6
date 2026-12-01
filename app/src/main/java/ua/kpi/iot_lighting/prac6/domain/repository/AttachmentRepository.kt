package ua.kpi.iot_lighting.prac6.domain.repository

import android.net.Uri
import kotlinx.coroutines.flow.Flow
import ua.kpi.iot_lighting.prac6.domain.model.DeviceAttachment

/**
 * Вкладення світильників (ПЗ23).
 *
 * Uri з'являється лише на вході: репозиторій одразу копіює файл
 * у приватну теку, тому подальша робота не залежить від дозволів
 * і доступності початкового документа.
 */
interface AttachmentRepository {

    fun observe(deviceId: Long): Flow<List<DeviceAttachment>>

    /** Усі вкладення мережі для PDF-звіту. */
    fun observeAll(): Flow<List<DeviceAttachment>>

    suspend fun add(
        deviceId: Long,
        uri: Uri,
        displayName: String,
        mime: String,
    ): Result<DeviceAttachment>

    suspend fun rename(id: Long, name: String): Result<Unit>

    suspend fun delete(id: Long): Result<Unit>
}
