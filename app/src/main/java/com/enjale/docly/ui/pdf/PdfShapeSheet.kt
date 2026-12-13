package com.enjale.docly.ui.pdf

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfElement
import com.enjale.docly.engine.pdf.PdfInk
import com.enjale.docly.engine.pdf.PdfShape
import com.enjale.docly.engine.pdf.drawDraftShape
import com.enjale.docly.ui.design.*
import kotlin.math.roundToInt

@Composable
internal fun PdfShapeSheet(
    initial: PdfElement.Shape? = null,
    onDismiss: () -> Unit,
    onShape: (PdfElement.Shape) -> Unit
) {
    var shape by remember(initial) { mutableStateOf(initial ?: PdfElement.Shape(0, PdfShape.Rectangle, PdfInk.Periwinkle, border = PdfInk.Blue)) }
    var palette by remember { mutableStateOf<ShapePalette?>(null) }
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val accent = if (light) PdfEditorLayout.sheetPrimary else colors.primary
    val tile = if (light) PdfEditorLayout.inspectorLightTop else colors.surfaceVariant
    val line = shape.shape == PdfShape.Line
    PdfEditorSheet(
        if (initial == null) R.string.pdf_editor_insert_shape else R.string.pdf_editor_edit_shape,
        R.string.pdf_editor_shape_sheet_detail,
        Icons.Outlined.Category,
        onDismiss,
        action = if (initial == null) R.string.pdf_editor_insert else R.string.pdf_tools_apply,
        actionEnabled = shape.border != null || (!line && shape.color != null),
        onAction = { onShape(shape) }
    ) {
        if (initial?.shape != PdfShape.Wave) {
            val choices = listOf(
                PdfShape.Rectangle to R.string.pdf_editor_rectangle, PdfShape.Oval to R.string.pdf_editor_ellipse,
                PdfShape.Line to R.string.pdf_editor_line, PdfShape.Triangle to R.string.pdf_editor_triangle,
                PdfShape.Diamond to R.string.pdf_editor_diamond, PdfShape.Star to R.string.pdf_editor_star
            )
            Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                choices.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                        row.forEach { (kind, label) ->
                            val selected = shape.shape == kind
                            val corner = RoundedCornerShape(PdfEditorLayout.panelInnerCorner)
                            Column(
                                Modifier.weight(1f).heightIn(min = PdfEditorLayout.sheetShapeHeight).clip(corner)
                                    .background(if (selected) colors.primaryContainer else tile)
                                    .border(PdfEditorLayout.selectionBorder / 2,
                                        if (selected) accent else colors.border, corner)
                                    .clickable(role = Role.RadioButton) {
                                        shape = shape.copy(shape = kind,
                                            border = if (kind == PdfShape.Line) shape.border ?: PdfInk.Blue else shape.border)
                                        palette = null
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                            ) {
                                Canvas(Modifier.size(PdfEditorLayout.sheetBadgeSize * 0.54f)) {
                                    val icon = shape.copy(shape = kind, color = null, border = if (selected) PdfInk.Blue else PdfInk.Gray,
                                        borderWidth = (PdfEditorLayout.selectionBorder * 0.8f).toPx())
                                    drawIntoCanvas { it.nativeCanvas.drawDraftShape(icon, RectF(0f, 0f, size.width, size.height)) }
                                }
                                Spacer(Modifier.height(DocklySpacing.xs))
                                Text(stringResource(label), fontSize = PdfEditorLayout.toolLabel)
                            }
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
            Text(stringResource(R.string.pdf_editor_shape_customize), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                ShapeColorButton(R.string.pdf_editor_fill, shape.color, Modifier.weight(1f), enabled = !line) {
                    palette = if (palette == ShapePalette.Fill) null else ShapePalette.Fill
                }
                ShapeColorButton(R.string.pdf_editor_border, shape.border, Modifier.weight(1f)) {
                    palette = if (palette == ShapePalette.Border) null else ShapePalette.Border
                }
            }
            palette?.let { target ->
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
                    val inks = if (line) PdfInk.entries else listOf(null) + PdfInk.entries
                    inks.forEach { ink ->
                        ShapeColorButton(ink?.label ?: R.string.pdf_editor_transparent, ink) {
                            shape = if (target == ShapePalette.Fill) shape.copy(color = ink) else shape.copy(border = ink)
                            palette = null
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.pdf_editor_border_width), style = MaterialTheme.typography.labelLarge)
                Text(stringResource(R.string.pdf_editor_width_value, shape.borderWidth.roundToInt()))
            }
            Slider(value = shape.borderWidth, onValueChange = { shape = shape.copy(borderWidth = it.roundToInt().toFloat()) },
                valueRange = 1f..12f, enabled = shape.border != null,
                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent))
        }
    }
}

private enum class ShapePalette { Fill, Border }

@Composable
private fun ShapeColorButton(label: Int, ink: PdfInk?, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    OutlinedButton(onClick = onClick, modifier = modifier, enabled = enabled,
        shape = RoundedCornerShape(PdfEditorLayout.panelInnerCorner),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (light) PdfEditorLayout.inspectorLightTop else colors.surfaceVariant,
            contentColor = colors.textPrimary
        ), contentPadding = PaddingValues(horizontal = DocklySpacing.sm)) {
        Text(stringResource(label), maxLines = 1)
        Spacer(Modifier.width(DocklySpacing.sm))
        Box(Modifier.size(PdfEditorLayout.toolIcon).background(ink?.let { Color(it.argb) } ?: Color.Transparent, CircleShape)
            .border(PdfEditorLayout.selectionBorder / 2, colors.textSecondary, CircleShape))
    }
}
