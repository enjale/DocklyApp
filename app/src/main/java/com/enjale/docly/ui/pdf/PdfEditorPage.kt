package com.enjale.docly.ui.pdf

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.*
import com.enjale.docly.ui.design.PdfEditorLayout
import com.enjale.docly.ui.design.AppearanceMode
import com.enjale.docly.ui.design.LocalAppearanceMode
import com.enjale.docly.ui.design.LocalDocklyWideLayout
import com.enjale.docly.ui.design.DocklySpacing
import com.enjale.docly.ui.design.DocklyMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Composable
internal fun PdfEditorPage(
    model: PdfToolsViewModel,
    zoom: MutableState<PdfEditorZoom>,
    modifier: Modifier,
    showNavigator: Boolean
) {
    val editor = model.editor
    val ratio = editor.page.orientation.aspectRatio
    val editing = editor.editingTextId != null
    val freezeWidth = editing || editor.isManipulating
    val scroll = rememberScrollState()
    var restingWidth by remember(ratio) { mutableStateOf(Dp.Unspecified) }
    val centerVertically = LocalDocklyWideLayout.current && !editing
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val navigatorSpace = if (showNavigator) PdfEditorLayout.navigatorHeight else 0.dp
        val availableHeight = (maxHeight - navigatorSpace).coerceAtLeast(0.dp)
        val fittedWidth = minOf(maxWidth, availableHeight * ratio, PdfEditorLayout.maxPageWidth)
        SideEffect { if (!freezeWidth && fittedWidth > 0.dp) restingWidth = fittedWidth }
        val width = if (freezeWidth && restingWidth != Dp.Unspecified) minOf(maxWidth, restingWidth) else fittedWidth
        if (width <= 0.dp) return@BoxWithConstraints
        val height = width / ratio
        val viewportHeight = maxOf(availableHeight, height)
        val viewport = with(density) {
            PdfEditorViewport(
                Size(maxWidth.roundToPx().toFloat(), viewportHeight.roundToPx().toFloat()),
                Size(width.roundToPx().toFloat(), height.roundToPx().toFloat()),
                centerVertically
            )
        }
        val latestViewport by rememberUpdatedState(viewport)
        Column(
            Modifier.fillMaxWidth().verticalScroll(scroll, enabled = editing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.fillMaxWidth().height(viewportHeight).clipToBounds().pinchPdfEditorPage(
                    gestureKey = zoom,
                    onPinchStart = editor::cancelGesture,
                    onTransform = { centroid, pan, scale ->
                        zoom.value = latestViewport.transform(zoom.value, centroid, pan, scale)
                    }
                ),
                contentAlignment = AbsoluteAlignment.TopLeft
            ) {
                Box(Modifier.size(width, height).graphicsLayer {
                    val view = zoom.value
                    val origin = viewport.origin(view)
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = view.scale
                    scaleY = view.scale
                    translationX = origin.x
                    translationY = origin.y
                }) {
                    PdfPaper(model, width, height)
                }
            }
            if (showNavigator) PdfEditorPageCounter(editor.pageIndex, editor.draft.pages.size, editor::goTo)
        }
    }
}

