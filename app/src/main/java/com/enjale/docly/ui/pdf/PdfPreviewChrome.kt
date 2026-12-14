package com.enjale.docly.ui.pdf

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.enjale.docly.R
import com.enjale.docly.ui.design.*
import kotlin.math.roundToInt

@Composable
internal fun PdfPreviewHeader(
    @StringRes backLabel: Int,
    canClose: Boolean,
    canSave: Boolean,
    onClose: () -> Unit,
    onSave: () -> Unit,
    menu: @Composable () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = DocklySpacing.md, vertical = DocklySpacing.xs),
        contentAlignment = Alignment.Center) {
        val stacked = maxWidth < PdfPreviewLayout.headerStackWidth || LocalDensity.current.fontScale > PdfPreviewLayout.headerTextScaleLimit
        val headerWidth = Modifier.widthIn(max = PdfPreviewLayout.maxChromeWidth).fillMaxWidth()
        if (stacked) {
            Column(headerWidth, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                    PreviewTitle(backLabel, canClose, onClose, Modifier.weight(1f))
                    menu()
                }
                PreviewSaveButton(canSave, onSave)
            }
        } else {
            Row(headerWidth, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                PreviewTitle(backLabel, canClose, onClose, Modifier.weight(1f))
                PreviewSaveButton(canSave, onSave)
                menu()
            }
        }
    }
}

@Composable
private fun PreviewTitle(@StringRes backLabel: Int, enabled: Boolean, onClose: () -> Unit, modifier: Modifier) {
    Row(modifier.pdfPreviewChrome(optical = true).padding(end = DocklySpacing.sm), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose, enabled = enabled, modifier = Modifier.size(PdfEditorLayout.headerControl)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(backLabel), Modifier.size(PdfEditorLayout.headerIcon))
        }
        Text(stringResource(R.string.pdf_tools_preview), style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PreviewSaveButton(enabled: Boolean, onSave: () -> Unit) {
    val colors = LocalDocklyColors.current
    Button(
        onClick = onSave, enabled = enabled,
        modifier = Modifier.heightIn(min = PdfEditorLayout.headerControl)
            .then(if (enabled) Modifier.pdfPreviewPrimary() else Modifier),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = DocklySpacing.md),
        colors = if (colors.isGlass) ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = colors.textPrimary)
            else ButtonDefaults.buttonColors()
    ) {
        Icon(Icons.Outlined.FileDownload, null, Modifier.size(PdfEditorLayout.toolIcon))
        Spacer(Modifier.width(DocklySpacing.xs))
        Text(stringResource(R.string.pdf_tools_save_as))
    }
}

@Composable
internal fun PdfPreviewMenu(
    enabled: Boolean,
    busy: Boolean,
    hasPages: Boolean,
    continuous: Boolean,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onFullScreen: () -> Unit,
    onThumbnails: () -> Unit,
    onContinuous: () -> Unit,
    onInfo: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        PreviewCircleButton(Icons.Outlined.MoreVert, R.string.pdf_preview_options, enabled && !busy, busy) { expanded = true }
        PreviewPopup(expanded, { expanded = false }) {
            fun select(action: () -> Unit) { expanded = false; action() }
            PreviewMenuItem(Icons.Outlined.Share, R.string.pdf_preview_share, hasPages) { select(onShare) }
            PreviewMenuItem(Icons.Outlined.Print, R.string.pdf_preview_print, hasPages) { select(onPrint) }
            PreviewMenuDivider()
            PreviewMenuItem(Icons.Outlined.Fullscreen, R.string.pdf_preview_fullscreen, hasPages) { select(onFullScreen) }
            PreviewMenuItem(Icons.Outlined.GridView, R.string.pdf_preview_thumbnails, hasPages) { select(onThumbnails) }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.pdf_preview_continuous)) },
                onClick = { select(onContinuous) }, enabled = hasPages,
                leadingIcon = { Icon(Icons.Outlined.SwapVert, null) },
                trailingIcon = { Switch(checked = continuous, onCheckedChange = null, enabled = hasPages) },
                modifier = Modifier.semantics { toggleableState = ToggleableState(continuous) }
            )
            PreviewMenuDivider()
            PreviewMenuItem(Icons.Outlined.Info, R.string.pdf_preview_info, hasPages) { select(onInfo) }
        }
    }
}

@Composable
private fun PreviewMenuItem(icon: ImageVector, @StringRes label: Int, enabled: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = onClick, enabled = enabled,
        leadingIcon = { Icon(icon, null) })
}

@Composable
private fun PreviewMenuDivider() {
    HorizontalDivider(Modifier.padding(horizontal = DocklySpacing.md, vertical = DocklySpacing.xs),
        color = LocalDocklyColors.current.divider)
}

