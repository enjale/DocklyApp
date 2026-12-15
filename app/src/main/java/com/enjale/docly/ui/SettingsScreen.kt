package com.enjale.docly.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.enjale.docly.ui.design.*

private data class Setting(val title: String, val symbol: DockSymbol)
private val settings = listOf(
    Setting("Appearance", DockSymbol.Settings),
    Setting("Notifications", DockSymbol.Bell),
    Setting("Storage", DockSymbol.Files),
    Setting("Document viewer", DockSymbol.File),
    Setting("Language", DockSymbol.Language),
    Setting("Privacy", DockSymbol.Privacy),
    Setting("About", DockSymbol.Info)
)

@Composable
internal fun SettingsScreen(onAppearance: () -> Unit) {
    DocklyTabPage("Settings", "Customize Dockly to your liking.") {
        if (LocalDocklyWideLayout.current) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)) {
                SettingsGroup(settings.take(4), Modifier.weight(1f).fillMaxHeight(), onAppearance)
                SettingsGroup(settings.drop(4), Modifier.weight(1f).fillMaxHeight(), onAppearance)
            }
        } else {
            SettingsGroup(settings, Modifier.fillMaxWidth(), onAppearance)
        }
    }
}

@Composable
private fun SettingsGroup(items: List<Setting>, modifier: Modifier, onAppearance: () -> Unit) {
    val colors = LocalDocklyColors.current
    val appearance = LocalAppearanceMode.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(modifier.docklySurface(colors, RoundedCornerShape(DocklyShapes.tool))) {
        items.forEachIndexed { index, item ->
            val opensAppearance = item.symbol == DockSymbol.Settings
            if (index != 0) SettingsDivider()
            SettingsRow(
                title = item.title,
                symbol = item.symbol,
                modifier = if (opensAppearance) {
                    Modifier.clickable(role = Role.Button, onClick = onAppearance)
                } else {
                    Modifier.semantics(mergeDescendants = true) { disabled() }
                }
            ) {
                if (opensAppearance) {
                    Text(
                        appearance.label,
                        color = colors.textSecondary,
                        fontSize = DocklyTypography.secondary,
                        letterSpacing = 0.sp
                    )
                }
                DockOutline(
                    DockSymbol.Chevron,
                    Modifier.size(16.dp).graphicsLayer { scaleX = if (rtl) -1f else 1f }
                ) { colors.iconSecondary }
            }
        }
    }
}

@Composable
internal fun AppearanceDialog(
    current: AppearanceMode,
    onSelect: (AppearanceMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDocklyColors.current
    var showGlassWarning by rememberSaveable { mutableStateOf(false) }
    val cancelWarning = { showGlassWarning = false }

    if (showGlassWarning) {
        LiquidGlassWarning(
            onCancel = cancelWarning,
            onConfirm = { onSelect(AppearanceMode.LiquidGlass) }
        )
        return
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth()
                .dialogSurface(colors, RoundedCornerShape(DocklyShapes.dialog))
                .verticalScroll(rememberScrollState())
                .padding(vertical = DocklySpacing.md)
        ) {
            Text(
                "Appearance",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = DocklyTypography.sectionTitle,
                modifier = Modifier.padding(DocklySpacing.default).semantics { heading() }
            )
            Column(Modifier.selectableGroup()) {
                AppearanceMode.entries.forEachIndexed { index, mode ->
                    if (index != 0) SettingsDivider()
                    SettingsRow(
                        title = mode.label,
                        symbol = mode.symbol,
                        modifier = Modifier.selectable(
                            selected = mode == current,
                            role = Role.RadioButton,
                            onClick = {
                                if (mode == AppearanceMode.LiquidGlass && mode != current) {
                                    showGlassWarning = true
                                } else {
                                    onSelect(mode)
                                }
                            }
                        )
                    ) {
                        if (mode == current) {
                            Box(
                                Modifier.size(28.dp).background(colors.dockSelected, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                DockOutline(DockSymbol.Check, Modifier.size(17.dp)) { colors.dockSelectedIcon }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(DocklySpacing.sm))
            Box(
                Modifier.align(Alignment.End).padding(horizontal = DocklySpacing.md)
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .heightIn(min = 48.dp).padding(horizontal = DocklySpacing.default),
                contentAlignment = Alignment.Center
            ) {
                Text("Close", color = colors.dockSelectedIcon, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun LiquidGlassWarning(onCancel: () -> Unit, onConfirm: () -> Unit) {
    val colors = LocalDocklyColors.current
    Dialog(onDismissRequest = onCancel) {
        Column(
            Modifier.fillMaxWidth()
                .dialogSurface(colors, RoundedCornerShape(DocklyShapes.dialog))
                .verticalScroll(rememberScrollState())
                .padding(DocklySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(DocklySpacing.md)
        ) {
            Box(
                Modifier.size(44.dp).background(colors.dockSelected, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                DockOutline(DockSymbol.Layers, Modifier.size(LibraryLayout.outlineSize)) { colors.dockSelectedIcon }
            }
            Text(
                "Enable Liquid Glass?",
                fontSize = DocklyTypography.sectionTitle,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                "Liquid Glass uses extra graphics processing. It may make animations less smooth and use more battery, especially on older devices.",
                color = colors.textSecondary,
                fontSize = DocklyTypography.body
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)
            ) {
                Box(
                    Modifier.weight(1f).clip(CircleShape).background(colors.surfaceVariant)
                        .clickable(role = Role.Button, onClick = onCancel)
                        .heightIn(min = 48.dp).padding(DocklySpacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", color = colors.textPrimary, fontWeight = FontWeight.Medium)
                }
                Box(
                    Modifier.weight(1f).clip(CircleShape).background(colors.dockSelected)
                        .clickable(role = Role.Button, onClick = onConfirm)
                        .heightIn(min = 48.dp).padding(DocklySpacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Enable", color = colors.dockSelectedIcon, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    symbol: DockSymbol,
    modifier: Modifier,
    trailing: @Composable RowScope.() -> Unit
) {
    val colors = LocalDocklyColors.current
    Row(
        modifier.fillMaxWidth().heightIn(min = LibraryLayout.settingsRowHeight)
            .padding(horizontal = LibraryLayout.settingsInset, vertical = DocklySpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockOutline(symbol, Modifier.size(LibraryLayout.outlineSize)) { colors.iconPrimary }
        Text(
            title,
            color = colors.textPrimary,
            fontSize = DocklyTypography.fileTitle,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp,
            modifier = Modifier.weight(1f)
        )
        trailing()
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        Modifier.fillMaxWidth().padding(start = LibraryLayout.settingsInset + LibraryLayout.outlineSize + DocklySpacing.md)
            .height(0.5.dp).background(LocalDocklyColors.current.divider)
    )
}

private val AppearanceMode.label: String
    get() = when (this) {
        AppearanceMode.Light -> "Light"
        AppearanceMode.Dark -> "Dark"
        AppearanceMode.LiquidGlass -> "Liquid Glass"
    }

private val AppearanceMode.symbol: DockSymbol
    get() = when (this) {
        AppearanceMode.Light -> DockSymbol.Sun
        AppearanceMode.Dark -> DockSymbol.Moon
        AppearanceMode.LiquidGlass -> DockSymbol.Layers
    }
