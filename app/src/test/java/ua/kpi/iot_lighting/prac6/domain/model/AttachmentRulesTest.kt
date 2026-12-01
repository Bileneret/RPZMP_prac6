package ua.kpi.iot_lighting.prac6.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttachmentRulesTest {

    private fun attachment(
        id: Long,
        name: String,
        kind: AttachmentKind,
        addedAt: Long,
    ) = DeviceAttachment(
        id = id,
        deviceId = 1,
        displayName = name,
        storedPath = "/tmp/$name",
        mime = if (kind == AttachmentKind.PHOTO) "image/jpeg" else "application/pdf",
        sizeBytes = 1024,
        kind = kind,
        addedAt = addedAt,
    )

    @Test
    fun `photo detected by mime`() {
        assertEquals(AttachmentKind.PHOTO, AttachmentRules.kindFor("image/jpeg", "file.bin"))
        assertEquals(AttachmentKind.PHOTO, AttachmentRules.kindFor("image/heic", "file"))
    }

    @Test
    fun `document detected by mime`() {
        assertEquals(AttachmentKind.DOCUMENT, AttachmentRules.kindFor("application/pdf", "x"))
        assertEquals(
            AttachmentKind.DOCUMENT,
            AttachmentRules.kindFor(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "x",
            ),
        )
    }

    @Test
    fun `extension used when mime is empty`() {
        assertEquals(AttachmentKind.PHOTO, AttachmentRules.kindFor("", "IMG_001.JPG"))
        assertEquals(AttachmentKind.DOCUMENT, AttachmentRules.kindFor("", "акт.pdf"))
        assertEquals(AttachmentKind.DOCUMENT, AttachmentRules.kindFor("", "схема.docx"))
    }

    @Test
    fun `unsupported file is rejected`() {
        assertNull(AttachmentRules.kindFor("application/zip", "archive.zip"))
        assertNull(AttachmentRules.kindFor("", "notes.txt"))
    }

    @Test
    fun `sanitize removes path and limits length`() {
        assertEquals("photo.jpg", AttachmentRules.sanitizeName("content://media/photo.jpg"))
        assertEquals("act.pdf", AttachmentRules.sanitizeName("C:\\docs\\act.pdf"))
        assertEquals("file", AttachmentRules.sanitizeName("   "))
        assertEquals(80, AttachmentRules.sanitizeName("a".repeat(120)).length)
    }

    @Test
    fun `name validation reports problems`() {
        assertTrue(AttachmentRules.validateName("")!!.contains("порожньою"))
        assertTrue(AttachmentRules.validateName("a".repeat(81))!!.contains("задовга"))
        assertTrue(AttachmentRules.validateName("a/b")!!.contains("не може містити"))
        assertNull(AttachmentRules.validateName("Нормальна назва.pdf"))
    }

    @Test
    fun `filter by kind works`() {
        val items = listOf(
            attachment(1, "photo.jpg", AttachmentKind.PHOTO, 10),
            attachment(2, "act.pdf", AttachmentKind.DOCUMENT, 20),
        )

        val photos = AttachmentRules.filterAndSort(items, AttachmentKind.PHOTO, AttachmentSort.DATE_DESC)

        assertEquals(listOf("photo.jpg"), photos.map { it.displayName })
    }

    @Test
    fun `sort by date puts newest first`() {
        val items = listOf(
            attachment(1, "old.jpg", AttachmentKind.PHOTO, 10),
            attachment(2, "new.jpg", AttachmentKind.PHOTO, 30),
        )

        val sorted = AttachmentRules.filterAndSort(items, null, AttachmentSort.DATE_DESC)

        assertEquals(listOf("new.jpg", "old.jpg"), sorted.map { it.displayName })
    }

    @Test
    fun `sort by name ignores case`() {
        val items = listOf(
            attachment(1, "beta.jpg", AttachmentKind.PHOTO, 10),
            attachment(2, "Alpha.jpg", AttachmentKind.PHOTO, 20),
        )

        val sorted = AttachmentRules.filterAndSort(items, null, AttachmentSort.NAME_ASC)

        assertEquals(listOf("Alpha.jpg", "beta.jpg"), sorted.map { it.displayName })
    }

    @Test
    fun `sort by kind puts photos first`() {
        val items = listOf(
            attachment(1, "act.pdf", AttachmentKind.DOCUMENT, 30),
            attachment(2, "photo.jpg", AttachmentKind.PHOTO, 10),
        )

        val sorted = AttachmentRules.filterAndSort(items, null, AttachmentSort.KIND)

        assertEquals(AttachmentKind.PHOTO, sorted.first().kind)
    }

    @Test
    fun `size formatting uses kilobytes and megabytes`() {
        assertEquals("512 Б", AttachmentRules.formatSize(512))
        assertEquals("2.0 КБ", AttachmentRules.formatSize(2048))
        assertEquals("3.0 МБ", AttachmentRules.formatSize(3L * 1024 * 1024))
    }
}
