package com.enjale.docly.ui.pdf

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfElement
import com.enjale.docly.engine.pdf.PdfInk
import com.enjale.docly.engine.pdf.PdfTextStyle
import com.enjale.docly.ui.design.*
import kotlinx.coroutines.launch

private sealed interface EditorPanel {
    data object Pages : EditorPanel
    data class Shape(val initial: PdfElement.Shape?) : EditorPanel
    data class Link(val initial: PdfElement.Text?) : EditorPanel
    data class Text(val initial: PdfElement.Text) : EditorPanel
    data class TextColor(
        val initial: Int,
        val onCommit: (Int) -> Text?,
        val onCancel: Text? = null
    ) : EditorPanel
}

private fun PdfTextStyle.withColor(argb: Int): PdfTextStyle {
    val ink = PdfInk.entries.firstOrNull { it.argb == argb }
    return if (ink != null) copy(color = ink, customColor = null) else copy(customColor = argb)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfEditorScreen(
    model: PdfToolsViewModel,
    defaultName: String,
    onClose: () -> Unit,
    onPickImage: (Long?) -> Unit,
    onPreview: () -> Unit
) {
    val editor = model.editor
    val wide = LocalDocklyWideLayout.current
    val pageLayer = if (LocalDocklyColors.current.isGlass) Modifier.graphicsLayer() else Modifier
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val documentName = editor.documentName ?: defaultName
    val pageZoom = rememberSaveable(editor.pageIndex, editor.page.orientation, stateSaver = PdfEditorZoom.Saver) {
        mutableStateOf(PdfEditorZoom())
    }
    var editingName by rememberSaveable { mutableStateOf(false) }
    var nameInput by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    var confirmClose by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf<EditorPanel?>(null) }
    var queuedPanel by remember { mutableStateOf<EditorPanel?>(null) }
    var changingOrientation by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sheet = remember { PdfEditorSheetState() }
    val shapeColorSheet = remember { PdfEditorSheetState() }
    var shapeColor by remember { mutableStateOf<ShapeColorRequest?>(null) }
    var inspectorHeight by remember { mutableIntStateOf(0) }
    val colorOpen = panel is EditorPanel.TextColor
    val canClearInspector = !wide && LocalConfiguration.current.screenHeightDp.dp >= PdfColorPickerStyle.minHeightForInspectorClearance &&
        !WindowInsets.isImeVisible
    val colorClearance = if (colorOpen && canClearInspector) {
        with(LocalDensity.current) { inspectorHeight.toDp() }
    } else 0.dp
    fun finishRename(hideKeyboard: Boolean) {
        if (!editingName) return
        editingName = false
        editor.renameDocument(nameInput.text.takeUnless { it == defaultName }.orEmpty())
        if (hideKeyboard) {
            focus.clearFocus()
            keyboard?.hide()
        }
    }
    fun showPanel(destination: EditorPanel) {
        finishRename(hideKeyboard = true)
        editor.finishText()
        panel = destination
        sheet.show()
    }
    fun replacePanel(destination: EditorPanel?) {
        queuedPanel = destination
        sheet.dismiss()
    }
    val dismissPanel = {
        if (sheet.isOpen) replacePanel((panel as? EditorPanel.TextColor)?.onCancel)
    }
    LaunchedEffect(sheet.isMounted) {
        if (!sheet.isMounted) {
            val destination = queuedPanel
            queuedPanel = null
            panel = null
            if (destination != null) showPanel(destination)
        }
    }
    LaunchedEffect(shapeColorSheet.isMounted) {
        if (!shapeColorSheet.isMounted) shapeColor = null
    }
    fun openTextColor(style: PdfTextStyle, onApply: (PdfTextStyle) -> Unit) {
        showPanel(EditorPanel.TextColor(style.customColor ?: style.color.argb, onCommit = { argb ->
            onApply(style.withColor(argb))
            null
        }))
    }
    val close = {
        if (shapeColorSheet.isMounted) shapeColorSheet.dismiss()
        else if (sheet.isMounted) dismissPanel()
        else if (editingName) finishRename(hideKeyboard = true)
        else if (editor.editingTextId != null) editor.finishText()
        else if (!changingOrientation) {
            if (editor.hasContent) confirmClose = true else onClose()
        }
    }
    val selected = editor.selected
    val activeTool = when {
        sheet.isOpen -> when (panel) {
            is EditorPanel.Text, is EditorPanel.TextColor -> 0
            is EditorPanel.Shape -> 2
            is EditorPanel.Link -> 3
            EditorPanel.Pages -> 4
            null -> null
        }
        selected is PdfElement.Text -> if (selected.linkUrl == null) 0 else 3
        selected is PdfElement.Image -> 1
        selected is PdfElement.Shape -> 2
        else -> null
    }

    PdfWorkspace(
        onDismiss = close, editorChrome = true, modal = sheet.isMounted,
        overlay = {
            PdfEditorSheetOverlay(state = sheet, onDismiss = dismissPanel, floating = colorOpen,
                bottomClearance = colorClearance, backgrounded = shapeColorSheet.isMounted, sidePanel = wide && !colorOpen) {
                when (val current = panel) {
                    is EditorPanel.Shape -> PdfShapeSheet(initial = current.initial, onDismiss = dismissPanel,
                        activeColor = shapeColor?.target, onOpenColor = { request ->
                            shapeColor = request
                            shapeColorSheet.show()
                        }) { shape ->
                        if (current.initial == null) editor.insertShape(shape) else editor.put(shape)
                        dismissPanel()
                    }
                    is EditorPanel.Link -> PdfLinkSheet(current.initial, onDismiss = dismissPanel) { label, address ->
                        val element = current.initial ?: editor.newText().let { it.copy(style = it.style.copy(color = PdfInk.Blue)) }
                        editor.putText(element.copy(value = label, linkUrl = address))
                        dismissPanel()
                    }
                    EditorPanel.Pages -> PdfPagesSheet(editor, changingOrientation, onOrientationChange = { orientation ->
                        if (!changingOrientation && editor.documentOrientation != orientation) {
                            changingOrientation = true
                            scope.launch {
                                try {
                                    editor.setDocumentOrientation(orientation)
                                } finally {
                                    changingOrientation = false
                                }
                            }
                        }
                    }, onDismiss = dismissPanel)
                    is EditorPanel.Text -> PdfTextStyleSheet(current.initial, onDismiss = dismissPanel, onOpenColor = { draft ->
                        val style = draft.style
                        replacePanel(EditorPanel.TextColor(
                            style.customColor ?: style.color.argb,
                            onCommit = { argb -> EditorPanel.Text(draft.copy(style = style.withColor(argb))) },
                            onCancel = EditorPanel.Text(draft)
                        ))
                    }) {
                        editor.putText(it)
                        dismissPanel()
                    }
                    is EditorPanel.TextColor -> PdfColorPickerSheet(R.string.pdf_editor_text_color, current.initial, dismissPanel,
                        bottomClearance = colorClearance) { argb ->
                        if (sheet.isOpen && argb != null) replacePanel(current.onCommit(argb))
                    }
                    null -> Unit
                }
            }
            shapeColor?.let { request ->
                val clearance = if (canClearInspector) PdfColorPickerStyle.shapeControlsClearance else 0.dp
                PdfEditorSheetOverlay(state = shapeColorSheet, floating = true, bottomClearance = clearance) {
                    PdfColorPickerSheet(request.target.title, request.initialColor, shapeColorSheet::dismiss,
                        allowTransparent = request.allowTransparent, bottomClearance = clearance) { argb ->
                        if (shapeColorSheet.isOpen) {
                            request.onApply(argb)
                            shapeColorSheet.dismiss()
                        }
                    }
                }
            }
        }
    ) {
        Row(
            Modifier.fillMaxWidth().pdfEditorHeader(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PdfHeaderButton(DockSymbol.EditorBack, R.string.pdf_editor_back, mirrorsInRtl = true, onClick = close)
            PdfEditorTitle(name = documentName, editing = nameInput.takeIf { editingName },
                onStart = {
                    editor.finishText()
                    nameInput = TextFieldValue(documentName, selection = TextRange(0, documentName.length))
                    editingName = true
                },
                onChange = { nameInput = it }, onDone = { finishRename(hideKeyboard = true) },
                onFocusLost = { finishRename(hideKeyboard = false) }, modifier = Modifier.weight(1f))
            PdfHeaderButton(DockSymbol.EditorUndo, R.string.pdf_editor_undo, enabled = editor.canUndo && !changingOrientation,
                mirrorsInRtl = true, onClick = editor::undo)
            PdfHeaderButton(DockSymbol.EditorRedo, R.string.pdf_editor_redo, enabled = editor.canRedo && !changingOrientation,
                mirrorsInRtl = true, onClick = editor::redo)
            PdfHeaderButton(DockSymbol.EditorPreview, R.string.pdf_tools_preview, enabled = !changingOrientation, highlighted = true) {
                finishRename(hideKeyboard = true)
                onPreview()
            }
        }

        val commands = listOf(
            PdfEditorCommand(DockSymbol.EditorText, R.string.pdf_editor_text, onClick = editor::addTextBlock),
            PdfEditorCommand(DockSymbol.EditorImage, R.string.pdf_editor_image, enabled = editor.canAddImage) { onPickImage(null) },
            PdfEditorCommand(DockSymbol.EditorShape, R.string.pdf_editor_shape) { showPanel(EditorPanel.Shape(null)) },
            PdfEditorCommand(DockSymbol.EditorLink, R.string.pdf_editor_link) {
                showPanel(EditorPanel.Link((selected as? PdfElement.Text)?.takeIf { it.linkUrl != null }))
            },
            PdfEditorCommand(DockSymbol.EditorPage, R.string.pdf_editor_page) { showPanel(EditorPanel.Pages) }
        )
        PdfEditorContent(commands, activeTool, sheet.isMounted, page = { modifier ->
            val pageInsets = if (wide) Modifier else Modifier.padding(
                start = PdfEditorLayout.pageSideInset, end = PdfEditorLayout.pageSideInset, top = PdfEditorLayout.pageTopInset
            )
            PdfEditorPage(model, pageZoom, modifier.then(pageInsets).then(pageLayer),
                showNavigator = selected !is PdfElement.Image || editor.draft.pages.size > 1)
        }) {
            Box(Modifier.fillMaxWidth().onSizeChanged { inspectorHeight = it.height }) {
                when (selected) {
                    is PdfElement.Text -> PdfTextToolbar(
                        selected.style,
                        onOpenColor = { openTextColor(selected.style) { editor.putText(selected.copy(style = it)) } },
                        onChange = { editor.putText(selected.copy(style = it)) },
                        onFinishTyping = if (editor.editingTextId == selected.id) editor::finishText else null,
                        objectActions = {
                            PdfTextObjectMenu(isLink = selected.linkUrl != null,
                                onEdit = {
                                    showPanel(if (selected.linkUrl == null) EditorPanel.Text(selected) else EditorPanel.Link(selected))
                                },
                                onRemove = { editor.deleteElement(selected.id) }
                            )
                        }
                    )
                    is PdfElement.Image -> PdfImageInspector(model, selected, onReplace = { onPickImage(selected.id) })
                    is PdfElement.Shape -> PdfInspector {
                        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            itemVerticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { editor.select(null) }) { Text(stringResource(R.string.pdf_tools_close_preview)) }
                            TextButton(onClick = { showPanel(EditorPanel.Shape(selected)) }) { Text(stringResource(R.string.pdf_editor_edit_shape)) }
                            IconButton(onClick = { editor.deleteElement(selected.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.pdf_tools_remove_object),
                                    Modifier.size(PdfEditorLayout.toolIcon), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    null -> PdfTextToolbar(
                        editor.defaultTextStyle,
                        onOpenColor = { openTextColor(editor.defaultTextStyle) { editor.defaultTextStyle = it } },
                        onChange = { editor.defaultTextStyle = it }
                    )
                }
            }
        }
    }

    if (confirmClose) PdfEditorConfirmation(R.string.pdf_tools_discard_draft, { confirmClose = false }, onClose)
}

@Composable
private fun PdfHeaderButton(
    symbol: DockSymbol, label: Int, enabled: Boolean = true, highlighted: Boolean = false, mirrorsInRtl: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalDocklyColors.current
    val description = stringResource(label)
    val mirror = mirrorsInRtl && LocalLayoutDirection.current == LayoutDirection.Rtl
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(PdfEditorLayout.headerControl)
        .semantics { contentDescription = description }) {
        val badge = if (highlighted) Modifier.size(PdfEditorLayout.previewBadgeSize).pdfPreviewBadge() else Modifier
        Box(badge, contentAlignment = Alignment.Center) {
            DockOutline(symbol, Modifier.size(PdfEditorLayout.headerIcon).graphicsLayer { scaleX = if (mirror) -1f else 1f }) {
                if (enabled) colors.textPrimary else colors.textDisabled
            }
        }
    }
}

@Composable
internal fun EditorTopTool(
    icon: DockSymbol, label: Int, modifier: Modifier, active: Boolean = false, enabled: Boolean = true,
    sideRail: Boolean = false, onClick: () -> Unit
) {
    EditorControlTile(label, modifier, active, enabled, panel = false, destructive = false, sideRail = sideRail, onClick = onClick) { tint ->
        DockOutline(icon, Modifier.size(PdfEditorLayout.toolIcon)) { tint }
    }
}

@Composable
internal fun EditorTool(
    icon: ImageVector, label: Int, modifier: Modifier = Modifier, enabled: Boolean = true,
    destructive: Boolean = false, onClick: () -> Unit
) {
    EditorControlTile(label, modifier, active = false, enabled = enabled, panel = true, destructive = destructive,
        onClick = onClick) { tint ->
        Icon(icon, null, Modifier.size(PdfEditorLayout.toolIcon), tint = tint)
    }
}

@Composable
private fun EditorControlTile(
    label: Int, modifier: Modifier, active: Boolean, enabled: Boolean, panel: Boolean, destructive: Boolean,
    sideRail: Boolean = false, onClick: () -> Unit, icon: @Composable (Color) -> Unit
) {
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val foreground = when {
        !enabled -> colors.textDisabled
        active -> colors.dockSelectedIcon
        colors.isGlass && !panel -> colors.textSecondary
        else -> colors.textPrimary
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) DocklyMotion.dockPressScale else 1f,
        animationSpec = tween(DocklyMotion.dockPressMillis, easing = DocklyMotion.glide),
        label = "Editor tool press"
    )
    val tileSurface = if (panel) {
        val tileShape = RoundedCornerShape(PdfEditorLayout.panelInnerCorner)
        val background = when {
            destructive && light -> PdfEditorLayout.deleteTileLight
            destructive -> MaterialTheme.colorScheme.errorContainer
            colors.isGlass -> Color.Transparent
            light -> PdfEditorLayout.editorTileLight
            else -> colors.surfaceVariant
        }
        Modifier.clip(tileShape).background(background)
            .then(if (colors.isGlass) Modifier.pdfGlassControl(tileShape) else Modifier)
    } else if (sideRail && active) {
        if (colors.isGlass) Modifier.pdfGlassControl(CircleShape, selected = true)
        else Modifier.background(colors.dockSelected, CircleShape)
    } else Modifier
    val minHeight = when {
        sideRail -> DocklyWideLayout.editorToolHeight
        panel -> PdfEditorLayout.panelTileHeight
        else -> PdfEditorLayout.topToolHeight
    }
    Column(
        modifier.heightIn(min = minHeight)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled,
                role = Role.Button, onClick = onClick)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(tileSurface)
            .padding(horizontal = DocklySpacing.xs, vertical = if (sideRail) DocklySpacing.xs else DocklySpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(if (destructive) MaterialTheme.colorScheme.error else foreground)
        Spacer(Modifier.height(DocklySpacing.xs))
        Text(stringResource(label), color = foreground, fontSize = PdfEditorLayout.toolLabel, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun PdfWorkspace(
    onDismiss: () -> Unit, editorChrome: Boolean = false, modal: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val background = when {
        colors.isGlass -> Modifier.background(GlassStyle.pdfWorkspaceVeil)
        light && editorChrome -> Modifier.background(Brush.verticalGradient(listOf(
            PdfEditorLayout.workspaceLightTop, PdfEditorLayout.workspaceLightBottom, PdfEditorLayout.workspaceCornerLight
        )))
        light -> Modifier.background(PdfEditorLayout.workspaceLightTop)
        else -> Modifier.background(colors.background)
    }
    BackHandler(onBack = onDismiss)
    CompositionLocalProvider(LocalContentColor provides colors.textPrimary) {
        Box(Modifier.fillMaxSize().then(background)
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
            Column(
                Modifier.fillMaxSize().then(if (modal) Modifier.clearAndSetSemantics {} else Modifier.imePadding()),
                content = content
            )
            overlay()
        }
    }
}

@Composable
internal fun PdfInspector(content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalDocklyColors.current
    val wide = LocalDocklyWideLayout.current
    val shape = if (colors.isGlass) RoundedCornerShape(PdfEditorLayout.glassPanelCorner)
        else if (wide) RoundedCornerShape(PdfEditorLayout.panelOuterCorner)
        else RoundedCornerShape(topStart = PdfEditorLayout.panelOuterCorner, topEnd = PdfEditorLayout.panelOuterCorner)
    val surface = when {
        colors.isGlass -> (if (wide) Modifier else Modifier.padding(
            start = PdfEditorLayout.glassPanelInset, end = PdfEditorLayout.glassPanelInset, bottom = DocklySpacing.sm
        )).pdfGlassPanel(shape)
        LocalAppearanceMode.current == AppearanceMode.Light -> Modifier.clip(shape)
            .background(Brush.verticalGradient(listOf(PdfEditorLayout.inspectorLightTop, PdfEditorLayout.inspectorLightBottom)))
            .border(PdfEditorLayout.selectionBorder / 2, PdfEditorLayout.inspectorLightTop, shape)
        else -> Modifier.dialogSurface(colors, shape)
    }
    Column(
        Modifier.fillMaxWidth().then(if (wide) Modifier.fillMaxHeight() else Modifier).then(surface)
            .then(if (wide) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = DocklySpacing.md, vertical = DocklySpacing.sm),
        content = content
    )
}

@Composable
internal fun PdfEditorPageCounter(index: Int, count: Int, onPage: (Int) -> Unit) {
    val colors = LocalDocklyColors.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val chrome = if (colors.isGlass) Modifier.padding(top = DocklySpacing.xs).pdfGlassControl(CircleShape) else Modifier
    Row(
        Modifier.widthIn(max = PdfEditorLayout.navigatorWidth).fillMaxWidth()
            .height(PdfEditorLayout.navigatorHeight).then(chrome),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        val previous = stringResource(R.string.pdf_tools_previous_page)
        val next = stringResource(R.string.pdf_tools_next_page)
        IconButton(onClick = { onPage(index - 1) }, enabled = index > 0, modifier = Modifier.semantics {
            contentDescription = previous
        }) {
            DockOutline(DockSymbol.Chevron, Modifier.size(PdfEditorLayout.toolIcon).graphicsLayer { scaleX = if (rtl) 1f else -1f }) {
                if (index > 0) colors.textPrimary else colors.textDisabled
            }
        }
        Text(stringResource(R.string.pdf_tools_page_count, index + 1, count),
            fontSize = PdfEditorLayout.pageCounter, fontWeight = FontWeight.Medium)
        IconButton(onClick = { onPage(index + 1) }, enabled = index + 1 < count, modifier = Modifier.semantics {
            contentDescription = next
        }) {
            DockOutline(DockSymbol.Chevron, Modifier.size(PdfEditorLayout.toolIcon).graphicsLayer { scaleX = if (rtl) -1f else 1f }) {
                if (index + 1 < count) colors.textPrimary else colors.textDisabled
            }
        }
    }
}

@Composable
private fun PdfEditorConfirmation(title: Int, onCancel: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(title)) },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(android.R.string.ok)) } }
    )
}
