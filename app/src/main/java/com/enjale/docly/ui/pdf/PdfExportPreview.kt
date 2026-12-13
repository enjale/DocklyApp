package com.enjale.docly.ui.pdf

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfExport
import com.enjale.docly.engine.pdf.PdfPreview
import com.enjale.docly.ui.design.DocklySpacing
import com.enjale.docly.ui.design.LocalDocklyColors
import com.enjale.docly.ui.design.pdfGlassHeader
import kotlinx.coroutines.CancellationException

@Composable
internal fun PdfExportPreview(
    model: PdfToolsViewModel,
    export: PdfExport,
    editable: Boolean,
    saveFailed: Boolean,
    canSave: Boolean,
    onClose: () -> Unit,
    onSave: () -> Unit
) {
    var index by rememberSaveable(export.file.absolutePath) { mutableIntStateOf(0) }
    var count by remember(export) { mutableIntStateOf(1) }
    var readFailed by remember(export, index) { mutableStateOf(false) }
    val page by produceState<PdfPreview?>(null, export, index) {
        value = null
        try {
            val rendered = model.preview(export, index)
            count = rendered.pageCount
            value = rendered
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            readFailed = true
        }
    }

    PdfWorkspace(onDismiss = onClose) {
        Row(
            Modifier.fillMaxWidth().pdfGlassHeader(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onClose, enabled = canSave) {
                Text(stringResource(if (editable) R.string.pdf_tools_back_to_editor else R.string.pdf_tools_close_preview))
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onSave, enabled = canSave && page != null && !readFailed) {
                Text(stringResource(R.string.pdf_tools_save_as))
            }
        }
        val colors = LocalDocklyColors.current
        Text(
            stringResource(R.string.pdf_tools_preview),
            Modifier.padding(horizontal = DocklySpacing.lg),
            style = MaterialTheme.typography.titleLarge
        )
        if (export.fromOffice) {
            Text(
                stringResource(R.string.pdf_tools_office_preview_notice),
                Modifier.padding(horizontal = DocklySpacing.lg, vertical = DocklySpacing.sm),
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (saveFailed) {
            Text(
                stringResource(R.string.pdf_tools_save_failed),
                Modifier.padding(horizontal = DocklySpacing.lg, vertical = DocklySpacing.sm),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Box(
            Modifier.fillMaxWidth().weight(1f).padding(DocklySpacing.md),
            contentAlignment = Alignment.Center
        ) {
            val result = page
            when {
                readFailed -> Text(stringResource(R.string.pdf_tools_preview_failed))
                result != null -> Image(
                    result.bitmap.asImageBitmap(), stringResource(R.string.pdf_tools_page_count, index + 1, count),
                    Modifier.fillMaxSize(), contentScale = ContentScale.Fit
                )
                else -> CircularProgressIndicator()
            }
        }
        PdfPageNavigator(index, count) { index = it }
    }
}
