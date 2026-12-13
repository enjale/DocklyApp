package com.enjale.docly.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

internal fun Modifier.lightShadow(
    color: Color,
    shape: Shape = CircleShape,
    floating: Boolean = false
) = dropShadow(
    shape,
    Shadow(
        radius = if (floating) 14.dp else 8.dp,
        color = color.copy(alpha = if (floating) 0.12f else 0.055f),
        offset = DpOffset(0.dp, if (floating) 5.dp else 3.dp)
    )
)

internal fun Modifier.docklySurface(colors: DocklyColors, shape: Shape): Modifier {
    if (colors.isGlass) return glassCard(shape)
    val light = colors == DocklyPalette.light
    val base = if (light) lightShadow(colors.shadow, shape) else this
    return base.clip(shape)
        .background(colors.surface)
        .border(if (light) 0.5.dp else 1.dp, colors.border, shape)
}