@Composable
private fun PreviewPopup(expanded: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalDocklyColors.current
    val shape = RoundedCornerShape(DocklyShapes.dialog)
    DropdownMenu(expanded, onDismiss, modifier = Modifier.widthIn(max = PdfPreviewLayout.menuWidth)
        .then(if (colors.isGlass) Modifier.clip(shape).pdfGlassSheetPaint(shape) else Modifier),
        shape = shape, containerColor = if (colors.isGlass) Color.Transparent else colors.surface,
        content = content)
}

@Composable
internal fun PreviewCircleButton(
    icon: ImageVector, @StringRes label: Int, enabled: Boolean = true, busy: Boolean = false,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = modifier.size(PdfEditorLayout.headerControl).pdfPreviewChrome()) {
        if (busy) CircularProgressIndicator(Modifier.size(PdfEditorLayout.toolIcon), strokeWidth = GlassStyle.pdfRimWidth)
        else Icon(icon, stringResource(label), Modifier.size(PdfEditorLayout.headerIcon))
    }
}

@Composable
internal fun PdfPreviewArrows(index: Int, count: Int, onPage: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = DocklySpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        PreviewCircleButton(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, R.string.pdf_tools_previous_page,
            enabled = index > 0) { onPage(index - 1) }
        PreviewCircleButton(Icons.AutoMirrored.Outlined.KeyboardArrowRight, R.string.pdf_tools_next_page,
            enabled = index + 1 < count) { onPage(index + 1) }
    }
}

@Composable
internal fun PdfPreviewCounter(index: Int, count: Int) {
    Box(Modifier.heightIn(min = PdfPreviewLayout.counterHeight).pdfPreviewChrome()
        .padding(horizontal = DocklySpacing.lg, vertical = DocklySpacing.xs), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.pdf_tools_page_count, index + 1, count), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun PdfPreviewToolbar(zoom: Float, onZoom: (Float) -> Unit, onFit: () -> Unit, onRotate: () -> Unit) {
    var zoomOpen by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().padding(horizontal = DocklySpacing.md, vertical = DocklySpacing.sm), contentAlignment = Alignment.Center) {
        Row(Modifier.widthIn(max = PdfPreviewLayout.maxChromeWidth).fillMaxWidth().heightIn(min = PdfPreviewLayout.toolbarHeight)
            .pdfPreviewChrome(optical = true).padding(DocklySpacing.xs), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                PreviewTool(Icons.Outlined.ZoomIn, R.string.pdf_preview_zoom, Modifier.fillMaxWidth()) { zoomOpen = true }
                PreviewPopup(zoomOpen, { zoomOpen = false }) {
                    Row(Modifier.padding(horizontal = DocklySpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onZoom((zoom - PdfPreviewLayout.zoomStep).coerceAtLeast(PdfPreviewLayout.minZoom)) },
                            enabled = zoom > PdfPreviewLayout.minZoom) {
                            Icon(Icons.Outlined.Remove, stringResource(R.string.pdf_preview_zoom_decrease))
                        }
                        Text(stringResource(R.string.pdf_preview_zoom_percent, (zoom * 100).roundToInt()),
                            Modifier.padding(horizontal = DocklySpacing.md))
                        IconButton(onClick = { onZoom((zoom + PdfPreviewLayout.zoomStep).coerceAtMost(PdfPreviewLayout.maxZoom)) },
                            enabled = zoom < PdfPreviewLayout.maxZoom) {
                            Icon(Icons.Outlined.Add, stringResource(R.string.pdf_preview_zoom_increase))
                        }
                    }
                }
            }
            VerticalDivider(Modifier.height(PdfPreviewLayout.toolbarDividerHeight), color = LocalDocklyColors.current.divider)
            PreviewTool(Icons.Outlined.CropFree, R.string.pdf_preview_fit, Modifier.weight(1f), onFit)
            VerticalDivider(Modifier.height(PdfPreviewLayout.toolbarDividerHeight), color = LocalDocklyColors.current.divider)
            PreviewTool(Icons.Outlined.Refresh, R.string.pdf_preview_rotate, Modifier.weight(1f), onRotate)
        }
    }
}

@Composable
private fun PreviewTool(icon: ImageVector, @StringRes label: Int, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.heightIn(min = PdfEditorLayout.headerControl).clickable(role = Role.Button, onClick = onClick)
        .padding(vertical = DocklySpacing.xs), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs, Alignment.CenterVertically)) {
        Icon(icon, null, Modifier.size(PdfEditorLayout.headerIcon))
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
    }
}
