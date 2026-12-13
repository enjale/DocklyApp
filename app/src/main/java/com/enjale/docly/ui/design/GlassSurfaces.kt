package com.enjale.docly.ui.design

import android.app.ActivityManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

internal data class GlassBackdrop(val source: Backdrop, val refracts: Boolean)

internal val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

@Composable
internal fun DocklyGlassBackground(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val lowRam = remember(context) {
        context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true
    }
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !lowRam
    val source = if (supportsBlur) rememberLayerBackdrop() else null
    val opticalBackdrop = remember(source) {
        source?.let { GlassBackdrop(it, Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) }
    }
    Box(Modifier.fillMaxSize()) {
        GlassArtwork(if (source != null) Modifier.layerBackdrop(source) else Modifier)
        CompositionLocalProvider(LocalGlassBackdrop provides opticalBackdrop) { content() }
    }
}

/** Capture only the wallpaper. Foreground text never enters the blur or lens. */
@Composable
private fun GlassArtwork(modifier: Modifier) {
    val colors = LocalDocklyColors.current
    Box(modifier.fillMaxSize().drawWithCache {
        val width = size.width
        val height = size.height
        val base = Brush.linearGradient(
            listOf(colors.gradientStart, colors.gradientMiddle, colors.gradientEnd),
            start = Offset.Zero,
            end = Offset(width, height)
        )
        fun glow(x: Float, y: Float, reach: Float, color: Color) = Brush.radialGradient(
            listOf(color, color.copy(alpha = 0f)),
            center = Offset(width * x, height * y),
            radius = height * reach
        )
        val lights = listOf(
            glow(0.84f, 0.02f, 0.31f, GlassStyle.azure),
            glow(0.05f, 0.33f, 0.30f, GlassStyle.cyan),
            glow(1.04f, 0.64f, 0.36f, GlassStyle.violet),
            glow(0.18f, 0.97f, 0.29f, GlassStyle.indigo)
        )
        val ribbon = Path().apply {
            moveTo(width * 0.36f, 0f)
            cubicTo(width * 0.48f, height * 0.06f, width * 0.80f, height * 0.064f, width, height * 0.12f)
            lineTo(width, height * 0.20f)
            cubicTo(width * 0.73f, height * 0.115f, width * 0.41f, height * 0.088f, width * 0.31f, 0f)
            close()
        }
        val ribbonLight = glow(0.69f, 0.034f, 0.17f, GlassStyle.ribbon)
        val lowerRibbon = Path().apply {
            moveTo(0f, height * 0.84f)
            cubicTo(width * 0.24f, height * 0.89f, width * 0.49f, height * 0.96f, width, height * 0.975f)
            lineTo(width, height)
            cubicTo(width * 0.57f, height * 0.995f, width * 0.31f, height * 0.955f, 0f, height * 0.88f)
            close()
        }
        val lowerLight = glow(0.29f, 0.938f, 0.21f, GlassStyle.lowerRibbon)
        onDrawBehind {
            drawRect(base)
            lights.forEach { drawRect(it) }
            drawPath(ribbon, ribbonLight)
            drawPath(lowerRibbon, lowerLight)
        }
    })
}

/** Tinted highlights for repeated items. No RenderEffect or extra graphics layer. */
internal fun Modifier.glassCard(shape: Shape): Modifier = clip(shape)
    .background(
        Brush.verticalGradient(
            0f to GlassStyle.materialTint,
            0.25f to GlassStyle.surfaceTop,
            1f to GlassStyle.surfaceBottom
        )
    )
    .glassRim(shape)

private fun Modifier.glassRim(shape: Shape, polished: Boolean = false): Modifier = border(
    if (polished) 1.25.dp else 1.dp,
    Brush.linearGradient(
        0f to if (polished) GlassStyle.clearGlare else GlassStyle.rimLight,
        0.39f to GlassStyle.rimShade,
        0.65f to GlassStyle.rimShade,
        1f to GlassStyle.clearGlare
    ),
    shape
)

/** One lens over the dock material, with a tinted fallback on older devices. */
internal fun Modifier.glassSelection(dockBackdrop: LayerBackdrop?): Modifier {
    val shape = CircleShape
    val tintBrush = Brush.verticalGradient(
        0f to GlassStyle.selectionFlash,
        0.34f to Color.Transparent,
        1f to GlassStyle.selectionShade
    )
    val backdrop = if (dockBackdrop == null) {
        clip(shape).background(GlassStyle.selectionFilm)
    } else {
        drawBackdrop(
            backdrop = dockBackdrop,
            shape = { shape },
            effects = {
                lens(
                    GlassStyle.selectionLensHeight.toPx(),
                    GlassStyle.selectionLensDisplacement.toPx(),
                    depthEffect = true
                )
            },
            shadow = null,
            onDrawSurface = { drawRect(GlassStyle.selectionFilm) }
        )
    }
    return backdrop.clip(shape).drawWithCache {
        val windowLight = Brush.radialGradient(
            listOf(GlassStyle.selectionFlash, Color.Transparent),
            center = Offset(size.width * 0.31f, 0f),
            radius = size.width * 0.64f
        )
        onDrawBehind {
            drawRect(tintBrush)
            drawRect(windowLight)
        }
    }.glassRim(shape, polished = true)
}

@Composable
internal fun Modifier.opticalSurface(
    shape: CornerBasedShape,
    tint: Color,
    polished: Boolean = false,
    exportedBackdrop: LayerBackdrop? = null
): Modifier {
    val glass = LocalGlassBackdrop.current
    if (glass == null) return glassCard(shape)

    val reflection = remember {
        Brush.verticalGradient(
            0f to GlassStyle.reflection,
            0.25f to Color.Transparent,
            0.72f to Color.Transparent,
            1f to GlassStyle.reflectedEdge
        )
    }
    return drawBackdrop(
        backdrop = glass.source,
        exportedBackdrop = exportedBackdrop,
        shape = { shape },
        effects = {
            if (glass.refracts) {
                vibrancy()
                blur((if (polished) GlassStyle.chromeBlur else GlassStyle.refractiveBlur).toPx())
                lens(
                    (if (polished) GlassStyle.chromeLensHeight else GlassStyle.lensHeight).toPx(),
                    (if (polished) GlassStyle.chromeLensDisplacement else GlassStyle.lensDisplacement).toPx(),
                    depthEffect = true,
                    chromaticAberration = polished
                )
            } else {
                blur(GlassStyle.frostedBlur.toPx())
            }
        },
        onDrawSurface = {
            drawRect(tint)
            drawRect(reflection)
        }
    ).clip(shape).glassRim(shape, polished)
}

@Composable
internal fun Modifier.dockGlassSurface(exportedBackdrop: LayerBackdrop? = null): Modifier =
    opticalSurface(CircleShape, LocalDocklyColors.current.dockBackground, polished = true, exportedBackdrop = exportedBackdrop)

/** Broad PDF surfaces use the dock's polished rim with an inexpensive, legible tint. */
internal fun Modifier.pdfGlassPanel(shape: Shape): Modifier = clip(shape)
    .background(
        Brush.verticalGradient(
            0f to GlassStyle.pdfPanelHighlight,
            0.28f to GlassStyle.pdfPanelTint,
            1f to GlassStyle.pdfPanelBase
        )
    )
    .glassRim(shape, polished = true)

internal fun Modifier.dialogSurface(colors: DocklyColors, shape: Shape): Modifier =
    if (colors.isGlass) clip(shape).background(GlassStyle.modalBackground).glassRim(shape)
    else docklySurface(colors, shape)
