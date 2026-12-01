package ua.kpi.iot_lighting.prac6.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceAttachmentDao {

    @Query("SELECT * FROM device_attachment WHERE deviceId = :deviceId ORDER BY addedAt DESC")
    fun observeForDevice(deviceId: Long): Flow<List<DeviceAttachmentEntity>>

    @Query("SELECT * FROM device_attachment ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<DeviceAttachmentEntity>>

    @Insert
    suspend fun insert(entity: DeviceAttachmentEntity): Long

    @Query("SELECT * FROM device_attachment WHERE id = :id")
    suspend fun findById(id: Long): DeviceAttachmentEntity?

    @Query("UPDATE device_attachment SET displayName = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM device_attachment WHERE id = :id")
    suspend fun deleteById(id: Long)
}
