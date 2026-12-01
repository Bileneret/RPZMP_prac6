package ua.kpi.iot_lighting.prac6.data.media

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ua.kpi.iot_lighting.prac6.data.local.AppDatabase
import ua.kpi.iot_lighting.prac6.domain.model.AttachmentKind

@RunWith(AndroidJUnit4::class)
class AttachmentRepositoryImplTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: AttachmentRepositoryImpl

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AttachmentRepositoryImpl(context, database.deviceAttachmentDao())
    }

    @After
    fun tearDown() {
        database.close()
        File(context.filesDir, AttachmentRepositoryImpl.ATTACHMENTS_DIR)
            .deleteRecursively()
    }

    private fun pngFile(name: String = "photo.png"): File {
        val file = File(context.cacheDir, name)
        // Мінімальний набір байтів: репозиторій перевіряє розмір, не вміст.
        file.writeBytes(ByteArray(64) { it.toByte() })
        return file
    }

    @Test
    fun addCopiesFileAndStoresMetadata() = runBlocking {
        val source = pngFile()

        val result = repository.add(1L, Uri.fromFile(source), "photo.png", "image/png")

        val attachment = result.getOrThrow()
        assertEquals(AttachmentKind.PHOTO, attachment.kind)
        assertEquals(1L, attachment.deviceId)
        assertTrue(File(attachment.storedPath).exists())
        assertEquals(64L, attachment.sizeBytes)
        assertEquals(1, repository.observe(1L).first().size)
    }

    @Test
    fun unsupportedMimeIsRejected() = runBlocking {
        val source = File(context.cacheDir, "archive.zip").apply { writeBytes(ByteArray(10)) }

        val result = repository.add(1L, Uri.fromFile(source), "archive.zip", "application/zip")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()!!.message!!.contains("Підтримуються"))
    }

    @Test
    fun renameUpdatesName() = runBlocking {
        val attachment = repository.add(
            1L,
            Uri.fromFile(pngFile()),
            "photo.png",
            "image/png",
        ).getOrThrow()

        repository.rename(attachment.id, "огляд.png").getOrThrow()

        assertEquals("огляд.png", repository.observe(1L).first().single().displayName)
    }

    @Test
    fun renameRejectsEmptyName() = runBlocking {
        val attachment = repository.add(
            1L,
            Uri.fromFile(pngFile()),
            "photo.png",
            "image/png",
        ).getOrThrow()

        val result = repository.rename(attachment.id, "   ")

        assertTrue(result.isFailure)
    }

    @Test
    fun deleteRemovesFileAndRow() = runBlocking {
        val attachment = repository.add(
            1L,
            Uri.fromFile(pngFile()),
            "photo.png",
            "image/png",
        ).getOrThrow()
        val stored = File(attachment.storedPath)

        repository.delete(attachment.id).getOrThrow()

        assertFalse(stored.exists())
        assertTrue(repository.observe(1L).first().isEmpty())
    }
}