@Composable
private fun PdfPaper(model: PdfToolsViewModel, width: Dp, height: Dp) {
    val editor = model.editor
    val page = editor.page
    val orientation = page.orientation
    val shadow = if (LocalAppearanceMode.current == AppearanceMode.Light) PdfEditorLayout.paperShadowLight else Color.Black
    Box(Modifier.size(width, height)) {
        val density = LocalDensity.current
        val widthPx = with(density) { width.toPx() }
        val heightPx = with(density) { height.toPx() }
        val paper = RoundedCornerShape(PdfEditorLayout.paperCorner)
        Box(
            Modifier.matchParentSize().shadow(PdfEditorLayout.paperElevation, paper, ambientColor = shadow, spotColor = shadow)
                .clip(paper).background(PdfEditorLayout.paper).clickable(interactionSource = null, indication = null) { editor.select(null) }
        ) {
            for (element in page.elements) key(element.id) {
                val frame = element.placement
                val position = Modifier.absoluteOffset(width * frame.x, height * frame.y)
                    .size(width * frame.width, height * frame.height)
                val item = position
                    .then(if (editor.selectedId == element.id) Modifier.previewTransform(editor, element.id, frame, widthPx, heightPx)
                        else Modifier)
                    .clickable(interactionSource = null, indication = null) {
                        if (element is PdfElement.Text && element.linkUrl == null) editor.editText(element.id)
                        else editor.select(element.id)
                    }
                    .dragDraftElement(element.id, widthPx, heightPx, editor) { dx, dy -> editor.move(element.id, dx, dy) }
                when (element) {
                    is PdfElement.Text -> {
                        when {
                            editor.editingTextId == element.id -> PdfInlineText(editor, element, position, widthPx / orientation.width)
                            element.value.isEmpty() -> {
                                val hint = stringResource(R.string.pdf_editor_tap_to_type)
                                Box(
                                    item.clip(RoundedCornerShape(PdfEditorLayout.paperCorner))
                                        .background(PdfEditorLayout.selection.copy(alpha = 0.06f))
                                        .border(PdfEditorLayout.selectionBorder / 2, PdfEditorLayout.selection.copy(alpha = 0.50f),
                                            RoundedCornerShape(PdfEditorLayout.paperCorner))
                                        .padding(horizontal = DocklySpacing.xs),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(hint, color = PdfEditorLayout.paperInk.copy(alpha = 0.55f),
                                        fontSize = PdfEditorLayout.toolLabel, maxLines = 1)
                                }
                            }
                            else -> {
                                val layout = remember(element.value, element.style, element.frame.width, element.linkUrl, orientation) {
                                    draftTextLayout(element, orientation)
                                }
                                Canvas(item.semantics { contentDescription = element.value }) {
                                    drawIntoCanvas {
                                        val native = it.nativeCanvas
                                        val saved = native.save()
                                        native.scale(widthPx / orientation.width, heightPx / orientation.height)
                                        layout.draw(native)
                                        native.restoreToCount(saved)
                                    }
                                }
                            }
                        }
                    }
                    is PdfElement.Image -> PdfEditorImage(element, model, item)
                    is PdfElement.Shape -> {
                        val description = stringResource(R.string.pdf_editor_shape)
                        Canvas(item.semantics { contentDescription = description }) {
                            drawIntoCanvas {
                                it.nativeCanvas.drawDraftShape(element, RectF(0f, 0f, size.width, size.height))
                            }
                        }
                    }
                }
            }
        }
        val selected = editor.selected
        if (selected != null && selected.id != editor.editingTextId) {
            val frame = selected.placement
            val canResize = selected !is PdfElement.Image || !selected.fillPage
            val label = stringResource(R.string.pdf_tools_resize_image)
            Box(Modifier.size(width, height)) {
                Box(Modifier.absoluteOffset(width * frame.x, height * frame.y).size(width * frame.width, height * frame.height)
                    .previewTransform(editor, selected.id, frame, widthPx, heightPx)
                    .border(PdfEditorLayout.selectionBorder / 2, PdfEditorLayout.selection))
                if (canResize) {
                    val corners = listOf(0f to 0f, 1f to 0f, 0f to 1f, 1f to 1f)
                    val points = if (selected is PdfElement.Image) {
                        corners + listOf(0.5f to 0f, 0.5f to 1f, 0f to 0.5f, 1f to 0.5f)
                    } else corners
                    for ((handleX, handleY) in points) {
                        val x = width * (frame.x + frame.width * handleX)
                        val y = height * (frame.y + frame.height * handleY)
                        val touch = minOf(PdfEditorLayout.resizeTouchTarget, width * frame.width / 3, height * frame.height / 2)
                            .coerceAtLeast(PdfEditorLayout.handle)
                        Box(
                            Modifier.absoluteOffset(x - touch / 2, y - touch / 2).size(touch)
                                .graphicsLayer {
                                    val preview = editor.previewFrame(selected.id) ?: frame
                                    translationX = widthPx * (preview.x - frame.x + handleX * (preview.width - frame.width))
                                    translationY = heightPx * (preview.y - frame.y + handleY * (preview.height - frame.height))
                                }
                                .semantics { contentDescription = label }
                                .dragDraftElement(selected.id, widthPx, heightPx, editor) { dx, dy ->
                                    editor.resize(selected.id, if (handleX == 0.5f) 0f else dx,
                                        if (handleY == 0.5f) 0f else dy, handleX == 0f, handleY == 0f)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.size(PdfEditorLayout.handle).background(PdfEditorLayout.paper, CircleShape)
                                .border(PdfEditorLayout.selectionBorder, PdfEditorLayout.selection, CircleShape))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfInlineText(editor: PdfEditorState, text: PdfElement.Text, modifier: Modifier, scale: Float) {
    val focus = remember { FocusRequester() }
    val bringIntoView = remember { BringIntoViewRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val style = text.style
    val decoration = buildList {
        if (style.underline) add(TextDecoration.Underline)
        if (style.strike) add(TextDecoration.LineThrough)
    }
    LaunchedEffect(text.id) {
        focus.requestFocus()
        keyboard?.show()
    }
    LaunchedEffect(ime, density) {
        snapshotFlow { ime.getBottom(density) }.collectLatest { inset ->
            if (inset > 0) {
                delay(DocklyMotion.editorImeSettleMillis)
                bringIntoView.bringIntoView()
            }
        }
    }
    BasicTextField(
        value = text.value,
        onValueChange = { editor.typeText(text.id, it) },
        modifier = modifier.focusRequester(focus).bringIntoViewRequester(bringIntoView)
            .border(PdfEditorLayout.selectionBorder / 2, PdfEditorLayout.selection),
        textStyle = TextStyle(
            color = Color(style.customColor ?: style.color.argb),
            fontSize = with(density) { (style.size * scale).toSp() },
            fontFamily = when (style.font) {
                PdfFont.Sans -> FontFamily.SansSerif
                PdfFont.Serif -> FontFamily.Serif
                PdfFont.Mono -> FontFamily.Monospace
            },
            fontWeight = if (style.bold) FontWeight.Bold else FontWeight.Normal,
            fontStyle = if (style.italic) FontStyle.Italic else FontStyle.Normal,
            textAlign = when (style.alignment) {
                PdfAlignment.Left -> TextAlign.Left
                PdfAlignment.Center -> TextAlign.Center
                PdfAlignment.Right -> TextAlign.Right
                PdfAlignment.Justified -> TextAlign.Justify
            },
            textDecoration = TextDecoration.combine(decoration)
        ),
        cursorBrush = SolidColor(PdfEditorLayout.selection)
    )
}

private val PdfElement.placement: PdfFrame
    get() = if (this is PdfElement.Image) visibleFrame else frame

private fun Modifier.previewTransform(
    editor: PdfEditorState, id: Long, baseline: PdfFrame, pageWidth: Float, pageHeight: Float
) = graphicsLayer {
    val preview = editor.previewFrame(id) ?: baseline
    transformOrigin = TransformOrigin(0f, 0f)
    translationX = (preview.x - baseline.x) * pageWidth
    translationY = (preview.y - baseline.y) * pageHeight
    scaleX = preview.width / baseline.width
    scaleY = preview.height / baseline.height
}

private fun Modifier.dragDraftElement(
    id: Long, width: Float, height: Float, editor: PdfEditorState, onDrag: (Float, Float) -> Unit
) = pointerInput(id, width, height) {
    detectDragGestures(
        onDragStart = { editor.select(id); editor.beginGesture(id) },
        onDragEnd = editor::endGesture,
        onDragCancel = editor::endGesture
    ) { change, delta ->
        change.consume()
        onDrag(delta.x / width, delta.y / height)
    }
}

@Composable
internal fun PdfEditorImage(image: PdfElement.Image, model: PdfToolsViewModel, modifier: Modifier) {
    var failed by remember(image.uri) { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(null, image.uri) {
        value = null
        try {
            value = model.editorImage(image.uri)
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            failed = true
        }
    }
    val label = stringResource(R.string.pdf_tools_editor_image)
    Box(modifier.semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        val loaded = bitmap
        when {
            loaded != null -> Canvas(Modifier.fillMaxSize()) {
                drawIntoCanvas {
                    it.nativeCanvas.drawDraftImage(loaded, RectF(0f, 0f, size.width, size.height), image)
                }
            }
            failed -> Text(stringResource(R.string.pdf_tools_invalid_image), color = PdfEditorLayout.paperInk)
            else -> CircularProgressIndicator(Modifier.size(PdfEditorLayout.resizeKnob))
        }
    }
}
