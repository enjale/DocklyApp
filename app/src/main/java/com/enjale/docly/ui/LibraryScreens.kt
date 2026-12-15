package com.enjale.docly.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enjale.docly.ui.design.*

private data class SampleFile(val name: String, val detail: String, val type: String, val favorite: Boolean = false)

private val folders = listOf("Classes", "Projects", "Documents")
private val files = listOf(
    SampleFile("Document.docx", "2.4 MB · Today, 10:12", "Word", favorite = true),
    SampleFile("Presentation.pptx", "8.7 MB · Today, 09:48", "PowerPoint"),
    SampleFile("Report.pdf", "3.1 MB · Yesterday, 18:30", "PDF", favorite = true),
    SampleFile("Workbook.xlsx", "5.6 MB · Yesterday, 16:24", "Excel", favorite = true)
)
private val favorites = files.filter { it.favorite }

@Composable
internal fun FilesScreen(onOpen: () -> Unit) {
    val wide = LocalDocklyWideLayout.current
    val rowHeight = if (wide) DocklyWideLayout.fileRowHeight else LibraryLayout.filesRowHeight
    Box(Modifier.fillMaxSize()) {
        DocklyTabPage(
            "Files",
            modifier = Modifier.padding(bottom = if (wide) 0.dp else LibraryLayout.filesListBottomInset),
            bottomPadding = if (wide) DocklySpacing.md else DocklySpacing.xs
        ) {
            DocklySearchBar("Search files")
            Spacer(Modifier.height(DocklySpacing.md))
            DocklyFormatFilters()
            Spacer(Modifier.height(DocklySpacing.xs))
            FilesToolbar()
            Spacer(Modifier.height(DocklySpacing.xs))
            Column(
                Modifier.padding(end = if (wide) DocklyWideLayout.openButtonSize + DocklySpacing.md else 0.dp),
                verticalArrangement = Arrangement.spacedBy(LibraryLayout.filesRowGap)
            ) {
                folders.forEach { name ->
                    SampleFileCard(SampleFile(name, "Folder", "Folder"), minHeight = rowHeight)
                }
                files.forEach { SampleFileCard(it, minHeight = rowHeight) }
            }
        }
        DocklyAddButton(
            onClick = onOpen,
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                end = if (wide) DocklyDimensions.homeInset else DocklyDimensions.fabEndInset,
                bottom = if (wide) DocklySpacing.default else DocklyDimensions.fabBottomInset
            ).then(if (wide) Modifier.size(DocklyWideLayout.openButtonSize) else Modifier)
        )
    }
}

@Composable
internal fun FavoritesScreen() {
    val rowHeight = if (LocalDocklyWideLayout.current) DocklyWideLayout.fileRowHeight else DocklyDimensions.fileCardHeight
    DocklyTabPage("Favorites", "Your marked documents in one place.") {
        DocklyFormatFilters()
        Spacer(Modifier.height(LibraryLayout.headerGap))
        Column(verticalArrangement = Arrangement.spacedBy(LibraryLayout.rowGap)) {
            favorites.forEach { SampleFileCard(it, showFavorite = true, minHeight = rowHeight) }
        }
    }
}

@Composable
private fun FilesToolbar() {
    val colors = LocalDocklyColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = LibraryLayout.toolbarHeight)
            .padding(horizontal = LibraryLayout.headerInset),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
            DockOutline(DockSymbol.Sort, Modifier.size(17.dp)) { colors.iconSecondary }
            Text(
                "Name",
                color = colors.textSecondary,
                fontSize = DocklyTypography.secondary,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp
            )
        }
        DockOutline(DockSymbol.Tools, Modifier.size(19.dp)) { colors.iconSecondary }
    }
}

@Composable
private fun SampleFileCard(
    file: SampleFile,
    showFavorite: Boolean = false,
    minHeight: Dp = DocklyDimensions.fileCardHeight
) {
    val colors = LocalDocklyColors.current
    DocklyFileCard(file.name, file.detail, file.type, minHeight = minHeight) {
        if (showFavorite) {
            DockOutline(
                DockSymbol.Favorites,
                Modifier.size(18.dp).semantics { contentDescription = "Favorite" },
                filled = true
            ) { colors.dockSelectedIcon }
        }
        Box(Modifier.width(LibraryLayout.trailingWidth), contentAlignment = Alignment.Center) {
            DockOutline(DockSymbol.More, Modifier.size(17.dp), filled = true) { colors.iconSecondary }
        }
    }
}
