package ua.kpi.iot_lighting.prac6.ui.screens.files

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ua.kpi.iot_lighting.prac6.di.AppContainer
import ua.kpi.iot_lighting.prac6.domain.logic.EnergyAnalytics
import ua.kpi.iot_lighting.prac6.domain.model.DatasetFormat
import ua.kpi.iot_lighting.prac6.domain.model.ExportedFile
import ua.kpi.iot_lighting.prac6.ui.components.EnergyChartMode
import ua.kpi.iot_lighting.prac6.ui.components.EnergyCombinedChart
import ua.kpi.iot_lighting.prac6.ui.components.ZoneBarChart
import ua.kpi.iot_lighting.prac6.ui.theme.AmberPrimary
import ua.kpi.iot_lighting.prac6.ui.theme.AzureAccent
import ua.kpi.iot_lighting.prac6.ui.theme.CanvasBase
import ua.kpi.iot_lighting.prac6.ui.theme.CrimsonContainer
import ua.kpi.iot_lighting.prac6.ui.theme.CrimsonError
import ua.kpi.iot_lighting.prac6.ui.theme.EmeraldSuccess
import ua.kpi.iot_lighting.prac6.ui.theme.OutlineSubtle
import ua.kpi.iot_lighting.prac6.ui.theme.SlateMuted
import ua.kpi.iot_lighting.prac6.ui.theme.SurfaceCard
import ua.kpi.iot_lighting.prac6.ui.theme.TextPrimary
import ua.kpi.iot_lighting.prac6.ui.theme.TextSecondary
import ua.kpi.iot_lighting.prac6.ui.util.ContentFiles
import ua.kpi.iot_lighting.prac6.ui.util.Formatters
import ua.kpi.iot_lighting.prac6.ui.viewmodel.FilesViewModel
import ua.kpi.iot_lighting.prac6.ui.viewmodel.viewModelWithFactory
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Екран ПЗ22: експорт вимірювань у CSV і JSON, імпорт через SAF,
 * перегляд імпортованого набору та списку збережених файлів.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val viewModel: FilesViewModel = viewModelWithFactory {
        FilesViewModel(
            files = container.measurementFiles,
            lightingRepository = container.lightingRepository,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<ExportedFile?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = ContentFiles.displayName(context, uri) ?: "import.csv"
            val bytes = ContentFiles.readBytes(context, uri)
            if (bytes == null) {
                viewModel.fail("Не вдалося прочитати вибраний файл")
            } else {
                viewModel.import(name, bytes)
            }
        }
    }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        viewModel.clearMessage()
    }

    Scaffold(
        containerColor = CanvasBase,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CanvasBase),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
                            tint = TextPrimary,
                        )
                    }
                },
                title = {
                    Column {
                        Text("Файли", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "ПЗ22 · CSV, JSON та аналітика",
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
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Період експорту",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EnergyAnalytics.SUPPORTED_PERIODS) { days ->
                    FilterChip(
                        selected = state.days == days,
                        onClick = { viewModel.setPeriod(days) },
                        label = { Text("$days днів") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberPrimary,
                            selectedLabelColor = CanvasBase,
                            labelColor = TextSecondary,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.export(DatasetFormat.CSV) },
                    enabled = !state.isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary),
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CSV")
                }
                OutlinedButton(
                    onClick = { viewModel.export(DatasetFormat.JSON) },
                    enabled = !state.isBusy,
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("JSON")
                }
                OutlinedButton(
                    onClick = {
                        importLauncher.launch(arrayOf("*/*"))
                    },
                    enabled = !state.isBusy,
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Імпорт")
                }
            }
            if (state.isBusy) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = AmberPrimary,
                    trackColor = OutlineSubtle,
                )
            }

            AnimatedVisibility(visible = state.error != null) {
                state.error?.let { message ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CrimsonError),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::clearError) {
                                Text("Закрити", color = CrimsonError)
                            }
                        }
                    }
                }
            }

            state.summary?.let { summary ->
                if (summary.points.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    ImportedDatasetCard(
                        fileName = state.dataset?.fileName.orEmpty(),
                        format = state.dataset?.format,
                        records = state.dataset?.records?.size ?: 0,
                        skipped = state.dataset?.skippedRows ?: 0,
                    )
                    Spacer(Modifier.height(10.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = "Динаміка з файлу",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Сума ${Formatters.formatKwh(summary.totalKwh)} за ${summary.days} днів",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted,
                            )
                            Spacer(Modifier.height(8.dp))
                            EnergyCombinedChart(
                                summary = summary,
                                mode = EnergyChartMode.LINE,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = "Зони у файлі",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Spacer(Modifier.height(6.dp))
                            ZoneBarChart(zones = summary.zones)
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "Файли у сховищі",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Spacer(Modifier.height(6.dp))
            if (state.files.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                ) {
                    Text(
                        text = "Поки немає жодного експорту. Натисніть CSV або JSON вище.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                state.files.forEach { file ->
                    FileRow(
                        file = file,
                        onOpen = { viewModel.openFile(file) },
                        onShare = {
                            ContentFiles.share(
                                context = context,
                                file = File(file.path),
                                mime = if (file.format == DatasetFormat.JSON) {
                                    "application/json"
                                } else {
                                    "text/csv"
                                },
                            )
                        },
                        onDelete = { pendingDelete = file },
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    pendingDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Видалити файл?") },
            text = { Text(file.name) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteFile(file)
                        pendingDelete = null
                    },
                ) {
                    Text("Видалити", color = CrimsonError)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Скасувати") }
            },
        )
    }
}

@Composable
private fun ImportedDatasetCard(
    fileName: String,
    format: DatasetFormat?,
    records: Int,
    skipped: Int,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.5f)),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.InsertDriveFile,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = fileName.ifBlank { "Імпортований набір" },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = format?.name ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = AzureAccent,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Записів: $records · пропущено: $skipped",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun FileRow(
    file: ExportedFile,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(AzureAccent.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = file.format.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AzureAccent,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    maxLines = 1,
                )
                Text(
                    text = "${ContentFiles.formatSize(file.sizeBytes)} · ${formatDate(file.modifiedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
            }
            IconButton(onClick = onOpen) {
                Icon(
                    Icons.Default.InsertDriveFile,
                    contentDescription = "Відкрити ${file.name}",
                    tint = AmberPrimary,
                )
            }
            IconButton(onClick = onShare) {
                Icon(
                    Icons.Default.Share,
                    contentDescription = "Надіслати ${file.name}",
                    tint = TextSecondary,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Видалити ${file.name}",
                    tint = CrimsonError,
                )
            }
        }
    }
}

private fun formatDate(epochMillis: Long): String =
    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.forLanguageTag("uk-UA"))
        .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
