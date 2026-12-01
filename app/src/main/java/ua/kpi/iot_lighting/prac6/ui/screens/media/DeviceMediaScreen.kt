package ua.kpi.iot_lighting.prac6.ui.screens.media

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import ua.kpi.iot_lighting.prac6.di.AppContainer
import ua.kpi.iot_lighting.prac6.domain.model.AttachmentKind
import ua.kpi.iot_lighting.prac6.domain.model.AttachmentRules
import ua.kpi.iot_lighting.prac6.domain.model.AttachmentSort
import ua.kpi.iot_lighting.prac6.domain.model.DeviceAttachment
import ua.kpi.iot_lighting.prac6.ui.components.PdfThumbnail
import ua.kpi.iot_lighting.prac6.ui.theme.AmberPrimary
import ua.kpi.iot_lighting.prac6.ui.theme.AzureAccent
import ua.kpi.iot_lighting.prac6.ui.theme.CanvasBase
import ua.kpi.iot_lighting.prac6.ui.theme.CrimsonContainer
import ua.kpi.iot_lighting.prac6.ui.theme.CrimsonError
import ua.kpi.iot_lighting.prac6.ui.theme.EmeraldSuccess
import ua.kpi.iot_lighting.prac6.ui.theme.OutlineSubtle
import ua.kpi.iot_lighting.prac6.ui.theme.SlateMuted
import ua.kpi.iot_lighting.prac6.ui.theme.SurfaceCard
import ua.kpi.iot_lighting.prac6.ui.theme.SurfaceElevated
import ua.kpi.iot_lighting.prac6.ui.theme.TextPrimary
import ua.kpi.iot_lighting.prac6.ui.theme.TextSecondary
import ua.kpi.iot_lighting.prac6.ui.util.ContentFiles
import ua.kpi.iot_lighting.prac6.ui.viewmodel.MediaUiState
import ua.kpi.iot_lighting.prac6.ui.viewmodel.MediaViewModel
import ua.kpi.iot_lighting.prac6.ui.viewmodel.viewModelWithFactory
import java.io.File

