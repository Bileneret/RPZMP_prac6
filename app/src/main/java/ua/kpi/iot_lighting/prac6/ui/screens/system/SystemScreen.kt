package ua.kpi.iot_lighting.prac6.ui.screens.system

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ua.kpi.iot_lighting.prac6.di.AppContainer
import ua.kpi.iot_lighting.prac6.domain.logic.ResourceMath
import ua.kpi.iot_lighting.prac6.domain.model.ResourceSnapshot
import ua.kpi.iot_lighting.prac6.domain.model.ThemeMode
import ua.kpi.iot_lighting.prac6.ui.components.AnimatedNumber
import ua.kpi.iot_lighting.prac6.ui.components.SensorSparkline
import ua.kpi.iot_lighting.prac6.ui.theme.AmberPrimary
import ua.kpi.iot_lighting.prac6.ui.theme.AzureAccent
import ua.kpi.iot_lighting.prac6.ui.theme.CanvasBase
import ua.kpi.iot_lighting.prac6.ui.theme.EmeraldSuccess
import ua.kpi.iot_lighting.prac6.ui.theme.OutlineSubtle
import ua.kpi.iot_lighting.prac6.ui.theme.SlateMuted
import ua.kpi.iot_lighting.prac6.ui.theme.SurfaceCard
import ua.kpi.iot_lighting.prac6.ui.theme.SurfaceElevated
import ua.kpi.iot_lighting.prac6.ui.theme.TextPrimary
import ua.kpi.iot_lighting.prac6.ui.theme.TextSecondary
import ua.kpi.iot_lighting.prac6.ui.viewmodel.ResourcesViewModel
import ua.kpi.iot_lighting.prac6.ui.viewmodel.viewModelWithFactory

