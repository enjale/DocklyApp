package com.enjale.docly.ui.pdf

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.*
import com.enjale.docly.ui.design.DocklySpacing
import com.enjale.docly.ui.design.LocalDocklyColors
import com.enjale.docly.ui.design.LocalAppearanceMode
import com.enjale.docly.ui.design.AppearanceMode
import com.enjale.docly.ui.design.PdfEditorLayout
import com.enjale.docly.ui.design.pdfGlassControl
import kotlin.math.roundToInt

private enum class ImageAdjustment { Crop, Align, Layer, Opacity, Background }

@Composable
internal fun PdfImageInspector(model: PdfToolsViewModel, image: PdfElement.Image, onReplace: () -> Unit) {
    val editor = model.editor
    val orientation = editor.page.orientation
    var adjustment by remember(image.id) { mutableStateOf<ImageAdjustment?>(null) }
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val fieldShape = if (colors.isGlass) CircleShape else RoundedCornerShape(PdfEditorLayout.panelInnerCorner)
    val fieldBorder = if (light) PdfEditorLayout.controlBorderLight else colors.border
    val fieldBackground = if (light) PdfEditorLayout.inspectorLightBottom else colors.surfaceVariant
    val glassField = if (colors.isGlass) Modifier.pdfGlassControl(fieldShape) else Modifier
    PdfInspector {
        Column(Modifier.heightIn(max = PdfEditorLayout.panelMaxHeight).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
            Box(Modifier.fillMaxWidth().height(PdfEditorLayout.panelControlHeight)) {
                IconButton(onClick = { editor.select(null) }, Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.pdf_tools_close_preview),
                        Modifier.size(PdfEditorLayout.toolIcon))
                }
                Text(stringResource(R.string.pdf_editor_image), Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                EditorTool(Icons.Outlined.Image, R.string.pdf_editor_replace, Modifier.weight(1f)) { onReplace() }
                EditorTool(Icons.Outlined.Crop, R.string.pdf_editor_crop, Modifier.weight(1f)) { adjustment = ImageAdjustment.Crop }
                EditorTool(Icons.AutoMirrored.Outlined.RotateRight, R.string.pdf_editor_rotate, Modifier.weight(1f)) {
                    editor.put(image.copy(rotation = (image.rotation + 1) % 4))
                }
                EditorTool(Icons.Outlined.DeleteOutline, R.string.pdf_tools_remove_object, Modifier.weight(1f), destructive = true) {
                    editor.deleteElement(image.id)
                }
            }
            Column {
                Text(stringResource(R.string.pdf_editor_size), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                    val frame = image.visibleFrame
                    val buttonColors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (colors.isGlass) Color.Transparent else fieldBackground, contentColor = colors.textPrimary
                    )
                    val border = if (colors.isGlass) null else androidx.compose.foundation.BorderStroke(PdfEditorLayout.selectionBorder / 2, fieldBorder)
                    OutlinedButton(
                        onClick = { editor.editingImage = image }, enabled = !image.fillPage, modifier = Modifier.weight(1f).then(glassField),
                        shape = fieldShape, border = border, colors = buttonColors,
                        contentPadding = PaddingValues(horizontal = DocklySpacing.sm)
                    ) {
                        Icon(Icons.Outlined.SwapHoriz, null, Modifier.size(PdfEditorLayout.toolIcon))
                        Spacer(Modifier.width(DocklySpacing.xs))
                        Text(stringResource(R.string.pdf_editor_width_value, (frame.width * orientation.width).roundToInt()))
                    }
                    OutlinedButton(
                        onClick = { editor.editingImage = image }, enabled = !image.fillPage, modifier = Modifier.weight(1f).then(glassField),
                        shape = fieldShape, border = border, colors = buttonColors,
                        contentPadding = PaddingValues(horizontal = DocklySpacing.sm)
                    ) {
                        Icon(Icons.Outlined.SwapVert, null, Modifier.size(PdfEditorLayout.toolIcon))
                        Spacer(Modifier.width(DocklySpacing.xs))
                        Text(stringResource(R.string.pdf_editor_height_value, (frame.height * orientation.height).roundToInt()))
                    }
                    IconToggleButton(
                        checked = image.aspectLocked, enabled = !image.fillPage,
                        modifier = if (colors.isGlass) Modifier.pdfGlassControl(fieldShape, selected = image.aspectLocked && !image.fillPage)
                            else Modifier.background(fieldBackground, fieldShape)
                                .border(PdfEditorLayout.selectionBorder / 2, fieldBorder, fieldShape),
                        onCheckedChange = { editor.put(image.copy(aspectLocked = it)) }
                    ) {
                        Icon(if (image.aspectLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            stringResource(R.string.pdf_editor_lock_ratio), Modifier.size(PdfEditorLayout.toolIcon))
                    }
                }
            }
            Text(stringResource(R.string.pdf_editor_adjustments), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                EditorTool(Icons.AutoMirrored.Outlined.FormatAlignLeft, R.string.pdf_editor_align, Modifier.weight(1f)) {
                    adjustment = ImageAdjustment.Align
                }
                EditorTool(Icons.Outlined.Layers, R.string.pdf_editor_layer, Modifier.weight(1f)) { adjustment = ImageAdjustment.Layer }
                EditorTool(Icons.Outlined.Opacity, R.string.pdf_editor_opacity, Modifier.weight(1f)) { adjustment = ImageAdjustment.Opacity }
                EditorTool(Icons.Outlined.FormatColorFill, R.string.pdf_editor_background, Modifier.weight(1f)) { adjustment = ImageAdjustment.Background }
            }
        }
    }

    val dismiss = { adjustment = null }
    when (adjustment) {
        ImageAdjustment.Crop -> ImageCropDialog(model, image, dismiss) { editor.put(it); dismiss() }
        ImageAdjustment.Opacity -> ImageOpacityDialog(image, dismiss) { editor.put(it); dismiss() }
        ImageAdjustment.Background -> ImageOptions(R.string.pdf_editor_background, dismiss) {
            TextButton(onClick = { editor.put(image.copy(background = null)); dismiss() }) {
                Text(stringResource(R.string.pdf_editor_transparent))
            }
            PdfInk.entries.forEach { color ->
                TextButton(onClick = { editor.put(image.copy(background = color)); dismiss() }) { Text(stringResource(color.label)) }
            }
        }
        ImageAdjustment.Align -> ImageOptions(R.string.pdf_editor_align, dismiss) {
            TextButton(onClick = { editor.toggleFullPage(image); dismiss() }) {
                Text(stringResource(if (image.fillPage) R.string.pdf_tools_restore_image else R.string.pdf_tools_full_page))
            }
            val frame = image.frame
            val options = listOf(
                R.string.pdf_editor_align_left to frame.copy(x = 0f),
                R.string.pdf_editor_align_center to frame.copy(x = (1f - frame.width) / 2),
                R.string.pdf_editor_align_right to frame.copy(x = 1f - frame.width),
                R.string.pdf_editor_align_top to frame.copy(y = 0f),
                R.string.pdf_editor_align_middle to frame.copy(y = (1f - frame.height) / 2),
                R.string.pdf_editor_align_bottom to frame.copy(y = 1f - frame.height)
            )
            options.forEach { (label, placement) ->
                TextButton(enabled = !image.fillPage, onClick = { editor.put(image.copy(frame = placement)); dismiss() }) {
                    Text(stringResource(label))
                }
            }
        }
        ImageAdjustment.Layer -> ImageOptions(R.string.pdf_editor_layer, dismiss) {
            val position = editor.page.elements.indexOfFirst { it.id == image.id }
            val last = editor.page.elements.lastIndex
            listOf(
                R.string.pdf_editor_to_front to last, R.string.pdf_editor_forward to position + 1,
                R.string.pdf_editor_backward to position - 1, R.string.pdf_editor_to_back to 0
            ).forEach { (label, target) ->
                TextButton(enabled = position != target.coerceIn(0, last), onClick = {
                    editor.reorder(image.id, target)
                    dismiss()
                }) { Text(stringResource(label)) }
            }
        }
        null -> Unit
    }
    editor.editingImage?.takeIf { it.id == image.id }?.let { edited ->
        PdfImagePlacement(
            frame = edited.frame,
            aspectLocked = edited.aspectLocked,
            onChange = { editor.editingImage = edited.copy(frame = it) },
            onDismiss = { editor.editingImage = null },
            onApply = { editor.put(edited); editor.editingImage = null }
        )
    }
}

