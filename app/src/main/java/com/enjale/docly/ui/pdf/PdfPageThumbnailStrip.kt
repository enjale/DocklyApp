package com.enjale.docly.ui.pdf

import android.text.StaticLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.*
import com.enjale.docly.ui.design.DocklyShapes
import com.enjale.docly.ui.design.DocklySpacing
import com.enjale.docly.ui.design.LocalDocklyColors
import com.enjale.docly.ui.design.PdfEditorLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun PdfPageThumbnailStrip(editor: PdfEditorState, canAdd: Boolean, onSelect: (Int) -> Unit) {
    val pages = editor.draft.pages
    val canDrag = pages.size > 1
    val list = rememberLazyListState()
    var activeDrag by remember(pages) { mutableStateOf<PageThumbnailDrag?>(null) }
    val drag = activeDrag
    val destination = drag?.destination
    val order = remember(pages.size, drag?.source, destination) {
        pages.indices.toMutableList().apply {
            if (drag != null && destination != null) add(destination, removeAt(drag.source))
        }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val edgeWidth = with(density) { PdfEditorLayout.pageReorderEdge.toPx() }
    val scrollSpeed = with(density) { PdfEditorLayout.pageReorderScrollSpeed.toPx() }

    LaunchedEffect(drag, edgeWidth, scrollSpeed) {
        if (drag == null) return@LaunchedEffect
        var lastFrame = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val elapsedSeconds = ((now - lastFrame) / 1_000_000_000f).coerceAtMost(0.05f)
            lastFrame = now
            if (drag.updateDestination(list)) continue
            val viewportWidth = list.layoutInfo.viewportSize.width
            val edge = minOf(edgeWidth, viewportWidth / 2f)
            if (edge <= 0f) continue
            val startPressure = ((edge - drag.pointer) / edge).coerceIn(0f, 1f)
            val endPressure = ((drag.pointer - (viewportWidth - edge)) / edge).coerceIn(0f, 1f)
            if (startPressure != endPressure) list.scrollBy((endPressure - startPressure) * scrollSpeed * elapsedSeconds)
        }
    }

    val gestures = if (canDrag) Modifier.pointerInput(pages, list, rtl) {
        detectDragGesturesAfterLongPress(
            onDragStart = { touch ->
                val pointer = if (rtl) size.width - touch.x else touch.x
                val item = list.layoutInfo.visibleItemsInfo.firstOrNull {
                    it.key is Int && pointer >= it.offset && pointer < it.offset + it.size
                }
                if (item != null) activeDrag = PageThumbnailDrag(item.key as Int, pointer, pointer - item.offset, item.size)
            },
            onDrag = { _, delta ->
                activeDrag?.let { current ->
                    current.pointer += if (rtl) -delta.x else delta.x
                }
            },
            onDragEnd = {
                activeDrag?.let { current ->
                    current.updateDestination(list)
                    if (current.source != current.destination) {
                        list.keepViewport()
                        editor.movePage(current.source, current.destination)
                    }
                }
                activeDrag = null
            },
            onDragCancel = {
                if (activeDrag != null) list.keepViewport()
                activeDrag = null
            }
        )
    } else Modifier

    val moveEarlier = stringResource(R.string.pdf_editor_page_move_left)
    val moveLater = stringResource(R.string.pdf_editor_page_move_right)
    Box(Modifier.fillMaxWidth().clipToBounds().then(gestures)) {
        LazyRow(
            Modifier.fillMaxWidth(), state = list, userScrollEnabled = drag == null,
            horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)
        ) {
            itemsIndexed(order, key = { _, pageIndex -> pageIndex }) { position, pageIndex ->
                val lifted = drag?.source == pageIndex
                val modifier = when {
                    lifted -> Modifier.graphicsLayer { alpha = 0f }.clearAndSetSemantics {}
                    drag != null -> Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
                    else -> Modifier
                }
                val actions = if (canDrag && drag == null) buildList {
                    if (pageIndex > 0) add(CustomAccessibilityAction(moveEarlier) {
                        editor.movePage(pageIndex, pageIndex - 1)
                        true
                    })
                    if (pageIndex < pages.lastIndex) add(CustomAccessibilityAction(moveLater) {
                        editor.movePage(pageIndex, pageIndex + 1)
                        true
                    })
                } else emptyList()
                PageThumbnail(pages[pageIndex], position, editor.pageIndex == pageIndex, modifier, actions,
                    onClick = if (drag == null) ({ onSelect(pageIndex) }) else null)
            }
            if (canAdd) item(key = "add") {
                val orientation = editor.page.orientation
                Box(Modifier.height(thumbnailRowHeight), contentAlignment = Alignment.Center) {
                    OutlinedButton(onClick = editor::addPage, enabled = drag == null,
                        modifier = Modifier.pageThumbnailSize(orientation), shape = RoundedCornerShape(DocklyShapes.small),
                        contentPadding = PaddingValues(DocklySpacing.xs)
                    ) { Icon(Icons.Outlined.Add, stringResource(R.string.pdf_tools_add_page)) }
                }
            }
        }
        if (drag != null) {
            PageThumbnail(pages[drag.source], drag.destination, selected = true,
                modifier = Modifier.align(Alignment.TopStart).graphicsLayer {
                    translationX = if (rtl) -drag.left else drag.left
                }.clearAndSetSemantics {})
        }
    }
}