/**
 * Екран ПЗ23: фото й документи одного світильника.
 *
 * Photo Picker і SAF не потребують дозволів на сховище. Вибрані файли
 * копіюються у приватну теку, тому застосунок працює з ними навіть
 * після перезапуску.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceMediaScreen(
    container: AppContainer,
    deviceId: Long,
    onBack: () -> Unit,
) {
    val viewModel: MediaViewModel = viewModelWithFactory {
        MediaViewModel(
            deviceId = deviceId,
            attachments = container.attachments,
            lightingRepository = container.lightingRepository,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var previewPhoto by remember { mutableStateOf<DeviceAttachment?>(null) }
    var renameTarget by remember { mutableStateOf<DeviceAttachment?>(null) }
    var deleteTarget by remember { mutableStateOf<DeviceAttachment?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = ContentFiles.displayName(context, uri)
                ?: "photo_${System.currentTimeMillis()}.jpg"
            val mime = context.contentResolver.getType(uri) ?: "image/*"
            viewModel.add(uri, name, mime)
        }
    }
    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = ContentFiles.displayName(context, uri)
                ?: "document_${System.currentTimeMillis()}.pdf"
            val mime = context.contentResolver.getType(uri).orEmpty()
            viewModel.add(uri, name, mime)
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
                        Text(
                            text = state.deviceName.ifBlank { "Світильник" },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "ПЗ23 · фото та документи",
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = !state.isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary),
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Фото")
                }
                OutlinedButton(
                    onClick = { documentPicker.launch(arrayOf("*/*")) },
                    enabled = !state.isBusy,
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Документ")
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

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = state.kind == null,
                    onClick = { viewModel.setKind(null) },
                    label = { Text("Усі") },
                    colors = chipColors(),
                )
                Spacer(Modifier.width(6.dp))
                FilterChip(
                    selected = state.kind == AttachmentKind.PHOTO,
                    onClick = { viewModel.setKind(AttachmentKind.PHOTO) },
                    label = { Text("Фото") },
                    colors = chipColors(),
                )
                Spacer(Modifier.width(6.dp))
                FilterChip(
                    selected = state.kind == AttachmentKind.DOCUMENT,
                    onClick = { viewModel.setKind(AttachmentKind.DOCUMENT) },
                    label = { Text("Документи") },
                    colors = chipColors(),
                )
            }
            SortMenu(
                sort = state.sort,
                onSort = viewModel::setSort,
            )

            AnimatedVisibility(visible = state.error != null) {
                state.error?.let { message ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CrimsonError),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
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

            Spacer(Modifier.height(12.dp))
            if (state.attachments.isEmpty()) {
                EmptyMediaCard(hasAny = false)
            } else {
                if (state.photos.isNotEmpty()) {
                    SectionTitle("Фотографії · ${state.photos.size}")
                    state.photos.chunked(2).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { photo ->
                                PhotoCard(
                                    attachment = photo,
                                    modifier = Modifier.weight(1f),
                                    onClick = { previewPhoto = photo },
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                if (state.documents.isNotEmpty()) {
                    SectionTitle("Документи · ${state.documents.size}")
                    state.documents.forEach { document ->
                        DocumentRow(
                            attachment = document,
                            onOpen = {
                                ContentFiles.open(context, File(document.storedPath), document.mime)
                            },
                            onRename = { renameTarget = document },
                            onDelete = { deleteTarget = document },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    previewPhoto?.let { photo ->
        PhotoPreviewDialog(
            attachment = photo,
            onDismiss = { previewPhoto = null },
            onRename = {
                previewPhoto = null
                renameTarget = photo
            },
            onDelete = {
                previewPhoto = null
                deleteTarget = photo
            },
            onOpen = {
                ContentFiles.open(context, File(photo.storedPath), photo.mime)
            },
        )
    }

    renameTarget?.let { target ->
        RenameDialog(
            current = target.displayName,
            onDismiss = { renameTarget = null },
            onConfirm = { name ->
                viewModel.rename(target.id, name)
                renameTarget = null
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Видалити вкладення?") },
            text = { Text(target.displayName) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(target.id)
                        deleteTarget = null
                    },
                ) {
                    Text("Видалити", color = CrimsonError)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Скасувати") }
            },
        )
    }
}

@Composable
private fun SortMenu(
    sort: AttachmentSort,
    onSort: (AttachmentSort) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text("Сортування: ${sort.label}", color = AzureAccent)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            AttachmentSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        onSort(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun PhotoCard(
    attachment: DeviceAttachment,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column {
            AsyncImage(
                model = File(attachment.storedPath),
                contentDescription = attachment.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.35f)
                    .background(SurfaceElevated),
            )
            Text(
                text = attachment.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun DocumentRow(
    attachment: DeviceAttachment,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (attachment.mime == "application/pdf") {
                PdfThumbnail(
                    path = attachment.storedPath,
                    modifier = Modifier
                        .size(width = 44.dp, height = 56.dp)
                        .background(SurfaceElevated, RoundedCornerShape(6.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 56.dp)
                        .background(EmeraldSuccess.copy(alpha = 0.16f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = attachment.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${AttachmentRules.formatSize(attachment.sizeBytes)} · ${attachment.mime}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onOpen) {
                Icon(Icons.Default.OpenInNew, contentDescription = "Відкрити", tint = AmberPrimary)
            }
            IconButton(onClick = onRename) {
                Icon(Icons.Default.Edit, contentDescription = "Перейменувати", tint = TextSecondary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Видалити", tint = CrimsonError)
            }
        }
    }
}

@Composable
private fun EmptyMediaCard(hasAny: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
    ) {
        Text(
            text = if (hasAny) {
                "У цьому фільтрі немає файлів"
            } else {
                "Додайте фотографію або документ світильника: кнопки «Фото» і «Документ» вище."
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun PhotoPreviewDialog(
    attachment: DeviceAttachment,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(16.dp),
        ) {
            AsyncImage(
                model = File(attachment.storedPath),
                contentDescription = attachment.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .background(SurfaceElevated),
            )
            Column(Modifier.padding(12.dp)) {
                Text(
                    text = attachment.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
                Text(
                    text = AttachmentRules.formatSize(attachment.sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                    Text("Відкрити")
                }
                TextButton(onClick = onRename, modifier = Modifier.fillMaxWidth()) {
                    Text("Перейменувати")
                }
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text("Видалити", color = CrimsonError)
                }
            }
        }
    }
}

@Composable
private fun RenameDialog(
    current: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(current) }
    val error = AttachmentRules.validateName(value)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Нова назва") },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    isError = error != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonError,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value.trim()) },
                enabled = error == null,
            ) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        },
    )
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = AmberPrimary,
    selectedLabelColor = CanvasBase,
    labelColor = TextSecondary,
)
