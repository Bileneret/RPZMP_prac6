package ua.kpi.iot_lighting.prac6.domain.logic

import ua.kpi.iot_lighting.prac6.domain.model.ReportData
import java.io.File

/**
 * Розкладка PDF-звіту (ПЗ24).
 *
 * PdfDocument не переносить текст і не ділить таблиці на сторінки,
 * тому ці правила винесені в чисті функції й перевіряються тестами.
 */
object PdfLayout {

    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842
    const val MARGIN = 48f
    const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
    const val HEADER_HEIGHT = 26f
    const val FOOTER_HEIGHT = 26f
    const val LINE_HEIGHT = 15f
    const val ROW_HEIGHT = 16f

    /** Ділить текст на рядки, що вміщуються у [maxWidth]. */
    fun wrapText(
        text: String,
        maxWidth: Float,
        measure: (String) -> Float,
    ): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = ""

        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (measure(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines += current
                var rest = word
                while (rest.isNotEmpty() && measure(rest) > maxWidth) {
                    var cut = rest.length
                    while (cut > 1 && measure(rest.substring(0, cut)) > maxWidth) cut--
                    lines += rest.substring(0, cut)
                    rest = rest.substring(cut)
                }
                current = rest
            }
        }
        if (current.isNotEmpty()) lines += current
        return lines
    }

    /** Обрізає довгий текст і додає трикрапку. */
    fun ellipsize(
        text: String,
        maxWidth: Float,
        measure: (String) -> Float,
    ): String {
        if (measure(text) <= maxWidth) return text
        var cut = text.length
        while (cut > 1 && measure(text.substring(0, cut) + "…") > maxWidth) cut--
        return text.substring(0, cut) + "…"
    }

    /** Скільки рядків таблиці вміщується між верхнім і нижнім полем. */
    fun rowsPerPage(rowHeight: Float = ROW_HEIGHT): Int {
        val usable = PAGE_HEIGHT - 2 * MARGIN - HEADER_HEIGHT - FOOTER_HEIGHT
        return (usable / rowHeight).toInt().coerceAtLeast(1)
    }
}

/**
 * Генератор звіту. Інтерфейс відділяє ViewModel від Android-графіки,
 * тому в юніт-тестах достатньо підставити фейкову реалізацію.
 */
interface ReportGenerator {
    suspend fun generate(data: ReportData): File
}
