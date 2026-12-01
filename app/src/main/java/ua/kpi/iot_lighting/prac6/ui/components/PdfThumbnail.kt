package ua.kpi.iot_lighting.prac6.ui.components

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ua.kpi.iot_lighting.prac6.ui.theme.SlateMuted
import ua.kpi.iot_lighting.prac6.ui.theme.SurfaceElevated
import java.io.File

/**
 * Мініатюра першої сторінки PDF (ПЗ23).
 *
 * PdfRenderer входить у платформу, тому окрема бібліотека не потрібна.
 * Рендер виконується у фоновому потоці, а поки він триває, показується
 * нейтральна заглушка.
 */
@Composable
fun PdfThumbnail(
    path: String,
    modifier: Modifier = Modifier,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) { renderFirstPage(path) }
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(SurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = null,
                tint = SlateMuted,
                modifier = Modifier.fillMaxSize(0.55f),
            )
        }
    }
}

private fun renderFirstPage(path: String): Bitmap? = runCatching {
    val file = File(path)
    if (!file.exists()) return@runCatching null
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
        PdfRenderer(descriptor).use { renderer ->
            if (renderer.pageCount == 0) return@runCatching null
            renderer.openPage(0).use { page ->
                val width = 180
                val height = (width * page.height.toFloat() / page.width.toInt()).toInt()
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        }
    }
}.getOrNull()
