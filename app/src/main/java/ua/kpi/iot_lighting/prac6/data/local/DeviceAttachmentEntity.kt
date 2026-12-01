package ua.kpi.iot_lighting.prac6.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Вкладення світильника (ПЗ23): фото або документ.
 *
 * Сам файл лежить у `filesDir/attachments`, а таблиця зберігає лише
 * метадані та шлях. Так база не роздувається від фотографій.
 */
@Entity(
    tableName = "device_attachment",
    indices = [Index("deviceId")],
)
data class DeviceAttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: Long,
    val displayName: String,
    val storedPath: String,
    val mime: String,
    val sizeBytes: Long,
    val kind: String,
    val addedAt: Long,
)