@Composable
private fun ImageOptions(title: Int, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), content = content) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.pdf_tools_close_preview)) } }
    )
}

@Composable
private fun ImageCropDialog(model: PdfToolsViewModel, image: PdfElement.Image, onDismiss: () -> Unit, onApply: (PdfElement.Image) -> Unit) {
    var crop by remember(image.id) { mutableStateOf(image.crop) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pdf_editor_crop)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                PdfEditorImage(
                    image.copy(crop = crop), model,
                    Modifier.fillMaxWidth().aspectRatio(1.8f).padding(bottom = DocklySpacing.md)
                )
                val settings = listOf(
                    Triple(R.string.pdf_editor_crop_left, crop.left) { value: Float -> crop = crop.copy(left = value) },
                    Triple(R.string.pdf_editor_crop_top, crop.top) { value: Float -> crop = crop.copy(top = value) },
                    Triple(R.string.pdf_editor_crop_right, crop.right) { value: Float -> crop = crop.copy(right = value) },
                    Triple(R.string.pdf_editor_crop_bottom, crop.bottom) { value: Float -> crop = crop.copy(bottom = value) }
                )
                for ((title, value, onChange) in settings) {
                    Text(stringResource(title, (value * 100).roundToInt()))
                    Slider(value, onChange, valueRange = 0f..0.45f)
                }
                TextButton(onClick = { crop = PdfCrop() }) { Text(stringResource(R.string.pdf_editor_reset_crop)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
        confirmButton = { TextButton(onClick = { onApply(image.copy(crop = crop)) }) { Text(stringResource(R.string.pdf_tools_apply)) } }
    )
}

@Composable
private fun ImageOpacityDialog(image: PdfElement.Image, onDismiss: () -> Unit, onApply: (PdfElement.Image) -> Unit) {
    var value by remember(image.id) { mutableFloatStateOf(image.opacity) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pdf_editor_opacity)) },
        text = {
            Column {
                Text(stringResource(R.string.pdf_editor_percentage, (value * 100).roundToInt()), color = LocalDocklyColors.current.textSecondary)
                Slider(value, { value = it }, valueRange = 0f..1f)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
        confirmButton = { TextButton(onClick = { onApply(image.copy(opacity = value)) }) { Text(stringResource(R.string.pdf_tools_apply)) } }
    )
}
