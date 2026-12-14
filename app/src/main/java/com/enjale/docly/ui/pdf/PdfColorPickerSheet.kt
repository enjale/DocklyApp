package com.enjale.docly.ui.pdf

import android.content.ClipData
import android.graphics.Color as AndroidColor
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfInk
import com.enjale.docly.ui.design.*
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val quickColors = listOf(PdfInk.Black, PdfInk.White, PdfInk.Blue, PdfInk.Red, PdfInk.Orange, PdfInk.Green, PdfInk.Purple)

internal fun pdfHexDigits(argb: Int): String = (argb and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()

@Stable
private class ColorPickerSelection(initialColor: Int?) {
    var color by mutableIntStateOf(initialColor ?: PdfInk.Blue.argb)
        private set
    var hex by mutableStateOf(pdfHexDigits(color))
        private set
    var hue by mutableFloatStateOf(0f)
        private set
    var saturation by mutableFloatStateOf(0f)
        private set
    var brightness by mutableFloatStateOf(0f)
        private set
    var trackColor by mutableIntStateOf(color)
        private set
    var transparent by mutableStateOf(initialColor == null)
        private set

    init { syncHsv(color) }

    fun select(argb: Int) {
        transparent = false
        color = argb
        syncHsv(argb)
        finishAdjustment()
    }

    private fun syncHsv(argb: Int) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(argb, hsv)
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
        updateTrack()
    }

    fun editHex(input: String) {
        transparent = false
        hex = input.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
        if (hex.length == 6) select(0xFF000000.toInt() or hex.toInt(16))
    }

    fun setWheel(position: Offset, radius: Float) {
        val distance = position.getDistance()
        if (distance > 0f) hue = ((-atan2(position.y, position.x) * 180f / PI.toFloat()) + 360f) % 360f
        saturation = (distance / radius).coerceIn(0f, 1f)
        if (brightness == 0f) brightness = 1f
        previewHsv()
    }

    fun setValue(value: Float) {
        brightness = value
        previewHsv()
    }

    fun toggleTransparency() {
        if (hex.length != 6) finishAdjustment()
        transparent = !transparent
    }

    fun finishAdjustment() {
        hex = pdfHexDigits(color)
        updateTrack()
    }

    private fun previewHsv() {
        transparent = false
        color = Color.hsv(hue, saturation, brightness).toArgb()
    }

    private fun updateTrack() { trackColor = Color.hsv(hue, saturation, 1f).toArgb() }
}

@Composable
internal fun PdfColorPickerSheet(
    @StringRes title: Int,
    initialColor: Int?,
    onDismiss: () -> Unit,
    allowTransparent: Boolean = false,
    bottomClearance: Dp = 0.dp,
    onApply: (Int?) -> Unit
) {
    val selection = remember(initialColor) { ColorPickerSelection(initialColor) }
    val canApply by remember(selection) { derivedStateOf { selection.transparent || selection.hex.length == 6 } }
    val roomForWheel = LocalConfiguration.current.screenHeightDp.dp - bottomClearance - PdfColorPickerStyle.surroundingControlsHeight
    val wheelSize = roomForWheel.coerceIn(PdfColorPickerStyle.minWheelSize, PdfColorPickerStyle.wheelSize)
    PdfEditorSheet(
        title, R.string.pdf_editor_text_color_detail, Icons.Outlined.Palette,
        onDismiss, action = R.string.pdf_tools_apply, actionEnabled = canApply,
        heightFraction = PdfColorPickerStyle.heightFraction, floating = true, closeLabel = R.string.pdf_editor_close_color_picker,
        onAction = { onApply(selection.color.takeUnless { selection.transparent }) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.md)) {
            ColorWheel(selection, wheelSize, Modifier.align(Alignment.CenterHorizontally))
            BrightnessControl(selection)
            HexColorField(selection)
            QuickColors(selection, allowTransparent)
        }
    }
}

