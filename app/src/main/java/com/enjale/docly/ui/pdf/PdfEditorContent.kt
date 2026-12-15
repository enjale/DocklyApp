package com.enjale.docly.ui.pdf

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.enjale.docly.ui.design.*

internal data class PdfEditorCommand(
    val icon: DockSymbol,
    @param:StringRes val label: Int,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

@Composable
internal fun ColumnScope.PdfEditorContent(
    commands: List<PdfEditorCommand>,
    activeTool: Int?,
    sheetVisible: Boolean,
    page: @Composable (Modifier) -> Unit,
    inspector: @Composable () -> Unit
) {
    if (LocalDocklyWideLayout.current) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f)
                .padding(horizontal = PdfEditorLayout.glassPanelInset, vertical = DocklySpacing.xs)
        ) {
            val inspectorWidth = (maxWidth * DocklyWideLayout.editorInspectorWidthFraction)
                .coerceIn(DocklyWideLayout.editorInspectorMinWidth, DocklyWideLayout.editorInspectorMaxWidth)
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                PdfEditorSideTools(commands, activeTool)
                page(Modifier.weight(1f).fillMaxHeight())
                Box(Modifier.width(inspectorWidth).fillMaxHeight()) { inspector() }
            }
        }
    } else {
        PdfCommandRail(selected = activeTool, slots = commands.size, sheetVisible = sheetVisible) {
            commands.forEachIndexed { index, command ->
                EditorTopTool(command.icon, command.label, Modifier.weight(1f),
                    active = index == activeTool, enabled = command.enabled, onClick = command.onClick)
            }
        }
        page(Modifier.weight(1f).fillMaxWidth())
        inspector()
    }
}

@Composable
private fun PdfEditorSideTools(commands: List<PdfEditorCommand>, activeTool: Int?) {
    val colors = LocalDocklyColors.current
    val shape = RoundedCornerShape(PdfEditorLayout.panelOuterCorner)
    val surface = if (colors.isGlass) Modifier.pdfGlassPanel(shape) else Modifier.docklySurface(colors, shape)
    Column(
        Modifier.width(DocklyWideLayout.editorToolWidth).fillMaxHeight().then(surface)
            .verticalScroll(rememberScrollState()).padding(DocklySpacing.xs)
    ) {
        commands.forEachIndexed { index, command ->
            EditorTopTool(command.icon, command.label, Modifier.fillMaxWidth(), active = index == activeTool,
                enabled = command.enabled, sideRail = true, onClick = command.onClick)
        }
    }
}
