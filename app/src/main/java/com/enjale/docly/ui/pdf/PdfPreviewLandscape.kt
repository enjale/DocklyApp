package com.enjale.docly.ui.pdf

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.enjale.docly.R
import com.enjale.docly.ui.design.*

@Composable
internal fun PdfPreviewLandscape(
    index: Int,
    count: Int,
    zoom: Float,
    onZoom: (Float) -> Unit,
    onFit: () -> Unit,
    onRotate: () -> Unit,
    modifier: Modifier,
    viewport: @Composable (Modifier, Dp) -> Unit
) {
    val layout = PdfLandscapePreviewStyle
    val textScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.padding(
        start = DocklySpacing.md, end = DocklySpacing.md, top = layout.bodyTopInset, bottom = layout.bodyBottomInset
    )) {
        val minRailWidth = layout.minRailWidth + layout.railFontScaleSpace * (textScale - 1f).coerceIn(0f, 1f)
        val railWidth = (maxWidth * layout.railWidthFraction).coerceIn(minRailWidth, layout.maxRailWidth)
        val paperInset = ((maxWidth - railWidth - DocklySpacing.md) * layout.paperEndInsetFraction)
            .coerceIn(Dp.Hairline, layout.maxPaperEndInset)
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)) {
            LandscapePreviewRail(Modifier.width(railWidth).fillMaxHeight(), index, count, zoom, onZoom, onFit, onRotate)
            viewport(Modifier.weight(1f).fillMaxHeight(), paperInset)
        }
    }
}

@Composable
private fun LandscapePreviewRail(
    modifier: Modifier,
    index: Int,
    count: Int,
    zoom: Float,
    onZoom: (Float) -> Unit,
    onFit: () -> Unit,
    onRotate: () -> Unit
) {
    var showZoom by rememberSaveable { mutableStateOf(true) }
    val hasPages = count > 0
    val colors = LocalDocklyColors.current
    val shape = RoundedCornerShape(PdfLandscapePreviewStyle.railCorner)
    val surface = if (colors.isGlass) Modifier.pdfGlassPanel(shape) else Modifier.docklySurface(colors, shape)
    BoxWithConstraints(modifier.then(surface).padding(horizontal = DocklySpacing.sm, vertical = DocklySpacing.sm)) {
        val zoomHeight = if (showZoom) PdfEditorLayout.headerControl + DocklySpacing.xs else Dp.Hairline
        val counterHeight = PdfPreviewLayout.counterHeight * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val pinIndicators = hasPages && maxHeight >= zoomHeight + counterHeight + PdfEditorLayout.headerControl + DocklySpacing.xs
        val scroll = Modifier.verticalScroll(rememberScrollState())
        Column(Modifier.fillMaxSize().then(if (pinIndicators) Modifier else scroll),
            verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
            val tools = if (pinIndicators) Modifier.weight(1f).then(scroll) else Modifier
            Column(tools.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
                LandscapePreviewTool(Icons.Outlined.ZoomIn, R.string.pdf_preview_zoom, hasPages, showZoom) { showZoom = !showZoom }
                LandscapePreviewTool(Icons.Outlined.CropFree, R.string.pdf_preview_fit, hasPages, onClick = onFit)
                LandscapePreviewTool(Icons.Outlined.Refresh, R.string.pdf_preview_rotate, hasPages, onClick = onRotate)
            }
            if (hasPages) {
                if (showZoom) PreviewZoomControls(zoom, onZoom, Modifier.fillMaxWidth().pdfPreviewDockIndicator(), wide = true)
                PdfPreviewCounter(index, count, wide = true)
            }
        }
    }
}

@Composable
private fun LandscapePreviewTool(
    icon: ImageVector,
    @StringRes label: Int,
    enabled: Boolean,
    selected: Boolean? = null,
    onClick: () -> Unit
) {
    val colors = LocalDocklyColors.current
    val active = enabled && selected == true
    val highlight = when {
        !active -> Modifier
        colors.isGlass -> Modifier.pdfGlassControl(CircleShape, selected = true)
        else -> Modifier.background(colors.dockSelected, CircleShape)
    }
    val interaction = if (selected == null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        else Modifier.selectable(selected = active, enabled = enabled, role = Role.Button, onClick = onClick)
    val tint = when {
        !enabled -> colors.textDisabled
        active -> colors.dockSelectedIcon
        else -> colors.textPrimary
    }
    Row(Modifier.fillMaxWidth().heightIn(min = PdfEditorLayout.headerControl).clip(CircleShape)
        .then(highlight).then(interaction).padding(horizontal = DocklySpacing.md, vertical = DocklySpacing.xs),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)) {
        Icon(icon, null, Modifier.size(DocklyDimensions.icon), tint = tint)
        Text(stringResource(label), color = tint, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}
