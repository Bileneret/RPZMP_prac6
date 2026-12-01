package ua.kpi.iot_lighting.prac6.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import ua.kpi.iot_lighting.prac6.domain.logic.ResourceMath
import ua.kpi.iot_lighting.prac6.domain.model.ResourceSnapshot
import ua.kpi.iot_lighting.prac6.domain.repository.ResourceRepository
import java.io.File

/**
 * Зчитувач ресурсів пристрою (ПЗ26).
 *
 * CPU застосунку береться з `/proc/self/stat`: системний `/proc/stat`
 * на Android 11+ закритий для звичайних застосунків. Частоти ядер
 * читаються з sysfs, пам'ять і батарея — з системних API, мережа —
 * з TrafficStats. Такі обмеження чесно підписані на екрані.
 */
class AndroidResourceRepository(
    context: Context,
) : ResourceRepository {

    private val appContext = context.applicationContext
    private val activityManager =
        appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

    private var previousCpuTicks: Long? = null
    private var previousCpuAt = 0L
    private var previousRx = 0L
    private var previousTx = 0L
    private var previousNetAt = 0L

    override fun observe(intervalMillis: Long): Flow<ResourceSnapshot> = flow {
        while (currentCoroutineContext().isActive) {
            emit(snapshot())
            delay(intervalMillis)
        }
    }.flowOn(Dispatchers.IO)

    private fun snapshot(): ResourceSnapshot {
        val now = System.currentTimeMillis()
        val memory = readMemory()
        val battery = readBattery()
        val storage = readStorage()
        val network = readNetwork(now)
        return ResourceSnapshot(
            cpuAppPercent = readCpuPercent(now),
            cpuCoreFreqMHz = readCoreFrequencies(),
            memoryUsedBytes = memory.first,
            memoryTotalBytes = memory.second,
            batteryPercent = battery.first,
            batteryTempC = battery.second,
            storageFreeBytes = storage.first,
            storageTotalBytes = storage.second,
            networkRxBytesPerSec = network.first,
            networkTxBytesPerSec = network.second,
            timestamp = now,
        )
    }

    private fun readCpuPercent(now: Long): Float {
        val ticks = readProcessTicks() ?: return 0f
        val previous = previousCpuTicks
        val percent = if (previous == null || previousCpuAt == 0L) {
            0f
        } else {
            ResourceMath.cpuPercent(previous, ticks, now - previousCpuAt)
        }
        previousCpuTicks = ticks
        previousCpuAt = now
        return percent
    }

    private fun readProcessTicks(): Long? = runCatching {
        val text = File("/proc/self/stat").readText()
        val fields = text.substringAfterLast(")").trim().split(" ")
        // Після стану йдуть utime (14-те поле) та stime (15-те).
        val utime = fields[11].toLong()
        val stime = fields[12].toLong()
        utime + stime
    }.getOrNull()

    private fun readCoreFrequencies(): List<Int> {
        val cpuDir = File("/sys/devices/system/cpu")
        return cpuDir.listFiles()
            .orEmpty()
            .filter { it.name.matches(Regex("cpu\\d+")) }
            .sortedBy { it.name.removePrefix("cpu").toIntOrNull() ?: 0 }
            .mapNotNull { cpu ->
                runCatching {
                    File(cpu, "cpufreq/scaling_cur_freq").readText().trim().toInt() / 1000
                }.getOrNull()
            }
    }

    private fun readMemory(): Pair<Long, Long> {
        val info = ActivityManager.MemoryInfo()
        return runCatching {
            activityManager?.getMemoryInfo(info)
            val total = info.totalMem
            val used = total - info.availMem
            used to total
        }.getOrDefault(0L to 0L)
    }

    private fun readBattery(): Pair<Int?, Float?> = runCatching {
        val intent = appContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        )
        if (intent == null) return@runCatching null to null
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else null
        val tenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val temperature = if (tenths == Int.MIN_VALUE) null else tenths / 10f
        percent to temperature
    }.getOrDefault(null to null)

    private fun readStorage(): Pair<Long, Long> = runCatching {
        val stats = StatFs(Environment.getDataDirectory().absolutePath)
        stats.availableBytes to stats.totalBytes
    }.getOrDefault(0L to 0L)

    private fun readNetwork(now: Long): Pair<Long, Long> {
        val rx = TrafficStats.getTotalRxBytes().takeIf { it >= 0 } ?: 0L
        val tx = TrafficStats.getTotalTxBytes().takeIf { it >= 0 } ?: 0L
        val elapsed = now - previousNetAt
        val rxRate = if (previousNetAt == 0L) 0L else ResourceMath.rate(previousRx, rx, elapsed)
        val txRate = if (previousNetAt == 0L) 0L else ResourceMath.rate(previousTx, tx, elapsed)
        previousRx = rx
        previousTx = tx
        previousNetAt = now
        return rxRate to txRate
    }
}
