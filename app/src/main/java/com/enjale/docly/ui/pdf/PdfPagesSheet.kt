package com.enjale.docly.ui.pdf

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.*
import com.enjale.docly.ui.design.*

@Composable
internal fun PdfPagesSheet(
    editor: PdfEditorState,
    changingOrientation: Boolean,
    onOrientationChange: (PdfPageOrientation) -> Unit,
    onDismiss: () -> Unit
) {
    var showOrientation by remember { mutableStateOf(false) }
    val count = editor.draft.pages.size
    val canAdd = count < MAX_DRAFT_PAGES
    val orientation = editor.documentOrientation
    PdfEditorSheet(R.string.pdf_editor_pages, R.string.pdf_editor_pages_detail, Icons.Outlined.Description, onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
            PageAction(Icons.Outlined.AddBox, R.string.pdf_tools_add_page, R.string.pdf_editor_add_page_detail, enabled = canAdd) {
                editor.addPage()
            }
            PageAction(Icons.Outlined.ContentCopy, R.string.pdf_editor_duplicate_page, R.string.pdf_editor_duplicate_page_detail,
                enabled = editor.canDuplicatePage) { editor.duplicatePage() }
            PageAction(Icons.Outlined.ScreenRotation, R.string.pdf_editor_document_orientation,
                orientation?.label ?: R.string.pdf_editor_mixed_orientations, enabled = !changingOrientation) {
                showOrientation = !showOrientation
            }
            if (showOrientation) PageOrientationOptions(orientation, !changingOrientation, onOrientationChange)
            PageAction(Icons.Outlined.DeleteOutline, R.string.pdf_tools_remove_page, R.string.pdf_editor_remove_page_detail,
                enabled = count > 1, danger = true, onClick = editor::deletePage)
        }
        Text(stringResource(R.string.pdf_editor_document_pages), style = MaterialTheme.typography.titleSmall)
        PdfPageThumbnailStrip(editor, canAdd) { index ->
            editor.goTo(index)
            onDismiss()
        }
    }
}

internal val PdfPageOrientation.label: Int
    @StringRes get() = when (this) {
        PdfPageOrientation.Portrait -> R.string.pdf_editor_page_portrait
        PdfPageOrientation.Landscape -> R.string.pdf_editor_page_landscape
    }

@Composable
private fun PageOrientationOptions(current: PdfPageOrientation?, enabled: Boolean, onSelect: (PdfPageOrientation) -> Unit) {
    val colors = LocalDocklyColors.current
    val shape = if (colors.isGlass) CircleShape else RoundedCornerShape(DocklyShapes.medium)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
        for (orientation in PdfPageOrientation.entries) {
            val selected = orientation == current
            FilterChip(
                selected = selected, enabled = enabled, onClick = { onSelect(orientation) },
                modifier = Modifier.weight(1f).then(
                    if (colors.isGlass) Modifier.pdfGlassControl(shape, selected = selected) else Modifier
                ),
                shape = shape,
                label = { Text(stringResource(orientation.label)) },
                leadingIcon = if (selected) {
                    { Icon(Icons.Outlined.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    labelColor = colors.textPrimary,
                    selectedContainerColor = if (colors.isGlass) Color.Transparent else colors.primaryContainer,
                    selectedLabelColor = colors.textPrimary,
                    selectedLeadingIconColor = colors.textPrimary
                ),
                border = if (colors.isGlass) null else FilterChipDefaults.filterChipBorder(enabled = enabled, selected = selected)
            )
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
    val surface = if (colors.isGlass) Modifier.pdfGlassControl(corner)
        else Modifier.clip(corner).background(if (light) PdfEditorLayout.inspectorLightTop else colors.surfaceVariant)
    val badge = if (colors.isGlass) Modifier.pdfGlassControl(CircleShape, selected = enabled && !danger)
        else Modifier.background(
            if (danger && light) PdfEditorLayout.deleteTileLight else if (light) PdfEditorLayout.activeTileLight else colors.primaryContainer,
            RoundedCornerShape(DocklyShapes.medium)
        )
    Row(
        Modifier.fillMaxWidth().then(surface)
            .clickable(enabled = enabled, onClick = onClick).padding(DocklySpacing.sm),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)
    ) {
        Box(Modifier.size(PdfEditorLayout.panelControlHeight).then(badge), contentAlignment = Alignment.Center) {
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
