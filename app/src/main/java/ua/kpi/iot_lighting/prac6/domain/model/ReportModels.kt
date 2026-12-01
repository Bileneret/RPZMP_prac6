package ua.kpi.iot_lighting.prac6.domain.model

/** Секції, які користувач може вимкнути у PDF-звіті (ПЗ24). */
data class ReportOptions(
    val periodDays: Int = 14,
    val includeSummary: Boolean = true,
    val includeDevices: Boolean = true,
    val includeChart: Boolean = true,
    val includeAlerts: Boolean = true,
    val includeAttachments: Boolean = true,
)

/**
 * Знімок даних для генерації звіту.
 *
 * ViewModel збирає його з репозиторіїв, а генератор лише малює PDF.
 * Такий поділ дозволяє перевіряти звіт на фіксованих даних.
 */
data class ReportData(
    val options: ReportOptions,
    val generatedAt: Long,
    val devices: List<LightDevice>,
    val summary: EnergySummary,
    val alerts: List<AlertEvent>,
    val attachments: List<DeviceAttachment>,
    val deviceNames: Map<Long, String> = emptyMap(),
)
