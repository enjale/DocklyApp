package com.enjale.docly.ui.pdf

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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

internal enum class ShapeColorTarget(val title: Int) {
    Fill(R.string.pdf_editor_fill_color), Border(R.string.pdf_editor_border_color)
}

internal data class ShapeColorRequest(
    val target: ShapeColorTarget,
    val initialColor: Int?,
    val allowTransparent: Boolean,
    val onApply: (Int?) -> Unit
)

@Composable
internal fun PdfShapeSheet(
    initial: PdfElement.Shape? = null,
    onDismiss: () -> Unit,
    activeColor: ShapeColorTarget?,
    onOpenColor: (ShapeColorRequest) -> Unit,
    onShape: (PdfElement.Shape) -> Unit
) {
    var shape by remember(initial) { mutableStateOf(initial ?: PdfElement.Shape(0, PdfShape.Rectangle, PdfInk.Periwinkle, border = PdfInk.Blue)) }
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
        actionEnabled = shape.borderArgb != null || (!line && shape.fillArgb != null),
        onAction = { onShape(shape) }
    ) {
        if (initial?.shape != PdfShape.Wave) {
            val choices = listOf(
                PdfShape.Rectangle to R.string.pdf_editor_rectangle, PdfShape.Oval to R.string.pdf_editor_ellipse,
                PdfShape.Line to R.string.pdf_editor_line, PdfShape.Triangle to R.string.pdf_editor_triangle,
                PdfShape.Diamond to R.string.pdf_editor_diamond, PdfShape.Star to R.string.pdf_editor_star
            )
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                choices.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                        row.forEach { (kind, label) ->
                            val selected = shape.shape == kind
                            val corner = RoundedCornerShape(
                                if (colors.isGlass) PdfEditorLayout.glassControlCorner else PdfEditorLayout.panelInnerCorner
                            )
                            val surface = if (colors.isGlass) Modifier.pdfGlassControl(corner, selected)
                                else Modifier.clip(corner).background(if (selected) colors.primaryContainer else tile)
                                    .border(PdfEditorLayout.selectionBorder / 2, if (selected) accent else colors.border, corner)
                            val iconInk = when {
                                colors.isGlass || (!light && !selected) -> PdfInk.White
                                selected -> PdfInk.Blue
                                else -> PdfInk.Gray
                            }
                            Column(
                                Modifier.weight(1f).heightIn(min = PdfEditorLayout.sheetShapeHeight).then(surface)
                                    .selectable(selected = selected, role = Role.RadioButton) {
                                        shape = if (kind == PdfShape.Line && shape.borderArgb == null) {
                                            shape.copy(shape = kind, border = PdfInk.Blue)
                                        } else shape.copy(shape = kind)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                            ) {
                                Canvas(Modifier.size(PdfEditorLayout.sheetBadgeSize * 0.54f)) {
                                    val icon = PdfElement.Shape(0, kind, color = null, border = iconInk,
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
                ShapeColorButton(R.string.pdf_editor_fill, shape.fillArgb, Modifier.weight(1f), enabled = !line,
                    active = activeColor == ShapeColorTarget.Fill) {
                    onOpenColor(ShapeColorRequest(ShapeColorTarget.Fill, shape.fillArgb, allowTransparent = true) { argb ->
                        shape = shape.withFillArgb(argb)
                    })
                }
                ShapeColorButton(R.string.pdf_editor_border, shape.borderArgb, Modifier.weight(1f),
                    active = activeColor == ShapeColorTarget.Border) {
                    onOpenColor(ShapeColorRequest(ShapeColorTarget.Border, shape.borderArgb, allowTransparent = !line) { argb ->
                        shape = shape.withBorderArgb(argb)
                    })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.pdf_editor_border_width), style = MaterialTheme.typography.labelLarge)
                Text(stringResource(R.string.pdf_editor_width_value, shape.borderWidth.roundToInt()))
            }
            Slider(value = shape.borderWidth, onValueChange = { shape = shape.copy(borderWidth = it.roundToInt().toFloat()) },
                valueRange = 1f..12f, enabled = shape.borderArgb != null,
                colors = if (colors.isGlass) SliderDefaults.colors(
                    thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = GlassStyle.pdfControlBorder
                ) else SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent))
        }
    }
}

@Composable
private fun ShapeColorButton(
    label: Int, argb: Int?, modifier: Modifier = Modifier, enabled: Boolean = true,
    active: Boolean = false, onClick: () -> Unit
) {
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val buttonShape = if (colors.isGlass) CircleShape else RoundedCornerShape(PdfEditorLayout.panelInnerCorner)
    OutlinedButton(onClick = onClick,
        modifier = modifier.then(if (colors.isGlass) Modifier.pdfGlassControl(buttonShape, active) else Modifier),
        enabled = enabled, shape = buttonShape,
        border = if (colors.isGlass) null else ButtonDefaults.outlinedButtonBorder(enabled),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = when {
                colors.isGlass -> Color.Transparent
                active -> colors.primaryContainer
                light -> PdfEditorLayout.inspectorLightTop
                else -> colors.surfaceVariant
            },
            contentColor = colors.textPrimary
        ), contentPadding = PaddingValues(horizontal = DocklySpacing.sm)) {
        Text(stringResource(label), maxLines = 1)
        Spacer(Modifier.width(DocklySpacing.sm))
        Box(Modifier.size(PdfEditorLayout.toolIcon).background(argb?.let { Color(it) } ?: Color.Transparent, CircleShape)
            .border(PdfEditorLayout.selectionBorder / 2, colors.textSecondary, CircleShape))
    }
}
