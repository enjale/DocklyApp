package com.enjale.docly.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.abs

@Composable
internal fun PdfCommandRail(selected: Int?, slots: Int, sheetVisible: Boolean, content: @Composable RowScope.() -> Unit) {
    val colors = LocalDocklyColors.current
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val position = remember { Animatable(selected?.toFloat() ?: 0f) }
    val visibility by animateFloatAsState(
        if (selected == null) 0f else 1f,
        tween(DocklyMotion.dockTintDurationMillis, easing = DocklyMotion.glide),
        label = "PDF tool highlight visibility"
    )
    val settled by remember(selected) {
        derivedStateOf {
            selected != null && !position.isRunning && abs(position.value - selected) < 0.003f
        }
    }
    LaunchedEffect(selected) {
        if (selected == null) return@LaunchedEffect
        val target = selected.toFloat()
        val distance = abs(position.value - target)
        if (visibility == 0f) {
            position.snapTo(target)
        } else if (distance > 0f) {
            position.animateTo(target, tween(DocklyMotion.dockSlideMillis(distance), easing = DocklyMotion.glide))
        }
    }
    val backdrop = if (colors.isGlass && LocalGlassBackdrop.current?.refracts == true) rememberLayerBackdrop() else null
    val highlight = if (colors.isGlass) {
        Modifier.glassSelection(if (!sheetVisible && settled) backdrop else null)
    } else {
        Modifier.background(colors.dockSelected, CircleShape)
    }
    Box(
        Modifier.fillMaxWidth().padding(horizontal = PdfEditorLayout.glassPanelInset)
            .heightIn(min = PdfEditorLayout.commandRailHeight).pdfChromeCapsule(backdrop).padding(DocklySpacing.xs),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.matchParentSize()) {
            Box(
                Modifier.align(Alignment.CenterStart).fillMaxWidth(1f / slots).fillMaxHeight()
                    .graphicsLayer {
                        translationX = size.width * direction * position.value
                        alpha = visibility
                        val stretch = (abs(position.velocity) / slots).coerceAtMost(1f)
                        scaleX = 0.90f + DocklyMotion.dockStretch * stretch
                        scaleY = 1f - 0.045f * stretch
                    }
                    .then(highlight)
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
internal fun Modifier.pdfEditorHeader(): Modifier =
    padding(horizontal = PdfEditorLayout.glassPanelInset, vertical = DocklySpacing.xs)
        .pdfChromeCapsule()
        .padding(horizontal = DocklySpacing.xs)

@Composable
internal fun Modifier.pdfPreviewBadge(): Modifier {
    val colors = LocalDocklyColors.current
    return when {
        colors.isGlass -> pdfGlassControl(CircleShape, selected = true)
        LocalAppearanceMode.current == AppearanceMode.Light -> background(PdfEditorLayout.workspaceLightTop, CircleShape)
        else -> background(colors.surfaceVariant, CircleShape)
    }
}

@Composable
internal fun Modifier.pdfPreviewChrome(optical: Boolean = false): Modifier {
    val colors = LocalDocklyColors.current
    return when {
        colors.isGlass && optical -> pdfOpticalCapsule()
        colors.isGlass -> pdfGlassPanel(CircleShape)
        else -> docklySurface(colors, CircleShape)
    }
}

@Composable
internal fun Modifier.pdfPreviewDockIndicator(): Modifier {
    val colors = LocalDocklyColors.current
    return if (colors.isGlass) pdfGlassControl(CircleShape)
    else background(colors.surfaceVariant, CircleShape)
}

@Composable
internal fun Modifier.pdfPreviewPrimary(): Modifier {
    val colors = LocalDocklyColors.current
    return if (colors.isGlass) background(GlassStyle.pdfPrimaryTint, CircleShape)
        .pdfGlassControl(CircleShape, selected = true) else this
}

@Composable
internal fun Modifier.pdfGlassHeader(): Modifier =
    if (LocalDocklyColors.current.isGlass) {
        pdfEditorHeader()
    } else {
        padding(horizontal = DocklySpacing.sm)
    }

@Composable
private fun Modifier.pdfChromeCapsule(backdrop: LayerBackdrop? = null): Modifier {
    val colors = LocalDocklyColors.current
    return if (colors.isGlass) pdfOpticalCapsule(backdrop) else docklySurface(colors, CircleShape)
}

@Composable
private fun Modifier.pdfOpticalCapsule(backdrop: LayerBackdrop? = null): Modifier = opticalSurface(
    shape = CircleShape,
    tint = GlassStyle.pdfChromeTint,
    polished = true,
    exportedBackdrop = backdrop,
    fallback = Modifier.pdfGlassPanel(CircleShape)
)

internal fun Modifier.pdfGlassPanel(shape: Shape): Modifier = pdfGlassShadow(shape).clip(shape)
    .background(Brush.verticalGradient(listOf(GlassStyle.pdfPanelTop, GlassStyle.pdfPanelBottom)))
    .pdfGlassFinish(shape, selected = false)

/** The moving sheet layer provides the clip and shadow for this paint. */
internal fun Modifier.pdfGlassSheetPaint(shape: Shape): Modifier =
    background(Brush.verticalGradient(listOf(GlassStyle.pdfSheetTop, GlassStyle.pdfSheetBottom)))
        .pdfGlassFinish(shape, selected = false)

/** Repeated controls use paint only. The editor rail owns the moving backdrop lens. */
internal fun Modifier.pdfGlassControl(shape: Shape, selected: Boolean = false): Modifier =
    clip(shape).pdfGlassFinish(shape, selected)

private fun Modifier.pdfGlassFinish(shape: Shape, selected: Boolean): Modifier = this
    .background(Brush.linearGradient(
        0f to if (selected) GlassStyle.pdfSelectedHighlight else GlassStyle.pdfControlHighlight,
        0.48f to if (selected) GlassStyle.pdfSelectedTint else GlassStyle.pdfControlTint,
        1f to GlassStyle.pdfControlShade
    ))
    .border(GlassStyle.pdfRimWidth, Brush.linearGradient(
        0f to if (selected) GlassStyle.pdfRimGlint else GlassStyle.pdfControlBorder,
        0.48f to GlassStyle.pdfRimShade,
        1f to if (selected) GlassStyle.pdfControlBorder else GlassStyle.pdfRimShade
    ), shape)

internal fun Modifier.pdfGlassShadow(shape: Shape): Modifier = dropShadow(
    shape,
    Shadow(
        radius = GlassStyle.pdfShadowRadius,
        color = GlassStyle.pdfShadow,
        offset = DpOffset(0.dp, GlassStyle.pdfShadowOffset)
    )
)
