package ua.kpi.iot_lighting.prac6.ui.screens.analytics

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ua.kpi.iot_lighting.prac6.di.AppContainer
import ua.kpi.iot_lighting.prac6.domain.logic.EnergyAnalytics
import ua.kpi.iot_lighting.prac6.domain.model.EnergySummary
import ua.kpi.iot_lighting.prac6.ui.components.AnimatedNumber
import ua.kpi.iot_lighting.prac6.ui.components.EnergyChartMode
import ua.kpi.iot_lighting.prac6.ui.components.EnergyCombinedChart
import ua.kpi.iot_lighting.prac6.ui.components.ZoneBarChart
import ua.kpi.iot_lighting.prac6.ui.theme.AmberPrimary
import ua.kpi.iot_lighting.prac6.ui.theme.AzureAccent
import ua.kpi.iot_lighting.prac6.ui.theme.CanvasBase
import ua.kpi.iot_lighting.prac6.ui.theme.CrimsonError
import ua.kpi.iot_lighting.prac6.ui.theme.EmeraldSuccess
import ua.kpi.iot_lighting.prac6.ui.theme.SlateMuted
import ua.kpi.iot_lighting.prac6.ui.theme.SurfaceCard
import ua.kpi.iot_lighting.prac6.ui.theme.SurfaceElevated
import ua.kpi.iot_lighting.prac6.ui.theme.TextPrimary
import ua.kpi.iot_lighting.prac6.ui.theme.TextSecondary
import ua.kpi.iot_lighting.prac6.ui.util.ContentFiles
import ua.kpi.iot_lighting.prac6.ui.util.Formatters
import ua.kpi.iot_lighting.prac6.ui.viewmodel.AnalyticsViewModel
import ua.kpi.iot_lighting.prac6.ui.viewmodel.ReportViewModel
import ua.kpi.iot_lighting.prac6.ui.viewmodel.viewModelWithFactory
import java.io.File
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Аналітика енергоспоживання (ПЗ19): лінійний, стовпчиковий і комбінований
 * графіки MPAndroidChart з масштабуванням, підказками та вибором періоду.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    container: AppContainer,
    onOpenFiles: () -> Unit = {},
) {
    val viewModel: AnalyticsViewModel = viewModelWithFactory {
        AnalyticsViewModel(
            energyRepository = container.energyRepository,
            lightingRepository = container.lightingRepository,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reportViewModel: ReportViewModel = viewModelWithFactory {
        ReportViewModel(
            lightingRepository = container.lightingRepository,
            alertsRepository = container.alertsRepository,
            attachments = container.attachments,
            generator = container.reportGenerator,
        )
    }
    val reportState by reportViewModel.state.collectAsStateWithLifecycle()
    var showReportDialog by rememberSaveable { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    Scaffold(
        containerColor = CanvasBase,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CanvasBase),
                title = {
                    Column {
                        Text("Аналітика", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "ПЗ19 · енергоспоживання мережі",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenFiles) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = "Файли CSV і JSON",
                            tint = AmberPrimary,
                        )
                    }
                    IconButton(onClick = viewModel::syncNow, enabled = !state.isSyncing) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.height(20.dp),
                                color = AmberPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Оновити", tint = AmberPrimary)
                        }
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
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Період",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EnergyAnalytics.SUPPORTED_PERIODS) { period ->
                    FilterChip(
                        selected = state.days == period,
                        onClick = { viewModel.setPeriod(period) },
                        label = { Text("$period днів") },
                        colors = chipColors(),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Тип графіка",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EnergyChartMode.entries) { mode ->
                    FilterChip(
                        selected = state.mode == mode,
                        onClick = { viewModel.setMode(mode) },
                        label = { Text(mode.label) },
                        colors = chipColors(),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            val summary = state.summary
            if (summary == null || summary.points.isEmpty()) {
                EmptyAnalyticsCard()
            } else {
                SummaryCards(summary)
                Spacer(Modifier.height(14.dp))
                ChartCard(
                    title = "Динаміка споживання",
                    subtitle = "Натисніть точку — підказка; два пальці — масштаб, свайп — прокрутка",
                ) {
                    Crossfade(targetState = state.mode, label = "chartMode") { mode ->
                        EnergyCombinedChart(
                            summary = summary,
                            mode = mode,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                ChartCard(
                    title = "Порівняння зон",
                    subtitle = "Сукупне споживання кожної зони за ${summary.days} днів",
                ) {
                    ZoneBarChart(zones = summary.zones)
                }
            }
            Spacer(Modifier.height(14.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = "Файли вимірювань",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Експорт за період у CSV або JSON, імпорт файлу через " +
                            "системний вибір документів і перегляд набору на графіках.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onOpenFiles,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Відкрити екран файлів")
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = "PDF-звіт",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Багатосторінковий звіт із зведенням, таблицею вузлів, " +
                            "графіком, журналом подій і вкладеннями. Секції та період " +
                            "вибираються перед генерацією.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { showReportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Налаштувати звіт")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Модель: потужність вузла × нічний графік роботи з сезонним " +
                    "коефіцієнтом. Дані детерміновані, тому однакові для кожного " +
                    "відкриття й придатні для порівняння зон.",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showReportDialog) {
        ReportOptionsDialog(
            options = reportState.options,
            isGenerating = reportState.isGenerating,
            error = reportState.error,
            onPeriod = reportViewModel::setPeriod,
            onSummary = reportViewModel::setSummary,
            onDevices = reportViewModel::setDevices,
            onChart = reportViewModel::setChart,
            onAlerts = reportViewModel::setAlerts,
            onAttachments = reportViewModel::setAttachments,
            onDismiss = {
                showReportDialog = false
                reportViewModel.clearError()
            },
            onGenerate = reportViewModel::generate,
        )
    }

    reportState.file?.let { file ->
        AlertDialog(
            onDismissRequest = { reportViewModel.clearResult() },
            title = { Text("Звіт створено") },
            text = {
                Text(
                    text = "${file.name}\nРозмір: " +
                        ua.kpi.iot_lighting.prac6.domain.model.AttachmentRules.formatSize(file.length()),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { ContentFiles.open(context, file, "application/pdf") },
                ) {
                    Text("Відкрити")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { ContentFiles.share(context, file, "application/pdf") },
                ) {
                    Text("Надіслати")
                }
            },
        )
    }
}

@Composable
private fun SummaryCards(summary: EnergySummary) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCard(
            label = "Всього",
            value = summary.totalKwh.toFloat(),
            color = AmberPrimary,
            modifier = Modifier.weight(1f),
        )
        MetricCard(
            label = "Середнє/добу",
            value = summary.averageKwh.toFloat(),
            color = AzureAccent,
            modifier = Modifier.weight(1f),
        )
        MetricCard(
            label = "Пік",
            value = summary.peakKwh.toFloat(),
            color = EmeraldSuccess,
            modifier = Modifier.weight(1f),
        )
    }
    Text(
        text = "Піковий день: ${
            summary.peakDate?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy", UK)) ?: "—"
        }",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun MetricCard(
    label: String,
    value: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
            )
            AnimatedNumber(
                value = value,
                format = { Formatters.formatKwh(it.toDouble()) },
                style = MaterialTheme.typography.titleSmall,
                color = color,
            )
        }
    }
}

@Composable
private fun ChartCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun EmptyAnalyticsCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "Немає даних про вузли",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Text(
                text = "Увійдіть і синхронізуйте список світильників — графіки " +
                    "побудуються з реальних потужностей мережі.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = AmberPrimary,
    selectedLabelColor = CanvasBase,
    labelColor = TextSecondary,
    containerColor = SurfaceElevated,
)

private val UK: Locale = Locale.forLanguageTag("uk-UA")

@Composable
private fun ReportOptionsDialog(
    options: ua.kpi.iot_lighting.prac6.domain.model.ReportOptions,
    isGenerating: Boolean,
    error: String?,
    onPeriod: (Int) -> Unit,
    onSummary: (Boolean) -> Unit,
    onDevices: (Boolean) -> Unit,
    onChart: (Boolean) -> Unit,
    onAlerts: (Boolean) -> Unit,
    onAttachments: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onGenerate: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        title = { Text("PDF-звіт") },
        text = {
            Column {
                Text(
                    text = "Період",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 14, 30).forEach { days ->
                        FilterChip(
                            selected = options.periodDays == days,
                            onClick = { onPeriod(days) },
                            label = { Text("$days") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberPrimary,
                                selectedLabelColor = CanvasBase,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ToggleRow("Зведені показники", options.includeSummary, onSummary)
                ToggleRow("Таблиця вузлів", options.includeDevices, onDevices)
                ToggleRow("Графік споживання", options.includeChart, onChart)
                ToggleRow("Журнал подій", options.includeAlerts, onAlerts)
                ToggleRow("Вкладення", options.includeAttachments, onAttachments)
                if (error != null) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonError,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                if (isGenerating) {
                    Spacer(Modifier.height(8.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.height(22.dp),
                        color = AmberPrimary,
                        strokeWidth = 2.dp,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onGenerate, enabled = !isGenerating) {
                Text("Створити")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isGenerating) {
                Text("Скасувати")
            }
        },
    )
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
