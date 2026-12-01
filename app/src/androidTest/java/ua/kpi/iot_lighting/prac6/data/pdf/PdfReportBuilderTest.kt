package ua.kpi.iot_lighting.prac6.data.pdf

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ua.kpi.iot_lighting.prac6.domain.logic.EnergyAnalytics
import ua.kpi.iot_lighting.prac6.domain.model.LightDevice
import ua.kpi.iot_lighting.prac6.domain.model.ReportData
import ua.kpi.iot_lighting.prac6.domain.model.ReportOptions

@RunWith(AndroidJUnit4::class)
class PdfReportBuilderTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val devices = listOf(
        LightDevice(1L, "Магістраль", "Вулиця", 150, isPoweredOn = true),
        LightDevice(2L, "Парк", "Парк", 80, isPoweredOn = false),
    )

    private fun data(options: ReportOptions = ReportOptions(periodDays = 7)) = ReportData(
        options = options,
        generatedAt = 1_765_000_000_000,
        devices = devices,
        summary = EnergyAnalytics.summary(devices, options.periodDays, LocalDate.of(2026, 12, 1)),
        alerts = emptyList(),
        attachments = emptyList(),
        deviceNames = devices.associate { it.id to it.name },
    )

    @Test
    fun generateCreatesReadablePdf() = runBlocking {
        val file = PdfReportBuilder(context).generate(data())

        assertTrue(file.exists())
        assertTrue(file.length() > 1000)
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                assertTrue(renderer.pageCount >= 1)
            }
        }
        file.delete()
        Unit
    }

    @Test
    fun emptySectionsStillProduceDocument() = runBlocking {
        val options = ReportOptions(
            periodDays = 7,
            includeSummary = false,
            includeDevices = false,
            includeChart = false,
            includeAlerts = false,
            includeAttachments = false,
        )

        val file = PdfReportBuilder(context).generate(data(options))

        assertTrue(file.exists())
        assertTrue(file.length() > 500)
        file.delete()
        Unit
    }
}
