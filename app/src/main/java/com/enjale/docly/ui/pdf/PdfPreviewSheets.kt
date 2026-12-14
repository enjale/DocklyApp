package com.enjale.docly.ui.pdf

import android.text.format.Formatter
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfExport
import com.enjale.docly.engine.pdf.PdfPreviewInfo
import com.enjale.docly.ui.design.*

@Composable
internal fun PdfPreviewThumbnails(
    model: PdfToolsViewModel, export: PdfExport, current: Int, count: Int, onClose: () -> Unit, onPage: (Int) -> Unit
) {
    PdfEditorSheet(R.string.pdf_preview_thumbnails, R.string.pdf_preview_thumbnails_detail, Icons.Outlined.GridView,
        onDismiss = onClose, floating = true, closeLabel = R.string.pdf_tools_close_preview) {
        LazyRow(state = rememberLazyListState(initialFirstVisibleItemIndex = current),
            horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)) {
            items(count, key = { it }) { index ->
                PreviewThumbnail(model, export, index, count, selected = index == current) { onPage(index) }
            }
        }
    }
}

@Composable
private fun PreviewThumbnail(
    model: PdfToolsViewModel, export: PdfExport, index: Int, count: Int, selected: Boolean, onClick: () -> Unit
) {
    val colors = LocalDocklyColors.current
    val state by rememberPreviewPageImage(model, export, index, PdfPreviewLayout.thumbnailEdge)
    val title = stringResource(R.string.pdf_tools_page_count, index + 1, count)
    val shape = RoundedCornerShape(DocklyShapes.medium)
    Column(Modifier.width(PdfPreviewLayout.thumbnailWidth).clip(shape)
        .clickable(role = Role.Button, onClickLabel = title, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
        Box(Modifier.fillMaxWidth().height(PdfPreviewLayout.thumbnailHeight).clip(shape)
            .background(PdfEditorLayout.paper).border(PdfEditorLayout.selectionBorder / 2,
                if (selected) colors.primary else colors.border, shape), contentAlignment = Alignment.Center) {
            when (val page = state) {
                is PreviewPageImage.Ready -> Image(page.bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                PreviewPageImage.Loading -> CircularProgressIndicator(Modifier.size(PdfEditorLayout.toolIcon))
                PreviewPageImage.Failed -> Text((index + 1).toString(), color = PdfEditorLayout.paperInk)
            }
        }
        Text((index + 1).toString(), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun PdfPreviewInfoSheet(export: PdfExport, info: PdfPreviewInfo, onClose: () -> Unit) {
    val size = Formatter.formatShortFileSize(LocalContext.current, info.sizeBytes)
    PdfEditorSheet(R.string.pdf_preview_info, R.string.pdf_preview_info_detail, Icons.Outlined.Info,
        onDismiss = onClose, floating = true, closeLabel = R.string.pdf_tools_close_preview) {
        Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.md)) {
            InfoField(stringResource(R.string.pdf_preview_info_name), export.suggestedName)
            InfoField(stringResource(R.string.pdf_preview_info_pages), info.pageCount.toString())
            InfoField(stringResource(R.string.pdf_preview_info_size), size)
        }
    }
}

@Composable
private fun InfoField(label: String, value: String) {
    val colors = LocalDocklyColors.current
    val shape = RoundedCornerShape(DocklyShapes.document)
    val surface = if (colors.isGlass) Modifier.pdfGlassControl(shape) else Modifier.background(colors.surfaceVariant, shape)
    Column(Modifier.fillMaxWidth().then(surface).padding(DocklySpacing.md), verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
        Text(label, color = colors.textSecondary, style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
