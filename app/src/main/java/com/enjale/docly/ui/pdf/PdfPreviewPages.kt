package com.enjale.docly.ui.pdf

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PDF_PAGE_HEIGHT
import com.enjale.docly.engine.pdf.PDF_PAGE_WIDTH
import com.enjale.docly.engine.pdf.PdfExport
import com.enjale.docly.ui.design.DocklySpacing
import com.enjale.docly.ui.design.PdfEditorLayout
import com.enjale.docly.ui.design.PdfPreviewLayout
import kotlinx.coroutines.CancellationException
import kotlin.math.abs

internal sealed interface PreviewPageImage {
    data object Loading : PreviewPageImage
    data object Failed : PreviewPageImage
    data class Ready(val bitmap: ImageBitmap) : PreviewPageImage
}

@Composable
internal fun rememberPreviewPageImage(
    model: PdfToolsViewModel, export: PdfExport, index: Int, maxEdge: Int, retry: Int = 0
): State<PreviewPageImage> = key(export, index, maxEdge, retry) {
    produceState<PreviewPageImage>(PreviewPageImage.Loading) {
        value = try {
            // The painter owns the published bitmap while it is displayed. Removing the page releases the reference.
            PreviewPageImage.Ready(model.preview(export, index, maxEdge).asImageBitmap())
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            PreviewPageImage.Failed
        }
    }
}

@Composable
internal fun PdfPreviewPages(
    model: PdfToolsViewModel,
    export: PdfExport,
    index: Int,
    count: Int,
    turns: Int,
    zoom: Float,
    onZoom: (Float) -> Unit,
    viewportReset: Int,
    continuous: Boolean,
    list: LazyListState,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val pageArea = Modifier.widthIn(max = PdfPreviewLayout.maxPaperWidth).fillMaxWidth()
            .padding(horizontal = DocklySpacing.md, vertical = DocklySpacing.xs)
        val viewportHeight = maxHeight - DocklySpacing.sm
        if (continuous) {
            LazyColumn(pageArea.fillMaxHeight(), state = list, horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DocklySpacing.md),
                contentPadding = PaddingValues(vertical = DocklySpacing.sm)) {
                items(count, key = { it }) { page ->
                    PreviewPage(model, export, page, count, turns, zoom, onZoom, viewportReset, viewportHeight, true)
                }
            }
        } else {
            Box(pageArea.fillMaxHeight()) {
                PreviewPage(model, export, index, count, turns, zoom, onZoom, viewportReset, viewportHeight, false)
            }
        }
    }
}

@Composable
private fun PreviewPage(
    model: PdfToolsViewModel,
    export: PdfExport,
    index: Int,
    count: Int,
    turns: Int,
    zoom: Float,
    onZoom: (Float) -> Unit,
    viewportReset: Int,
    viewportHeight: Dp,
    continuous: Boolean
) {
    var retry by remember(export, index) { mutableIntStateOf(0) }
    val edge = if (continuous) PdfPreviewLayout.scrollPageEdge else PdfPreviewLayout.pageEdge
    val state by rememberPreviewPageImage(model, export, index, edge, retry)
    val bitmap = (state as? PreviewPageImage.Ready)?.bitmap
    val caption = stringResource(R.string.pdf_tools_page_count, index + 1, count)
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val width = bitmap?.width ?: PDF_PAGE_WIDTH
        val height = bitmap?.height ?: PDF_PAGE_HEIGHT
        val sideways = turns % 2 != 0
        val ratio = if (sideways) height.toFloat() / width else width.toFloat() / height
        val fittedWidth = minOf(maxWidth, viewportHeight * ratio).coerceAtLeast(Dp.Hairline)
        val fittedHeight = fittedWidth / ratio
        val paperWidth = if (sideways) fittedHeight else fittedWidth
        val paperHeight = if (sideways) fittedWidth else fittedHeight
        val canvasWidth = maxWidth
        val canvasHeight = if (continuous) fittedHeight * zoom else viewportHeight.coerceAtLeast(Dp.Hairline)
        val density = LocalDensity.current
        fun clampPan(offset: Offset, scale: Float): Offset = with(density) {
            val limitX = ((fittedWidth * scale - canvasWidth).toPx() / 2f).coerceAtLeast(0f)
            val limitY = ((fittedHeight * scale - canvasHeight).toPx() / 2f).coerceAtLeast(0f)
            Offset(offset.x.coerceIn(-limitX, limitX), if (continuous) 0f else offset.y.coerceIn(-limitY, limitY))
        }
        var pan by remember(export, index, turns, viewportReset) { mutableStateOf(Offset.Zero) }
        val transform = rememberTransformableState { scale, delta, _ ->
            val updatedZoom = (zoom * scale).coerceIn(PdfPreviewLayout.minZoom, PdfPreviewLayout.maxZoom)
            if (updatedZoom != zoom) onZoom(updatedZoom)
            pan = clampPan(pan + delta, updatedZoom)
        }
        val gestures = if (bitmap == null) Modifier else Modifier.transformable(
            state = transform,
            canPan = { delta -> zoom > PdfPreviewLayout.minZoom && (!continuous || abs(delta.x) > abs(delta.y)) }
        )
        Box(Modifier.fillMaxWidth().height(canvasHeight).clipToBounds().then(gestures), contentAlignment = Alignment.Center) {
            when (val page = state) {
                PreviewPageImage.Loading -> CircularProgressIndicator()
                PreviewPageImage.Failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.pdf_tools_preview_failed))
                    TextButton(onClick = { retry++ }) { Text(stringResource(R.string.pdf_preview_retry)) }
                }
                is PreviewPageImage.Ready -> {
                    val shape = RoundedCornerShape(PdfPreviewLayout.paperCorner)
                    Image(page.bitmap, caption,
                        Modifier.requiredSize(paperWidth, paperHeight).graphicsLayer {
                            val position = clampPan(pan, zoom)
                            scaleX = zoom
                            scaleY = zoom
                            rotationZ = turns * 90f
                            translationX = position.x
                            translationY = position.y
                        }.shadow(PdfPreviewLayout.paperElevation, shape).clip(shape).background(PdfEditorLayout.paper),
                        contentScale = ContentScale.FillBounds)
                }
            }
        }
    }
}
