package com.enjale.docly.ui.pdf

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfFrame
import com.enjale.docly.ui.design.DocklyShapes
import kotlin.math.roundToInt

@Composable
internal fun PdfImagePlacement(
    frame: PdfFrame,
    aspectLocked: Boolean,
    onChange: (PdfFrame) -> Unit,
    onDismiss: () -> Unit,
    onApply: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(DocklyShapes.dialog),
        title = { Text(stringResource(R.string.pdf_tools_image_placement)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                PlacementSlider(R.string.pdf_tools_image_x, frame.x, 0f, 1f - frame.width) {
                    onChange(frame.move(it - frame.x, 0f))
                }
                PlacementSlider(R.string.pdf_tools_image_y, frame.y, 0f, 1f - frame.height) {
                    onChange(frame.move(0f, it - frame.y))
                }
                PlacementSlider(R.string.pdf_tools_image_width, frame.width, PdfFrame.MIN_SIZE, 1f - frame.x) {
                    onChange(frame.resizeCorner(it - frame.width, 0f, left = false, top = false, locked = aspectLocked))
                }
                PlacementSlider(R.string.pdf_tools_image_height, frame.height, PdfFrame.MIN_SIZE, 1f - frame.y) {
                    onChange(frame.resizeCorner(0f, it - frame.height, left = false, top = false, locked = aspectLocked))
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
        confirmButton = { TextButton(onClick = onApply) { Text(stringResource(R.string.pdf_tools_apply)) } }
    )
}

@Composable
private fun PlacementSlider(label: Int, value: Float, min: Float, max: Float, onChange: (Float) -> Unit) {
    val upper = maxOf(min, max)
    val adjustable = upper - min > 0.001f
    Text(stringResource(label, (value * 100).roundToInt()), style = MaterialTheme.typography.labelLarge)
    Slider(
        value = if (adjustable) value.coerceIn(min, upper) else 0f,
        valueRange = if (adjustable) min..upper else 0f..1f,
        enabled = adjustable,
        onValueChange = onChange
    )
}
