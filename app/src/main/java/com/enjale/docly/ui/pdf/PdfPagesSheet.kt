package com.enjale.docly.ui.pdf

import android.text.StaticLayout
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.*
import com.enjale.docly.ui.design.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun PdfPagesSheet(editor: PdfEditorState, onDismiss: () -> Unit) {
    var reorder by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }
    val count = editor.draft.pages.size
    val canAdd = count < MAX_DRAFT_PAGES
    PdfEditorSheet(R.string.pdf_editor_pages, R.string.pdf_editor_pages_detail, Icons.Outlined.Description, onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
            PageAction(Icons.Outlined.AddBox, R.string.pdf_tools_add_page, R.string.pdf_editor_add_page_detail, enabled = canAdd) {
                editor.addPage()
            }
            PageAction(Icons.Outlined.ContentCopy, R.string.pdf_editor_duplicate_page, R.string.pdf_editor_duplicate_page_detail,
                enabled = editor.canDuplicatePage) { editor.duplicatePage() }
            PageAction(Icons.Outlined.DeleteOutline, R.string.pdf_tools_remove_page, R.string.pdf_editor_remove_page_detail,
                enabled = count > 1, danger = true) { delete = true }
            PageAction(Icons.Outlined.SwapVert, R.string.pdf_editor_reorder_pages, R.string.pdf_editor_reorder_pages_detail,
                enabled = count > 1) { reorder = !reorder }
            if (delete && count > 1) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { delete = false }) { Text(stringResource(android.R.string.cancel)) }
                    TextButton(onClick = { editor.deletePage(); delete = false }) { Text(stringResource(R.string.pdf_tools_remove_page)) }
                }
            }
            if (reorder && count > 1) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
                    TextButton(onClick = { editor.movePage(editor.pageIndex - 1) }, enabled = editor.pageIndex > 0) {
                        Text(stringResource(R.string.pdf_editor_page_move_left))
                    }
                    TextButton(onClick = { editor.movePage(editor.pageIndex + 1) }, enabled = editor.pageIndex + 1 < count) {
                        Text(stringResource(R.string.pdf_editor_page_move_right))
                    }
                    TextButton(onClick = { reorder = false }) { Text(stringResource(R.string.pdf_editor_done_typing)) }
                }
            }
        }
        Text(stringResource(R.string.pdf_editor_document_pages), style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)) {
            items(editor.draft.pages.indices.toList()) { index ->
                PageThumbnail(editor.draft.pages[index], index, editor.pageIndex == index) {
                    editor.goTo(index)
                    delete = false
                    if (!reorder) onDismiss()
                }
            }
            if (canAdd) item {
                OutlinedButton(
                    onClick = editor::addPage,
                    modifier = Modifier.width(PdfEditorLayout.sheetThumbnailWidth).aspectRatio(PDF_PAGE_WIDTH.toFloat() / PDF_PAGE_HEIGHT),
                    shape = RoundedCornerShape(DocklyShapes.small), contentPadding = PaddingValues(DocklySpacing.xs)
                ) { Icon(Icons.Outlined.Add, stringResource(R.string.pdf_tools_add_page)) }
            }
        }
    }
}

@Composable
private fun PageAction(
    icon: ImageVector, @StringRes label: Int, @StringRes detail: Int, enabled: Boolean, danger: Boolean = false, onClick: () -> Unit
) {
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val corner = RoundedCornerShape(DocklyShapes.document)
    Row(
        Modifier.fillMaxWidth().clip(corner).background(if (light) PdfEditorLayout.inspectorLightTop else colors.surfaceVariant)
            .clickable(enabled = enabled, onClick = onClick).padding(DocklySpacing.sm),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)
    ) {
        Box(Modifier.size(PdfEditorLayout.panelControlHeight).background(
            if (danger && light) PdfEditorLayout.deleteTileLight else if (light) PdfEditorLayout.activeTileLight else colors.primaryContainer,
            RoundedCornerShape(DocklyShapes.medium)
        ), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(PdfEditorLayout.toolIcon),
                tint = if (!enabled) colors.textDisabled else if (danger) MaterialTheme.colorScheme.error else colors.dockSelectedIcon)
        }
        Column {
            Text(stringResource(label), fontWeight = FontWeight.SemiBold,
                color = if (enabled) colors.textPrimary else colors.textDisabled,
                style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(detail), color = if (enabled) colors.textSecondary else colors.textDisabled,
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PageThumbnail(page: PdfDraftPage, index: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalDocklyColors.current
    val shapes = RoundedCornerShape(DocklyShapes.small)
    val text by produceState<Map<Long, StaticLayout>>(emptyMap(), page) {
        value = emptyMap()
        value = withContext(Dispatchers.Default) {
            page.elements.filterIsInstance<PdfElement.Text>().filter { it.value.isNotBlank() }
                .associate { it.id to draftTextLayout(it) }
        }
    }
    Column(
        Modifier.width(PdfEditorLayout.sheetThumbnailWidth).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)
    ) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(PDF_PAGE_WIDTH.toFloat() / PDF_PAGE_HEIGHT).clip(shapes)
            .background(PdfEditorLayout.paper).border(PdfEditorLayout.selectionBorder / 2,
                if (selected) PdfEditorLayout.sheetPrimary else colors.border, shapes)) {
            drawIntoCanvas { surface ->
                val native = surface.nativeCanvas
                val save = native.save()
                native.scale(size.width / PDF_PAGE_WIDTH, size.height / PDF_PAGE_HEIGHT)
                for (element in page.elements) when (element) {
                    is PdfElement.Shape -> native.drawDraftShape(element, element.frame.rect())
                    is PdfElement.Text -> text[element.id]?.let { layout ->
                        val origin = native.save()
                        native.translate(element.frame.x * PDF_PAGE_WIDTH, element.frame.y * PDF_PAGE_HEIGHT)
                        layout.draw(native)
                        native.restoreToCount(origin)
                    }
                    is PdfElement.Image -> {
                        val frame = element.visibleFrame
                        native.drawDraftShape(PdfElement.Shape(element.id, PdfShape.Rectangle, PdfInk.Lavender, frame), frame.rect())
                    }
                }
                native.restoreToCount(save)
            }
        }
        Text((index + 1).toString(), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.labelMedium)
    }
}
