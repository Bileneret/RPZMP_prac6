package ua.kpi.iot_lighting.prac6.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceAttachmentDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: DeviceAttachmentDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.deviceAttachmentDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun entity(
        deviceId: Long = 1,
        name: String = "photo.png",
        addedAt: Long = 100,
    ) = DeviceAttachmentEntity(
        deviceId = deviceId,
        displayName = name,
        storedPath = "/tmp/$name",
        mime = "image/png",
        sizeBytes = 2048,
        kind = "PHOTO",
        addedAt = addedAt,
    )

    @Test
    fun insertIsVisibleInFlow() = runBlocking {
        val id = dao.insert(entity())

        val items = dao.observeForDevice(1).first()

        assertEquals(1, items.size)
        assertEquals(id, items.single().id)
        assertEquals("photo.png", items.single().displayName)
    }

    @Test
    fun observeAllReturnsEveryDevice() = runBlocking {
        dao.insert(entity(deviceId = 1, name = "a.png", addedAt = 10))
        dao.insert(entity(deviceId = 2, name = "b.pdf", addedAt = 20))

        val all = dao.observeAll().first()

        assertEquals(2, all.size)
        assertEquals("b.pdf", all.first().displayName)
    }

    @Test
    fun renameChangesDisplayName() = runBlocking {
        val id = dao.insert(entity())

        dao.rename(id, "нова назва.png")

        assertEquals("нова назва.png", dao.findById(id)?.displayName)
    }

    @Test
    fun deleteRemovesRow() = runBlocking {
        val id = dao.insert(entity())

        dao.deleteById(id)

        assertTrue(dao.observeForDevice(1).first().isEmpty())
    }

    @Test
    fun devicesAreSeparated() = runBlocking {
        dao.insert(entity(deviceId = 1))
        dao.insert(entity(deviceId = 2))

        assertEquals(1, dao.observeForDevice(1).first().size)
        assertEquals(1, dao.observeForDevice(2).first().size)
    }
}
