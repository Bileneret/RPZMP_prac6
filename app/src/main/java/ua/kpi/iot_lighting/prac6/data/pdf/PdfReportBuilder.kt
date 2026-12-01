package ua.kpi.iot_lighting.prac6.data.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ua.kpi.iot_lighting.prac6.domain.logic.PdfLayout
import ua.kpi.iot_lighting.prac6.domain.logic.ReportGenerator
import ua.kpi.iot_lighting.prac6.domain.model.AlertEvent
import ua.kpi.iot_lighting.prac6.domain.model.DeviceAttachment
import ua.kpi.iot_lighting.prac6.domain.model.EnergySummary
import ua.kpi.iot_lighting.prac6.domain.model.LightDevice
import ua.kpi.iot_lighting.prac6.domain.model.ReportData
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Багатосторінковий PDF-звіт на штатному PdfDocument (ПЗ24).
 *
 * iText у проєкті не використовується: PdfDocument входить у платформу,
 * не додає мегабайтів до APK і коректно малює кирилицю системними
 * шрифтами. Розкладка, переноси й пагінація виконуються вручну.
 */
class PdfReportBuilder(
    context: Context,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ReportGenerator {

    private val appContext = context.applicationContext

    override suspend fun generate(data: ReportData): File = withContext(io) {
        val directory = File(appContext.filesDir, REPORTS_DIR).apply { mkdirs() }
        val file = File(directory, "lighting_report_${stamp()}.pdf")
        val session = Session(data)
        try {
            session.render()
            file.outputStream().use { output -> session.document.writeTo(output) }
        } finally {
            session.document.close()
        }
        file
    }

    private inner class Session(private val data: ReportData) {
        val document = PdfDocument()

        private lateinit var page: PdfDocument.Page
        private lateinit var canvas: Canvas
        private var pageNumber = 0
        private var cursorY = 0f

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        private val boldTypeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        private val regularTypeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)

        fun render() {
            newPage()
            drawTitleBlock()
            if (data.options.includeSummary) drawSummary()
            if (data.options.includeDevices) drawDevices()
            if (data.options.includeChart) drawChart()
            if (data.options.includeAlerts) drawAlerts()
            if (data.options.includeAttachments) drawAttachments()
            finishPage()
        }

        private fun newPage() {
            if (pageNumber > 0) finishPage()
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(
                PdfLayout.PAGE_WIDTH,
                PdfLayout.PAGE_HEIGHT,
                pageNumber,
            ).create()
            page = document.startPage(info)
            canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            drawHeader()
            cursorY = PdfLayout.MARGIN + PdfLayout.HEADER_HEIGHT
        }

        private fun finishPage() {
            drawFooter()
            document.finishPage(page)
        }

        private fun ensureSpace(height: Float) {
            if (cursorY + height > PdfLayout.PAGE_HEIGHT - PdfLayout.MARGIN - PdfLayout.FOOTER_HEIGHT) {
                newPage()
            }
        }

        private fun drawHeader() {
            paint.typeface = boldTypeface
            paint.textSize = 9f
            paint.color = Color.rgb(120, 120, 120)
            canvas.drawText("IoT Lighting · звіт про стан мережі", PdfLayout.MARGIN, PdfLayout.MARGIN - 12f, paint)
            val right = "Варіант 13"
            canvas.drawText(
                right,
                PdfLayout.PAGE_WIDTH - PdfLayout.MARGIN - paint.measureText(right),
                PdfLayout.MARGIN - 12f,
                paint,
            )
            paint.color = Color.BLACK
        }

        private fun drawFooter() {
            paint.typeface = regularTypeface
            paint.textSize = 9f
            paint.color = Color.rgb(120, 120, 120)
            val text = "Сторінка $pageNumber"
            canvas.drawText(
                text,
                (PdfLayout.PAGE_WIDTH - paint.measureText(text)) / 2f,
                PdfLayout.PAGE_HEIGHT - PdfLayout.MARGIN + 18f,
                paint,
            )
            paint.color = Color.BLACK
        }

        private fun drawTitleBlock() {
            paint.typeface = boldTypeface
            paint.textSize = 20f
            paint.color = Color.BLACK
            val title = "ЗВІТ ПРО СТАН МЕРЕЖІ ОСВІТЛЕННЯ"
            val titleWidth = paint.measureText(title)
            if (titleWidth <= PdfLayout.CONTENT_WIDTH) {
                canvas.drawText(title, PdfLayout.MARGIN, cursorY + 20f, paint)
                cursorY += 30f
            } else {
                writeParagraph(title, size = 20f, bold = true)
            }

            paint.typeface = regularTypeface
            paint.textSize = 11f
            paint.color = Color.rgb(90, 90, 90)
            canvas.drawText(
                "Система освітлення з IoT · навчальний проєкт КПІ ім. Ігоря Сікорського",
                PdfLayout.MARGIN,
                cursorY + 10f,
                paint,
            )
            cursorY += 22f
            paint.color = Color.BLACK

            val devices = data.devices
            val powered = devices.count { it.isPoweredOn }
            val powerW = devices.sumOf { it.powerW }
            val rows = listOf(
                "Період" to "${data.options.periodDays} днів",
                "Сформовано" to formatDateTime(data.generatedAt),
                "Вузлів" to "${devices.size}, увімкнено $powered",
                "Сумарна потужність" to "$powerW Вт",
                "Споживання за період" to String.format(LOCALE, "%.1f кВт·год", data.summary.totalKwh),
                "Подій у журналі" to "${data.alerts.size}",
                "Вкладень" to "${data.attachments.size}",
            )
            rows.forEach { (label, value) ->
                ensureSpace(PdfLayout.ROW_HEIGHT)
                paint.typeface = regularTypeface
                paint.textSize = 10f
                canvas.drawText(label, PdfLayout.MARGIN, cursorY + 11f, paint)
                paint.typeface = boldTypeface
                val valueText = PdfLayout.ellipsize(
                    value,
                    PdfLayout.CONTENT_WIDTH - 150f,
                ) { paint.measureText(it) }
                canvas.drawText(valueText, PdfLayout.MARGIN + 150f, cursorY + 11f, paint)
                cursorY += PdfLayout.ROW_HEIGHT
            }
            cursorY += 8f
        }

        private fun drawSummary() {
            sectionTitle("1. Зведені показники")
            val summary = data.summary
            val lines = listOf(
                "Днів у періоді: ${summary.days}",
                "Загальне споживання: ${formatKwh(summary.totalKwh)}",
                "Середнє за добу: ${formatKwh(summary.averageKwh)}",
                "Пікове значення: ${formatKwh(summary.peakKwh)}" +
                    (summary.peakDate?.let { " (${formatDate(it)})" } ?: ""),
                "Зон у мережі: ${summary.zones.size}",
            )
            lines.forEach { line ->
                writeParagraph("• $line", size = 10.5f)
            }
            if (summary.zones.isNotEmpty()) {
                cursorY += 4f
                writeParagraph(
                    "Розподіл за зонами: " + summary.zones.joinToString(", ") {
                        "${it.zone} — ${formatKwh(it.kwh)}"
                    },
                    size = 10f,
                )
            }
            cursorY += 10f
        }

        private fun drawDevices() {
            sectionTitle("2. Вузли освітлення")
            val columns = listOf(
                Column("Назва", 250f),
                Column("Зона", 105f),
                Column("Потужність", 80f),
                Column("Стан", 64f),
            )
            drawTableHeader(columns)
            data.devices.forEach { device ->
                ensureSpace(PdfLayout.ROW_HEIGHT)
                drawTableRow(
                    columns,
                    listOf(
                        device.name,
                        device.zone,
                        "${device.powerW} Вт",
                        if (device.isPoweredOn) "увімкнено" else "вимкнено",
                    ),
                )
            }
            cursorY += 10f
        }

        private fun drawChart() {
            sectionTitle("3. Динаміка споживання")
            val summary = data.summary
            if (summary.points.isEmpty()) {
                writeParagraph("Немає даних для побудови графіка.", size = 10f)
                return
            }
            ensureSpace(190f)
            val chartLeft = PdfLayout.MARGIN + 34f
            val chartRight = PdfLayout.PAGE_WIDTH - PdfLayout.MARGIN
            val chartTop = cursorY + 8f
            val chartBottom = cursorY + 160f
            val chartWidth = chartRight - chartLeft
            val chartHeight = chartBottom - chartTop
            val maxValue = (summary.points.maxOf { it.kwh }).coerceAtLeast(1.0).toFloat()

            paint.color = Color.rgb(200, 200, 200)
            paint.strokeWidth = 0.7f
            for (step in 0..4) {
                val y = chartBottom - chartHeight * step / 4f
                canvas.drawLine(chartLeft, y, chartRight, y, paint)
                paint.textSize = 8f
                paint.color = Color.rgb(120, 120, 120)
                canvas.drawText(
                    String.format(LOCALE, "%.0f", maxValue * step / 4f),
                    PdfLayout.MARGIN,
                    y + 3f,
                    paint,
                )
                paint.color = Color.rgb(200, 200, 200)
            }

            val bars = summary.points.size
            val gap = chartWidth / (bars * 3f)
            val barWidth = (chartWidth - gap * (bars + 1)) / bars
            paint.color = Color.rgb(194, 112, 10)
            summary.points.forEachIndexed { index, point ->
                val height = (point.kwh / maxValue * chartHeight).toFloat()
                val left = chartLeft + gap + index * (barWidth + gap)
                canvas.drawRect(
                    left,
                    chartBottom - height,
                    left + barWidth,
                    chartBottom,
                    paint,
                )
            }

            paint.color = Color.BLACK
            paint.textSize = 7.5f
            val labelStep = (bars / 6).coerceAtLeast(1)
            summary.points.forEachIndexed { index, point ->
                if (index % labelStep == 0) {
                    canvas.drawText(
                        formatShortDate(point.date),
                        chartLeft + gap + index * (barWidth + gap),
                        chartBottom + 12f,
                        paint,
                    )
                }
            }
            cursorY = chartBottom + 22f
            writeParagraph(
                "Стовпчики — добове споживання мережі; значення детерміновані моделлю " +
                    "потужності вузлів і тривалості роботи.",
                size = 8.5f,
            )
            cursorY += 8f
        }

        private fun drawAlerts() {
            sectionTitle("4. Журнал подій")
            if (data.alerts.isEmpty()) {
                writeParagraph("Журнал порожній.", size = 10f)
                return
            }
            val columns = listOf(
                Column("Дата", 86f),
                Column("Рівень", 64f),
                Column("Подія", 349f),
            )
            drawTableHeader(columns)
            data.alerts.take(40).forEach { event ->
                ensureSpace(PdfLayout.ROW_HEIGHT)
                drawTableRow(
                    columns,
                    listOf(
                        formatDateTime(event.createdAt),
                        event.level.name.lowercase(LOCALE),
                        event.title,
                    ),
                )
            }
            cursorY += 10f
        }

        private fun drawAttachments() {
            sectionTitle("5. Вкладення вузлів")
            if (data.attachments.isEmpty()) {
                writeParagraph("Вкладень немає.", size = 10f)
                return
            }
            val columns = listOf(
                Column("Файл", 200f),
                Column("Тип", 66f),
                Column("Розмір", 62f),
                Column("Вузол", 171f),
            )
            drawTableHeader(columns)
            data.attachments.take(40).forEach { attachment ->
                ensureSpace(PdfLayout.ROW_HEIGHT)
                drawTableRow(columns, attachmentCells(attachment))
            }
            cursorY += 10f
        }

        private fun attachmentCells(attachment: DeviceAttachment): List<String> = listOf(
            attachment.displayName,
            if (attachment.kind.name == "PHOTO") "фото" else "документ",
            formatSize(attachment.sizeBytes),
            data.deviceNames[attachment.deviceId] ?: "#${attachment.deviceId}",
        )

        private fun sectionTitle(text: String) {
            ensureSpace(34f)
            cursorY += 8f
            paint.typeface = boldTypeface
            paint.textSize = 14f
            paint.color = Color.rgb(20, 24, 29)
            canvas.drawText(text, PdfLayout.MARGIN, cursorY + 12f, paint)
            cursorY += 20f
            paint.color = Color.BLACK
            paint.strokeWidth = 0.8f
            canvas.drawLine(
                PdfLayout.MARGIN,
                cursorY,
                PdfLayout.PAGE_WIDTH - PdfLayout.MARGIN,
                cursorY,
                paint,
            )
            cursorY += 6f
        }

        private fun writeParagraph(text: String, size: Float, bold: Boolean = false) {
            paint.typeface = if (bold) boldTypeface else regularTypeface
            paint.textSize = size
            val lines = PdfLayout.wrapText(text, PdfLayout.CONTENT_WIDTH) {
                paint.measureText(it)
            }
            lines.forEach { line ->
                ensureSpace(PdfLayout.LINE_HEIGHT)
                canvas.drawText(line, PdfLayout.MARGIN, cursorY + 11f, paint)
                cursorY += PdfLayout.LINE_HEIGHT
            }
        }

        private fun drawTableHeader(columns: List<Column>) {
            ensureSpace(PdfLayout.ROW_HEIGHT + 4f)
            paint.color = Color.rgb(235, 237, 241)
            canvas.drawRect(
                PdfLayout.MARGIN,
                cursorY,
                PdfLayout.PAGE_WIDTH - PdfLayout.MARGIN,
                cursorY + PdfLayout.ROW_HEIGHT,
                paint,
            )
            paint.color = Color.BLACK
            paint.typeface = boldTypeface
            paint.textSize = 8.5f
            var x = PdfLayout.MARGIN + 4f
            columns.forEach { column ->
                canvas.drawText(
                    PdfLayout.ellipsize(column.title, column.width - 8f) { paint.measureText(it) },
                    x,
                    cursorY + 11f,
                    paint,
                )
                x += column.width
            }
            cursorY += PdfLayout.ROW_HEIGHT
            paint.typeface = regularTypeface
        }

        private fun drawTableRow(columns: List<Column>, values: List<String>) {
            paint.textSize = 8.5f
            var x = PdfLayout.MARGIN + 4f
            columns.forEachIndexed { index, column ->
                val value = values.getOrElse(index) { "" }
                canvas.drawText(
                    PdfLayout.ellipsize(value, column.width - 8f) { paint.measureText(it) },
                    x,
                    cursorY + 11f,
                    paint,
                )
                x += column.width
            }
            cursorY += PdfLayout.ROW_HEIGHT
            paint.color = Color.rgb(225, 225, 225)
            paint.strokeWidth = 0.3f
            canvas.drawLine(
                PdfLayout.MARGIN,
                cursorY,
                PdfLayout.PAGE_WIDTH - PdfLayout.MARGIN,
                cursorY,
                paint,
            )
            paint.color = Color.BLACK
        }

        private fun formatKwh(value: Double): String = String.format(LOCALE, "%.1f кВт·год", value)

        private fun formatDateTime(epochMillis: Long): String =
            DATE_TIME.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))

        private fun formatDate(date: LocalDate): String = DATE.format(date)

        private fun formatShortDate(date: LocalDate): String = DATE_SHORT.format(date)
    }

    private data class Column(val title: String, val width: Float)

    companion object {
        private const val REPORTS_DIR = "reports"
        private val LOCALE: Locale = Locale.forLanguageTag("uk-UA")
        private val DATE_TIME: DateTimeFormatter =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", LOCALE)
        private val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", LOCALE)
        private val DATE_SHORT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM", LOCALE)
        private val STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

        private fun stamp(): String = LocalDateTime.now().format(STAMP)
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f МБ", bytes / 1024.0 / 1024.0)
    bytes >= 1024 -> String.format(Locale.US, "%.1f КБ", bytes / 1024.0)
    else -> "$bytes Б"
}