/**
 * Екран ПЗ26: ресурси пристрою і вибір теми оформлення.
 *
 * CPU показується для власного процесу, бо системний `/proc/stat`
 * закритий на Android 11+. Це підписано під індикатором, щоб цифри
 * не виглядали як загальне завантаження телефона.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemScreen(container: AppContainer) {
    val viewModel: ResourcesViewModel = viewModelWithFactory {
        ResourcesViewModel(container.resources)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val mode by container.themeStore.mode.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        viewModel.start()
        onDispose { viewModel.stop() }
    }

    Scaffold(
        containerColor = CanvasBase,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CanvasBase),
                title = {
                    Column {
                        Text("Система", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "ПЗ26 · ресурси пристрою і тема",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            ThemeCard(mode = mode, onMode = container.themeStore::setMode)
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Ресурси пристрою",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Spacer(Modifier.height(8.dp))
            val snapshot = state.snapshot
            if (snapshot == null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                ) {
                    Text(
                        text = "Зчитую показники…",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                CpuCard(
                    snapshot = snapshot,
                    history = state.cpuHistory,
                )
                Spacer(Modifier.height(10.dp))
                MemoryCard(
                    snapshot = snapshot,
                    history = state.memoryHistory,
                )
                Spacer(Modifier.height(10.dp))
                BatteryCard(snapshot = snapshot)
                Spacer(Modifier.height(10.dp))
                StorageCard(snapshot = snapshot)
                Spacer(Modifier.height(10.dp))
                NetworkCard(
                    snapshot = snapshot,
                    history = state.networkHistory,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Оновлення кожні 1,5 с у фоновому потоці. CPU — власний процес " +
                    "застосунку: системний /proc/stat на Android 11+ недоступний. " +
                    "Мережа — сумарний трафік пристрою за TrafficStats.",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ThemeCard(
    mode: ThemeMode,
    onMode: (ThemeMode) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, OutlineSubtle),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "Тема оформлення",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Вибір зберігається після перезапуску застосунку.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { item ->
                    FilterChip(
                        selected = mode == item,
                        onClick = { onMode(item) },
                        label = { Text(item.label()) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberPrimary,
                            selectedLabelColor = CanvasBase,
                            labelColor = TextSecondary,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun CpuCard(
    snapshot: ResourceSnapshot,
    history: List<Float>,
) {
    ResourceCard(
        title = "CPU застосунку",
        subtitle = "Частоти ядер: " + snapshot.cpuCoreFreqMHz
            .takeIf { it.isNotEmpty() }
            ?.joinToString(" · ") { ResourceMath.formatFrequency(it) }
            .orEmpty()
            .ifEmpty { "недоступні на цьому пристрої" },
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            AnimatedNumber(
                value = snapshot.cpuAppPercent,
                format = { String.format(java.util.Locale.US, "%.1f", it) },
                style = MaterialTheme.typography.headlineMedium,
                color = AmberPrimary,
            )
            Text(
                text = " %",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            SensorSparkline(
                values = history,
                color = AmberPrimary,
                modifier = Modifier
                    .width(140.dp)
                    .height(44.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        ResourceBar(fraction = snapshot.cpuAppPercent / 100f, color = AmberPrimary)
    }
}

@Composable
private fun MemoryCard(
    snapshot: ResourceSnapshot,
    history: List<Float>,
) {
    val percent = ResourceMath.percent(snapshot.memoryUsedBytes, snapshot.memoryTotalBytes)
    ResourceCard(
        title = "Пам'ять",
        subtitle = "${ResourceMath.formatBytes(snapshot.memoryUsedBytes)} з " +
            ResourceMath.formatBytes(snapshot.memoryTotalBytes),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            AnimatedNumber(
                value = percent,
                format = { String.format(java.util.Locale.US, "%.0f", it) },
                style = MaterialTheme.typography.headlineMedium,
                color = AzureAccent,
            )
            Text(
                text = " %",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            SensorSparkline(
                values = history,
                color = AzureAccent,
                modifier = Modifier
                    .width(140.dp)
                    .height(44.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        ResourceBar(fraction = percent / 100f, color = AzureAccent)
    }
}

@Composable
private fun BatteryCard(snapshot: ResourceSnapshot) {
    val percent = snapshot.batteryPercent ?: 0
    ResourceCard(
        title = "Батарея",
        subtitle = snapshot.batteryTempC?.let {
            String.format(java.util.Locale.US, "Температура: %.1f °C", it)
        } ?: "Температура недоступна",
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            AnimatedNumber(
                value = percent.toFloat(),
                format = { String.format(java.util.Locale.US, "%.0f", it) },
                style = MaterialTheme.typography.headlineMedium,
                color = EmeraldSuccess,
            )
            Text(
                text = " %",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        ResourceBar(fraction = percent / 100f, color = EmeraldSuccess)
    }
}

@Composable
private fun StorageCard(snapshot: ResourceSnapshot) {
    val used = snapshot.storageTotalBytes - snapshot.storageFreeBytes
    val percent = ResourceMath.percent(used, snapshot.storageTotalBytes)
    ResourceCard(
        title = "Сховище даних",
        subtitle = "Вільно ${ResourceMath.formatBytes(snapshot.storageFreeBytes)} з " +
            ResourceMath.formatBytes(snapshot.storageTotalBytes),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            AnimatedNumber(
                value = percent,
                format = { String.format(java.util.Locale.US, "%.0f", it) },
                style = MaterialTheme.typography.headlineMedium,
                color = AmberPrimary,
            )
            Text(
                text = " % зайнято",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        ResourceBar(fraction = percent / 100f, color = AmberPrimary)
    }
}

@Composable
private fun NetworkCard(
    snapshot: ResourceSnapshot,
    history: List<Float>,
) {
    ResourceCard(
        title = "Мережа",
        subtitle = "Сумарний трафік пристрою за останній інтервал",
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column {
                Text(
                    text = "Прийом",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
                Text(
                    text = ResourceMath.formatRate(snapshot.networkRxBytesPerSec),
                    style = MaterialTheme.typography.titleSmall,
                    color = AzureAccent,
                )
            }
            Column {
                Text(
                    text = "Передача",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
                Text(
                    text = ResourceMath.formatRate(snapshot.networkTxBytesPerSec),
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldSuccess,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        SensorSparkline(
            values = history,
            color = AzureAccent,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        )
    }
}

@Composable
private fun ResourceCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
                Spacer(Modifier.weight(1f))
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun ResourceBar(
    fraction: Float,
    color: androidx.compose.ui.graphics.Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(SurfaceElevated, RoundedCornerShape(4.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(color, RoundedCornerShape(4.dp)),
        )
    }
}

private fun ThemeMode.label(): String = when (this) {
    ThemeMode.SYSTEM -> "Системна"
    ThemeMode.LIGHT -> "Світла"
    ThemeMode.DARK -> "Темна"
}