private class PageThumbnailDrag(val source: Int, pointer: Float, private val grabOffset: Float, private val width: Int) {
    var pointer by mutableFloatStateOf(pointer)
    var destination by mutableIntStateOf(source)
        private set
    val left: Float get() = pointer - grabOffset

    fun updateDestination(list: LazyListState): Boolean {
        val items = list.layoutInfo.visibleItemsInfo
        // Wait until the list measures the last move before testing another slot.
        if (items.any { it.key == source && it.index != destination }) return false
        val center = left + width / 2f
        val earlier = items.firstOrNull { it.key is Int && it.index < destination && center < it.offset + it.size / 2f }
        val later = items.lastOrNull { it.key is Int && it.index > destination && center > it.offset + it.size / 2f }
        val next = earlier?.index ?: later?.index ?: return false
        // LazyRow normally anchors the first visible key, which may be the page being moved.
        list.keepViewport()
        destination = next
        return true
    }
}

private fun LazyListState.keepViewport() {
    requestScrollToItem(firstVisibleItemIndex, firstVisibleItemScrollOffset)
}

@Composable
private fun PageThumbnail(
    page: PdfDraftPage,
    index: Int,
    selected: Boolean,
    modifier: Modifier,
    actions: List<CustomAccessibilityAction> = emptyList(),
    onClick: (() -> Unit)? = null
) {
    val colors = LocalDocklyColors.current
    val shapes = RoundedCornerShape(DocklyShapes.small)
    val orientation = page.orientation
    val description = stringResource(R.string.pdf_editor_page_thumbnail, index + 1, stringResource(orientation.label))
    val text by key(page) {
        produceState<Map<Long, StaticLayout>>(emptyMap()) {
            value = withContext(Dispatchers.Default) {
                page.elements.filterIsInstance<PdfElement.Text>().filter { it.value.isNotBlank() }
                    .associate { it.id to draftTextLayout(it, orientation) }
            }
        }
    }
    val interaction = if (onClick != null) Modifier.clickable(onClick = onClick).semantics {
        contentDescription = description
        customActions = actions
    } else Modifier
    Column(
        modifier.then(interaction),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)
    ) {
        Box(Modifier.height(thumbnailRowHeight), contentAlignment = Alignment.Center) {
            Canvas(Modifier.pageThumbnailSize(orientation).clip(shapes)
                .background(PdfEditorLayout.paper).border(PdfEditorLayout.selectionBorder / 2,
                    if (selected) PdfEditorLayout.sheetPrimary else colors.border, shapes)) {
                drawIntoCanvas { surface ->
                    val native = surface.nativeCanvas
                    val save = native.save()
                    native.scale(size.width / orientation.width, size.height / orientation.height)
                    for (element in page.elements) when (element) {
                        is PdfElement.Shape -> native.drawDraftShape(element, element.frame.rect(orientation))
                        is PdfElement.Text -> text[element.id]?.let { layout ->
                            val origin = native.save()
                            native.translate(element.frame.x * orientation.width, element.frame.y * orientation.height)
                            layout.draw(native)
                            native.restoreToCount(origin)
                        }
                        is PdfElement.Image -> {
                            val frame = element.visibleFrame
                            native.drawDraftShape(PdfElement.Shape(element.id, PdfShape.Rectangle, PdfInk.Lavender, frame), frame.rect(orientation))
                        }
                    }
                    native.restoreToCount(save)
                }
            }
        }
        Text((index + 1).toString(), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.labelMedium)
    }
}

private val thumbnailRowHeight = PdfEditorLayout.sheetThumbnailWidth / PdfPageOrientation.Portrait.aspectRatio

private fun Modifier.pageThumbnailSize(orientation: PdfPageOrientation): Modifier {
    val shortEdge = PdfEditorLayout.sheetThumbnailWidth
    val width = if (orientation == PdfPageOrientation.Portrait) shortEdge else shortEdge * orientation.aspectRatio
    return width(width).aspectRatio(orientation.aspectRatio)
}