@Composable
private fun ColorWheel(selection: ColorPickerSelection, maxSize: Dp, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.pdf_editor_color_wheel)
    var wheelWidth by remember { mutableIntStateOf(0) }
    val rim = if (LocalAppearanceMode.current == AppearanceMode.Light) LocalDocklyColors.current.border
        else PdfColorPickerStyle.markerRing
    Box(modifier.widthIn(max = maxSize).fillMaxWidth().aspectRatio(1f)
        .onSizeChanged { wheelWidth = it.width }
        .semantics { contentDescription = label }
        .pointerInput(selection) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = center.x - PdfColorPickerStyle.wheelRim.toPx() - PdfColorPickerStyle.wheelMarker.toPx() / 2f
                if (radius <= 0f || (down.position - center).getDistance() > center.x) return@awaitEachGesture
                var last = down.position
                selection.setWheel(last - center, radius)
                down.consume()
                try {
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        if (change.position != last) {
                            last = change.position
                            selection.setWheel(last - center, radius)
                        }
                        if (!change.pressed) break
                        change.consume()
                    }
                } finally {
                    selection.finishAdjustment()
                }
            }
        }
        .drawWithCache {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.minDimension / 2f - PdfColorPickerStyle.wheelRim.toPx()).coerceAtLeast(1f)
            val colorBrush = Brush.sweepGradient(PdfColorPickerStyle.wheelHue, center)
            val saturationBrush = Brush.radialGradient(listOf(Color.White, Color.Transparent), center, radius)
            onDrawBehind {
                drawCircle(colorBrush, radius, center)
                drawCircle(saturationBrush, radius, center)
                drawCircle(rim, radius, center, style = Stroke(PdfColorPickerStyle.wheelRim.toPx()))
            }
        }, contentAlignment = Alignment.Center) {
        Box(Modifier.size((PdfColorPickerStyle.wheelMarker + PdfColorPickerStyle.markerStroke) * 2)
            .graphicsLayer {
                val angle = -selection.hue * PI / 180
                val travel = wheelWidth / 2f - PdfColorPickerStyle.wheelRim.toPx() - PdfColorPickerStyle.wheelMarker.toPx() / 2f
                val reach = selection.saturation * travel.coerceAtLeast(0f)
                translationX = cos(angle).toFloat() * reach
                translationY = sin(angle).toFloat() * reach
                alpha = if (selection.transparent) 0f else 1f
            }
            .drawWithCache {
                val radius = PdfColorPickerStyle.wheelMarker.toPx()
                val stroke = PdfColorPickerStyle.markerStroke.toPx()
                val outline = Stroke(stroke / 2f)
                val ring = Stroke(stroke)
                onDrawBehind {
                    drawCircle(Color(selection.color), radius)
                    drawCircle(PdfColorPickerStyle.markerOutline, radius + stroke / 2f, style = outline)
                    drawCircle(PdfColorPickerStyle.markerRing, radius, style = ring)
                }
            })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrightnessControl(selection: ColorPickerSelection) {
    val label = stringResource(R.string.pdf_editor_brightness)
    val colors = LocalDocklyColors.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.pdf_editor_brightness_value, (selection.brightness * 100).roundToInt()),
                style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = selection.brightness, onValueChange = selection::setValue,
            onValueChangeFinished = selection::finishAdjustment,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            thumb = {
                Box(Modifier.size(PdfColorPickerStyle.sliderThumb)
                    .background(if (colors.isGlass) colors.textPrimary else colors.primary, CircleShape)
                    .border(PdfColorPickerStyle.wheelRim, colors.border, CircleShape))
            },
            track = {
                Spacer(Modifier.fillMaxWidth().height(PdfColorPickerStyle.sliderTrack).drawWithCache {
                    val bright = Color(selection.trackColor)
                    val stops = if (rtl) listOf(bright, Color.Black) else listOf(Color.Black, bright)
                    val gradient = Brush.horizontalGradient(stops)
                    val corner = CornerRadius(size.height / 2f)
                    onDrawBehind {
                        drawRoundRect(gradient, cornerRadius = corner)
                        drawRoundRect(colors.border, cornerRadius = corner, style = Stroke(GlassStyle.pdfRimWidth.toPx()))
                    }
                })
            }
        )
    }
}

