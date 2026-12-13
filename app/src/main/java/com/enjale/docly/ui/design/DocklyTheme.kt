package com.enjale.docly.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

val LocalDocklyColors = compositionLocalOf { DocklyPalette.light }
val LocalAppearanceMode = compositionLocalOf { AppearanceMode.Light }

@Composable
fun DocklyTheme(
    mode: AppearanceMode = if (isSystemInDarkTheme()) AppearanceMode.Dark else AppearanceMode.Light,
    content: @Composable () -> Unit
) {
    val colors = when (mode) {
        AppearanceMode.Light -> DocklyPalette.light
        AppearanceMode.Dark -> DocklyPalette.dark
        AppearanceMode.LiquidGlass -> DocklyPalette.liquidGlass
    }
    val light = mode == AppearanceMode.Light
    val popupSurface = if (colors.isGlass) GlassStyle.modalBackground else colors.surface
    val scheme = (if (light) lightColorScheme() else darkColorScheme()).copy(
        primary = colors.primary,
        primaryContainer = colors.primaryContainer,
        onPrimaryContainer = colors.textPrimary,
        background = colors.background,
        onBackground = colors.textPrimary,
        surface = popupSurface,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.surfaceVariant,
        onSurfaceVariant = colors.textSecondary,
        surfaceTint = popupSurface,
        surfaceContainerLowest = popupSurface,
        surfaceContainerLow = popupSurface,
        surfaceContainer = popupSurface,
        surfaceContainerHigh = popupSurface,
        surfaceContainerHighest = colors.surfaceSecondary,
        outline = colors.border,
        outlineVariant = colors.divider
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalDocklyColors provides colors, LocalAppearanceMode provides mode) {
            content()
        }
    }
}

@Composable
fun DocklyBackground(content: @Composable () -> Unit) {
    val colors = LocalDocklyColors.current
    if (colors.isGlass) {
        DocklyGlassBackground(content)
    } else {
        Box(Modifier.fillMaxSize().background(colors.background)) { content() }
    }
}
