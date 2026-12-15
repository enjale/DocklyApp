package com.enjale.docly.ui.pdf

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.enjale.docly.R
import com.enjale.docly.ui.design.*

private val pdfTools = listOf(
    R.string.pdf_tools_create to DockSymbol.Add, R.string.pdf_tools_convert to DockSymbol.Convert,
    R.string.pdf_tools_merge to DockSymbol.Merge, R.string.pdf_tools_split to DockSymbol.Split,
    R.string.pdf_tools_compress to DockSymbol.Compress, R.string.pdf_tools_edit to DockSymbol.Edit,
    R.string.pdf_tools_sign to DockSymbol.Sign, R.string.pdf_tools_scan to DockSymbol.File
)

@Composable
internal fun PdfToolsScreen(onCreate: () -> Unit, onConvert: () -> Unit) {
    val colors = LocalDocklyColors.current
    val wide = LocalDocklyWideLayout.current
    DocklyTabPage("PDF Tools", "Work with PDF files.") {
        Column(verticalArrangement = Arrangement.spacedBy(LibraryLayout.toolGap)) {
            pdfTools.chunked(if (wide) 4 else 2).forEach { row ->
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(LibraryLayout.toolGap)
                ) {
                    row.forEach { (label, symbol) ->
                        val onClick = when (symbol) {
                            DockSymbol.Add -> onCreate
                            DockSymbol.Convert -> onConvert
                            else -> null
                        }
                        PdfToolCard(stringResource(label), symbol, Modifier.weight(1f).fillMaxHeight(), onClick)
                    }
                }
            }
        }
        Spacer(Modifier.height(DocklySpacing.md))
        Text(
            stringResource(R.string.pdf_tools_more_coming),
            color = colors.textSecondary,
            fontSize = DocklyTypography.caption,
            modifier = Modifier.padding(horizontal = LibraryLayout.headerInset)
        )
    }
}

@Composable
private fun PdfToolCard(label: String, symbol: DockSymbol, modifier: Modifier, onClick: (() -> Unit)?) {
    val colors = LocalDocklyColors.current
    val wide = LocalDocklyWideLayout.current
    val interaction = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier.semantics(mergeDescendants = true) { disabled() }
    }
    Column(
        modifier
            .heightIn(min = if (wide) DocklyWideLayout.pdfToolHeight else LibraryLayout.toolHeight)
            .docklySurface(colors, RoundedCornerShape(DocklyShapes.tool))
            .then(interaction)
            .padding(if (wide) DocklyWideLayout.pdfToolPadding else LibraryLayout.toolPadding),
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
