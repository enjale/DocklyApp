package com.enjale.docly.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun DocklyTabPage(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = DocklySpacing.lg,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalDocklyColors.current
    val wide = LocalDocklyWideLayout.current
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DocklyDimensions.homeInset)
            .padding(top = LibraryLayout.headerTop, bottom = bottomPadding)
    ) {
        Column(Modifier.padding(horizontal = LibraryLayout.headerInset)) {
            if (!wide) {
                DocklyLogo()
                Spacer(Modifier.height(LibraryLayout.headerGap))
            }
            Text(
                title,
                color = colors.textPrimary,
                fontSize = DocklyTypography.screenTitle,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
                modifier = Modifier.semantics { heading() }
            )
            if (subtitle != null) {
                Spacer(Modifier.height(DocklySpacing.xs))
                Text(subtitle, color = colors.textSecondary, fontSize = DocklyTypography.body, letterSpacing = 0.sp)
            }
        }
        Spacer(Modifier.height(LibraryLayout.headerGap))
        content()
    }
}

@Composable
internal fun DocklyFormatFilters() {
    val colors = LocalDocklyColors.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(LibraryLayout.filterGap)
    ) {
        listOf("All", "Word", "Excel", "PowerPoint", "PDF").forEachIndexed { index, label ->
            val active = index == 0
            Box(
                Modifier
                    .heightIn(min = LibraryLayout.filterHeight)
                    .background(if (active) colors.dockSelected else colors.surface, CircleShape)
                    .border(0.5.dp, if (active) colors.dockSelected else colors.border, CircleShape)
                    .semantics {
                        selected = active
                        disabled()
                    }
                    .padding(horizontal = LibraryLayout.filterSidePadding, vertical = DocklySpacing.sm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) colors.dockSelectedIcon else colors.textPrimary,
                    fontSize = DocklyTypography.caption,
                    letterSpacing = 0.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
