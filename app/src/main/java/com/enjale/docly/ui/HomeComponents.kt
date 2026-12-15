package com.enjale.docly.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enjale.docly.ui.design.*

/** Home is intentionally composed separately so its geometry can track the HTML reference. */
@Composable
fun DocklyHomeScreen(onOpen: () -> Unit, onFormat: (String) -> Unit) {
    val colors = LocalDocklyColors.current
    val wide = LocalDocklyWideLayout.current

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = DocklyDimensions.homeInset, end = DocklyDimensions.homeInset, bottom = if (wide) 0.dp else 100.dp)
                .verticalScroll(rememberScrollState()),
            // Matches the HTML prototype's overflow:auto screen while keeping the dock fixed.
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (wide) {
                Row(
                    Modifier.fillMaxWidth().padding(top = LibraryLayout.headerTop),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)
                ) {
                    DocklySearchBar("Search documents", Modifier.weight(1f))
                    DocklyHomeProfile()
                }
            } else {
                DocklyHomeHeader()
                DocklySearchBar("Search documents")
            }
            DocklyHomeQuickActions(onFormat)
            Text(
                text = "Recent files",
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = DocklyTypography.sectionTitle, letterSpacing = (-0.4).sp),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp, start = 5.dp)
            )
            Column(
                Modifier.fillMaxWidth().padding(
                    end = if (wide) DocklyWideLayout.openButtonSize + DocklySpacing.md else 0.dp
                ),
                verticalArrangement = Arrangement.spacedBy(if (wide) DocklySpacing.sm else 10.dp)
            ) {
                DocklyRecentFileRow("Document.docx", "2.4 MB · Today, 10:12", "Word")
                DocklyRecentFileRow("Presentation.pptx", "8.7 MB · Today, 09:48", "PowerPoint")
                DocklyRecentFileRow("Report.pdf", "3.1 MB · Yesterday, 18:30", "PDF")
                DocklyRecentFileRow("Workbook.xlsx", "5.6 MB · Yesterday, 16:24", "Excel")
            }
            Spacer(Modifier.height(if (wide) DocklySpacing.md else 64.dp))
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = if (wide) DocklyDimensions.homeInset else DocklyDimensions.fabEndInset,
                    bottom = if (wide) DocklySpacing.default else DocklyDimensions.fabBottomInset
                )
        ) {
            DocklyAddButton(onClick = onOpen, modifier = if (wide) Modifier.size(DocklyWideLayout.openButtonSize) else Modifier)
        }
    }
}

@Composable
private fun DocklyHomeHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 15.dp, start = 5.dp, end = 5.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DocklyLogo(Modifier.weight(1f))
        DocklyHomeProfile()
    }
}

@Composable
private fun DocklyHomeProfile() {
    val colors = LocalDocklyColors.current
    Box(
        modifier = Modifier.size(48.dp)
            .then(if (colors.isGlass) Modifier.glassCard(CircleShape) else Modifier.clip(CircleShape).background(colors.surfaceVariant)),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Default.Person, "Profile", tint = colors.iconPrimary, modifier = Modifier.size(23.dp))
    }
}

@Composable
private fun DocklyHomeQuickActions(onFormat: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        listOf("Word", "Excel", "PowerPoint", "PDF").forEach { type ->
            DocklyQuickAction(type, Modifier.weight(1f)) { onFormat(type) }
        }
    }
}

@Composable
private fun DocklyQuickAction(type: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalDocklyColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) DocklyMotion.pressedScale else 1f, label = "quick_action_scale")
    Column(
        modifier = modifier
            .heightIn(min = if (LocalDocklyWideLayout.current) DocklyWideLayout.quickActionHeight else 80.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .docklySurface(colors, RoundedCornerShape(21.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DocklyDocumentIcon(type)
        Spacer(Modifier.height(4.dp))
        Text(type, color = colors.textPrimary, style = MaterialTheme.typography.labelSmall, letterSpacing = 0.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DocklyRecentFileRow(name: String, detail: String, type: String) {
    val colors = LocalDocklyColors.current
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        DocklyFileCard(
            name = name,
            detail = detail,
            type = type,
            minHeight = if (LocalDocklyWideLayout.current) DocklyWideLayout.fileRowHeight else DocklyDimensions.fileCardHeight,
            modifier = Modifier.clickable { }
        ) {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Default.MoreVert, "Options", tint = colors.iconSecondary)
            }
        }
        androidx.compose.material3.DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            androidx.compose.material3.DropdownMenuItem(text = { Text("Open") }, onClick = { menuOpen = false })
            androidx.compose.material3.DropdownMenuItem(text = { Text("Add to favorites") }, onClick = { menuOpen = false })
            androidx.compose.material3.DropdownMenuItem(text = { Text("Share") }, onClick = { menuOpen = false })
        }
    }
}
