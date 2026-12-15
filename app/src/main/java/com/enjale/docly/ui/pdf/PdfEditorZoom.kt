package com.enjale.docly.ui.pdf

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.enjale.docly.ui.design.PdfEditorLayout

internal data class PdfEditorZoom(val scale: Float = 1f, val relativeOffset: Offset = Offset.Zero) {
    companion object {
        val Saver = listSaver<PdfEditorZoom, Float>(
            save = { listOf(it.scale, it.relativeOffset.x, it.relativeOffset.y) },
            restore = { PdfEditorZoom(it[0], Offset(it[1], it[2])) }
        )
    }
}

internal class PdfEditorViewport(
    private val viewport: Size,
    private val paper: Size,
    private val centerVertically: Boolean
) {
    private val restingOrigin = clamp(Offset.Zero, 1f)

    fun origin(zoom: PdfEditorZoom): Offset = clamp(
        restingOrigin + Offset(zoom.relativeOffset.x * paper.width, zoom.relativeOffset.y * paper.height),
        zoom.scale
    )

    fun transform(zoom: PdfEditorZoom, centroid: Offset, pan: Offset, factor: Float): PdfEditorZoom {
        val scale = (zoom.scale * factor).coerceIn(1f, PdfEditorLayout.maxZoom)
        if (scale == 1f) return PdfEditorZoom()
        val anchored = centroid + pan - (centroid - origin(zoom)) * (scale / zoom.scale)
        val offset = clamp(anchored, scale) - restingOrigin
        return PdfEditorZoom(scale, Offset(offset.x / paper.width, offset.y / paper.height))
    }

    private fun clamp(origin: Offset, scale: Float): Offset {
        val horizontal = viewport.width - paper.width * scale
        val vertical = viewport.height - paper.height * scale
        return Offset(
            if (horizontal >= 0f) horizontal / 2f else origin.x.coerceIn(horizontal, 0f),
            if (vertical >= 0f) {
                if (centerVertically) vertical / 2f else 0f
            } else origin.y.coerceIn(vertical, 0f)
        )
    }
}

internal fun Modifier.pinchPdfEditorPage(
    gestureKey: Any,
    onPinchStart: () -> Unit,
    onTransform: (centroid: Offset, pan: Offset, scale: Float) -> Unit
): Modifier = pointerInput(gestureKey) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var pinching = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (!pinching && event.changes.count { it.pressed } >= 2) {
                pinching = true
                onPinchStart()
            }
            if (pinching) {
                if (event.changes.count { it.pressed && it.previousPressed } >= 2) {
                    onTransform(event.calculateCentroid(useCurrent = false), event.calculatePan(), event.calculateZoom())
                }
                // Keep the gesture away from object drags and taps until every finger lifts.
                event.changes.forEach { it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}
