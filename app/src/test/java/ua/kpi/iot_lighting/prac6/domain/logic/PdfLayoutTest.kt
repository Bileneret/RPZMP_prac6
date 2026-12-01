package ua.kpi.iot_lighting.prac6.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfLayoutTest {

    private val measure: (String) -> Float = { it.length * 10f }

    @Test
    fun `wrap splits text by words when pairs do not fit`() {
        val lines = PdfLayout.wrapText("aa bb cc", 25f, measure)

        assertEquals(listOf("aa", "bb", "cc"), lines)
    }

    @Test
    fun `wrap keeps words together when they fit`() {
        val lines = PdfLayout.wrapText("aa bb cc", 60f, measure)

        assertEquals(listOf("aa bb", "cc"), lines)
    }

    @Test
    fun `wrap hard splits a word longer than width`() {
        val lines = PdfLayout.wrapText("aaaaaaaa", 30f, measure)

        assertEquals(listOf("aaa", "aaa", "aa"), lines)
        assertEquals("aaaaaaaa", lines.joinToString(""))
    }

    @Test
    fun `empty text gives no lines`() {
        assertTrue(PdfLayout.wrapText("   ", 100f, measure).isEmpty())
    }

    @Test
    fun `ellipsize keeps short text unchanged`() {
        assertEquals("aa", PdfLayout.ellipsize("aa", 30f, measure))
    }

    @Test
    fun `ellipsize cuts long text with ellipsis`() {
        val result = PdfLayout.ellipsize("aaaaaaaa", 30f, measure)

        assertTrue(result.endsWith("…"))
        assertTrue(measure(result) <= 30f)
        assertEquals("aa…", result)
    }

    @Test
    fun `rows per page is positive`() {
        assertTrue(PdfLayout.rowsPerPage() > 20)
    }
}