@Composable
private fun HexColorField(selection: ColorPickerSelection) {
    val colors = LocalDocklyColors.current
    val shape = RoundedCornerShape(PdfEditorLayout.glassControlCorner)
    val surface = if (colors.isGlass) Modifier.pdfGlassControl(shape)
        else Modifier.background(colors.surfaceVariant, shape).border(GlassStyle.pdfRimWidth, colors.border, shape)
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.pdf_editor_hex_code)
    Row(Modifier.fillMaxWidth().then(surface).padding(horizontal = DocklySpacing.sm, vertical = DocklySpacing.xs),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
        val previewShape = RoundedCornerShape(DocklyShapes.medium)
        Box(Modifier.size(PdfColorPickerStyle.previewSize)
            .drawWithCache {
                val radius = CornerRadius(DocklyShapes.medium.toPx())
                onDrawBehind {
                    if (!selection.transparent) drawRoundRect(Color(selection.color), cornerRadius = radius)
                }
            }
            .border(PdfColorPickerStyle.wheelRim, colors.textSecondary, previewShape))
        OutlinedTextField(if (selection.transparent) "" else selection.hex, selection::editHex,
            Modifier.weight(1f), label = { Text(label) },
            placeholder = { if (selection.transparent) Text(stringResource(R.string.pdf_editor_transparent)) },
            prefix = { if (!selection.transparent) Text("#") }, singleLine = true, colors = pdfSheetFieldColors(),
            textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false))
        IconButton(onClick = {
            val hex = "#${selection.hex}"
            scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, hex))) }
        }, enabled = !selection.transparent && selection.hex.length == 6,
            modifier = if (colors.isGlass) Modifier.pdfGlassControl(CircleShape) else Modifier) {
            Icon(Icons.Outlined.ContentCopy, stringResource(R.string.pdf_editor_copy_hex), Modifier.size(PdfEditorLayout.toolIcon))
        }
    }
}

@Composable
private fun QuickColors(selection: ColorPickerSelection, allowTransparent: Boolean) {
    val colors = LocalDocklyColors.current
    val activeInk by remember(selection) {
        derivedStateOf { quickColors.firstOrNull { !selection.transparent && it.argb == selection.color && selection.hex.length == 6 } }
    }
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
            Text(stringResource(R.string.pdf_editor_quick_colors), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            if (allowTransparent) {
                FilterChip(selected = selection.transparent, onClick = selection::toggleTransparency,
                    modifier = if (colors.isGlass) Modifier.pdfGlassControl(CircleShape, selection.transparent) else Modifier,
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        labelColor = colors.textPrimary,
                        selectedContainerColor = if (colors.isGlass) Color.Transparent else colors.primaryContainer,
                        selectedLabelColor = colors.textPrimary
                    ),
                    border = if (colors.isGlass) null else FilterChipDefaults.filterChipBorder(
                        enabled = true, selected = selection.transparent
                    ),
                    label = { Text(stringResource(R.string.pdf_editor_transparent)) })
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.SpaceBetween) {
            quickColors.forEach { ink ->
                val label = stringResource(ink.label)
                val selected = activeInk == ink
                Box(Modifier.size(PdfEditorLayout.headerControl)
                    .selectable(selected, role = Role.RadioButton) { selection.select(ink.argb) }
                    .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
                    val outline = if (selected) Modifier.border(PdfColorPickerStyle.wheelRim, colors.primary, CircleShape) else Modifier
                    Box(Modifier.size(PdfColorPickerStyle.swatchSize + DocklySpacing.sm).then(outline), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(PdfColorPickerStyle.swatchSize).background(Color(ink.argb), CircleShape)
                            .border(PdfColorPickerStyle.wheelRim, colors.textSecondary, CircleShape))
                    }
                }
            }
        }
    }
}
