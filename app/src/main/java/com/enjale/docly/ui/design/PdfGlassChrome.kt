package com.enjale.docly.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.abs

@Composable
internal fun PdfCommandRail(selected: Int?, slots: Int, content: @Composable RowScope.() -> Unit) {
    if (!LocalDocklyColors.current.isGlass) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = DocklySpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(DocklySpacing.xs),
            content = content
        )
        return
    }

    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val position = remember { Animatable(selected?.toFloat() ?: 0f) }
    val visibility by animateFloatAsState(
        if (selected == null) 0f else 1f,
        tween(DocklyMotion.dockTintDurationMillis, easing = DocklyMotion.glide),
        label = "PDF tool lens visibility"
    )
    val settled by remember(selected) {
        derivedStateOf {
            selected != null && !position.isRunning && abs(position.value - selected) < 0.003f
        }
    }
    LaunchedEffect(selected) {
        selected?.let {
            val distance = abs(position.value - it)
            if (distance > 0f) {
                position.animateTo(it.toFloat(), tween(DocklyMotion.dockSlideMillis(distance), easing = DocklyMotion.glide))
            }
        }
    }
    val backdrop = if (LocalGlassBackdrop.current?.refracts == true) rememberLayerBackdrop() else null
    Box(
        Modifier.fillMaxWidth().padding(horizontal = DocklyDimensions.dockMargin)
            .height(PdfEditorLayout.glassRailHeight).dockGlassSurface(backdrop).padding(DocklySpacing.xs),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier.fillMaxWidth(1f / slots).fillMaxHeight()
                .graphicsLayer {
                    translationX = size.width * direction * position.value
                    alpha = visibility
                    val stretch = (abs(position.velocity) / slots).coerceAtMost(1f)
                    scaleX = 0.90f + DocklyMotion.dockStretch * stretch
                    scaleY = 1f - 0.045f * stretch
                }
                .glassSelection(if (settled) backdrop else null)
        )
        Row(Modifier.fillMaxSize(), content = content)
    }
}

@Composable
internal fun Modifier.pdfGlassHeader(): Modifier =
    if (LocalDocklyColors.current.isGlass) {
        padding(horizontal = DocklyDimensions.dockMargin, vertical = DocklySpacing.xs)
            .dockGlassSurface()
            .padding(horizontal = DocklySpacing.xs)
    } else {
        padding(horizontal = DocklySpacing.sm)
    }
