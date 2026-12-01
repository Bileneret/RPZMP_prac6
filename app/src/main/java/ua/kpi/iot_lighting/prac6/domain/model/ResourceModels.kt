package ua.kpi.iot_lighting.prac6.domain.model

/** Знімок ресурсів пристрою (ПЗ26). */
data class ResourceSnapshot(
    val cpuAppPercent: Float,
    val cpuCoreFreqMHz: List<Int>,
    val memoryUsedBytes: Long,
    val memoryTotalBytes: Long,
    val batteryPercent: Int?,
    val batteryTempC: Float?,
    val storageFreeBytes: Long,
    val storageTotalBytes: Long,
    val networkRxBytesPerSec: Long,
    val networkTxBytesPerSec: Long,
    val timestamp: Long,
)
