package com.enjale.docly.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun DocklyLogo(modifier: Modifier = Modifier, fontSize: TextUnit = DocklyTypography.homeLogo) {
    val colors = LocalDocklyColors.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "dockly",
            color = colors.textPrimary,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-2.1).sp
        )
        Text(
            text = ".",
            color = colors.primary,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.5).sp
        )
    }
}

@Composable
internal fun DocklySearchBar(placeholder: String, modifier: Modifier = Modifier) {
    val colors = LocalDocklyColors.current
    val shape = RoundedCornerShape(DocklyShapes.search)
    val surface = if (colors.isGlass) Modifier.opticalSurface(shape, GlassStyle.floatingTint)
    else Modifier.docklySurface(colors, shape)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(DocklyDimensions.homeSearchHeight)
            .then(surface)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockOutline(DockSymbol.Search, Modifier.size(23.dp)) { colors.iconPrimary }
        Spacer(Modifier.width(8.dp))
        Text(placeholder, color = colors.textSecondary, fontSize = 15.sp, letterSpacing = 0.sp)
    }
}

@Composable
internal fun DocklyAddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDocklyColors.current
    val mode = LocalAppearanceMode.current
    val shape = RoundedCornerShape(DocklyShapes.search)
    val buttonSurface = when (mode) {
        AppearanceMode.Light -> Modifier
            .lightShadow(colors.primary, shape, floating = true)
            .clip(shape)
            .background(colors.primary)
        AppearanceMode.Dark -> Modifier.shadow(5.dp, shape).clip(shape).background(colors.primary)
        AppearanceMode.LiquidGlass -> Modifier.opticalSurface(shape, GlassStyle.floatingTint)
    }
    Box(
        modifier = modifier
            .size(width = DocklyDimensions.wideFab, height = DocklyDimensions.fab)
            .then(buttonSurface)
            .semantics { contentDescription = "Open document" }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        DockOutline(DockSymbol.Add, Modifier.size(28.dp)) {
            if (mode == AppearanceMode.Dark) colors.background else Color.White
        }
    }
}

private val folderIconGradient = Brush.linearGradient(listOf(documentGradient("folder"), documentGradient("folder", dark = true)))

@Composable
internal fun DocklyDocumentIcon(type: String, modifier: Modifier = Modifier, raised: Boolean = true) {
    val mark = when (type.lowercase()) {
        "word" -> "W"
        "excel" -> "X"
        "powerpoint" -> "P"
        "pdf" -> "PDF"
        "folder" -> null
        else -> "DOC"
    }
    val shape = RoundedCornerShape(9.dp)
    val gradient = if (mark == null) folderIconGradient else remember(type) {
        Brush.linearGradient(listOf(documentGradient(type), documentGradient(type, dark = true)))
    }
    Box(
        modifier = modifier
            .size(DocklyDimensions.fileIconWidth, DocklyDimensions.fileIconHeight)
            .then(if (raised) Modifier.shadow(3.dp, shape) else Modifier)
            .clip(shape)
            .background(gradient),
        contentAlignment = Alignment.Center
    ) {
        if (mark == null) {
            DockOutline(DockSymbol.Files, Modifier.size(23.dp)) { Color.White }
        } else {
            Text(
                mark,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = if (mark == "PDF") MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
internal fun DocklyFileCard(
    name: String,
    detail: String,
    type: String,
    modifier: Modifier = Modifier,
    minHeight: Dp = DocklyDimensions.fileCardHeight,
    trailing: @Composable RowScope.() -> Unit
) {
    val colors = LocalDocklyColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .docklyListSurface(colors, RoundedCornerShape(DocklyShapes.fileCard))
            .then(modifier)
            .heightIn(min = minHeight)
            .padding(start = 13.dp, end = 5.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DocklyDocumentIcon(type, raised = false)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                color = colors.textPrimary,
                fontSize = DocklyTypography.fileTitle,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(detail, color = colors.textSecondary, style = MaterialTheme.typography.bodySmall, letterSpacing = 0.sp)
        }
        trailing()
    }
}
