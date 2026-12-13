package com.enjale.docly.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.enjale.docly.ui.design.*

private val toolRows = listOf(
    listOf("Create PDF" to DockSymbol.Add, "Convert PDF" to DockSymbol.Convert),
    listOf("Merge PDF" to DockSymbol.Merge, "Split PDF" to DockSymbol.Split),
    listOf("Compress PDF" to DockSymbol.Compress, "Edit PDF" to DockSymbol.Edit),
    listOf("Sign PDF" to DockSymbol.Sign, "Scan document" to DockSymbol.File)
)

@Composable
internal fun PdfToolsScreen() {
    val colors = LocalDocklyColors.current
    DocklyTabPage("PDF Tools", "Work with PDF files.") {
        Column(verticalArrangement = Arrangement.spacedBy(LibraryLayout.toolGap)) {
            toolRows.forEach { row ->
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(LibraryLayout.toolGap)
                ) {
                    row.forEach { (label, symbol) ->
                        PdfToolCard(label, symbol, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
        Spacer(Modifier.height(DocklySpacing.md))
        Text(
            "PDF actions are coming soon.",
            color = colors.textSecondary,
            fontSize = DocklyTypography.caption,
            modifier = Modifier.padding(horizontal = LibraryLayout.headerInset)
        )
    }
}

@Composable
private fun PdfToolCard(label: String, symbol: DockSymbol, modifier: Modifier) {
    val colors = LocalDocklyColors.current
    Column(
        modifier
            .heightIn(min = LibraryLayout.toolHeight)
            .docklySurface(colors, RoundedCornerShape(DocklyShapes.tool))
            .semantics(mergeDescendants = true) { disabled() }
            .padding(LibraryLayout.toolPadding),
        verticalArrangement = Arrangement.spacedBy(DocklySpacing.md, Alignment.CenterVertically)
    ) {
        DockOutline(symbol, Modifier.size(LibraryLayout.outlineSize)) { colors.dockSelectedIcon }
        Text(
            label,
            color = colors.textPrimary,
            fontSize = DocklyTypography.fileTitle,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.sp
        )
    }
}
