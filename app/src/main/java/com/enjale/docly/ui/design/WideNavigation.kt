package com.enjale.docly.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow

internal val LocalDocklyWideLayout = staticCompositionLocalOf { false }

@Composable
internal fun DocklySideNavigation(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDocklyColors.current
    Column(
        modifier.width(DocklyWideLayout.navigationWidth).fillMaxHeight()
            .docklySurface(colors, RoundedCornerShape(DocklyWideLayout.navigationCorner))
            .verticalScroll(rememberScrollState())
            .padding(DocklySpacing.sm),
        verticalArrangement = Arrangement.spacedBy(DocklySpacing.sm)
    ) {
        DocklyLogo(
            Modifier.padding(horizontal = DocklySpacing.sm, vertical = DocklySpacing.xs),
            fontSize = DocklyTypography.logo
        )
        Column(Modifier.selectableGroup()) {
            docklyDestinations.forEachIndexed { index, (label, icon) ->
                val active = index == selected
                val highlight = when {
                    !active -> Modifier
                    colors.isGlass -> Modifier.glassSelection(null)
                    else -> Modifier.background(colors.dockSelected, CircleShape)
                }
                val foreground = if (active) colors.dockSelectedIcon else colors.textSecondary
                Row(
                    Modifier.fillMaxWidth().heightIn(min = DocklyWideLayout.navigationItemHeight)
                        .clip(CircleShape).then(highlight)
                        .selectable(selected = active, role = Role.Tab, onClick = { onSelect(index) })
                        .padding(horizontal = DocklySpacing.md, vertical = DocklySpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)
                ) {
                    DockOutline(icon, Modifier.size(DocklyDimensions.icon)) { foreground }
                    Text(
                        label, color = foreground, fontSize = DocklyTypography.secondary,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
