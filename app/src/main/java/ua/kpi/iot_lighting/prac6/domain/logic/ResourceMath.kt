package ua.kpi.iot_lighting.prac6.domain.logic

import java.util.Locale

/**
 * Розрахунки для екрана ресурсів (ПЗ26).
 *
 * Чисті функції без Android: відсотки, швидкості та форматування
 * перевіряються юніт-тестами, а зчитувач лише постачає сирі числа.
 */
object ResourceMath {

    /** Відсоток використання, обмежений діапазоном 0…100. */
    fun percent(used: Long, total: Long): Float {
        if (total <= 0L) return 0f
        return (used.toDouble() / total * 100.0).toFloat().coerceIn(0f, 100f)
    }

    /**
     * Завантаження CPU одного процесу за різницею тиків.
     *
     * @param clockTicks кількість тиків на секунду (на Android зазвичай 100)
     */
    fun cpuPercent(
        previousTicks: Long,
        currentTicks: Long,
        elapsedMillis: Long,
        clockTicks: Long = 100L,
    ): Float {
        if (elapsedMillis <= 0L || currentTicks < previousTicks) return 0f
        val seconds = elapsedMillis / 1000.0
        val busySeconds = (currentTicks - previousTicks).toDouble() / clockTicks
        return (busySeconds / seconds * 100.0).toFloat().coerceIn(0f, 100f)
    }

    /** Швидкість мережі у байтах за секунду між двома вимірами. */
    fun rate(previousBytes: Long, currentBytes: Long, elapsedMillis: Long): Long {
        if (elapsedMillis <= 0L || currentBytes < previousBytes) return 0L
        return ((currentBytes - previousBytes) * 1000.0 / elapsedMillis).toLong().coerceAtLeast(0L)
    }

    fun formatBytes(bytes: Long): String = when {
        bytes >= 1024L * 1024 * 1024 ->
            String.format(Locale.US, "%.1f ГБ", bytes / 1024.0 / 1024.0 / 1024.0)
        bytes >= 1024L * 1024 ->
            String.format(Locale.US, "%.0f МБ", bytes / 1024.0 / 1024.0)
        bytes >= 1024L -> String.format(Locale.US, "%.0f КБ", bytes / 1024.0)
        else -> "$bytes Б"
    }

    fun formatRate(bytesPerSec: Long): String = "${formatBytes(bytesPerSec)}/с"

    fun formatFrequency(mhz: Int): String = "$mhz МГц"
}
