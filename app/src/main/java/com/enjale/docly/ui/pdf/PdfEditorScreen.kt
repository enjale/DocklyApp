package com.enjale.docly.ui.pdf

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfElement
import com.enjale.docly.engine.pdf.PdfInk
import com.enjale.docly.ui.design.*

private sealed interface EditorPanel {
    data object Pages : EditorPanel
    data class Shape(val initial: PdfElement.Shape?) : EditorPanel
    data class Link(val initial: PdfElement.Text?) : EditorPanel
    data class Text(val initial: PdfElement.Text) : EditorPanel
}

@Composable
internal fun PdfEditorScreen(
    model: PdfToolsViewModel,
    onClose: () -> Unit,
    onPickImage: (Long?) -> Unit,
    onPreview: () -> Unit
) {
    val editor = model.editor
    var confirmClose by remember { mutableStateOf(false) }
    var confirmDeletePage by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf<EditorPanel?>(null) }
    var panelOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val dismissPanel = { panelOpen = false }
    fun showPanel(destination: EditorPanel) {
        editor.finishText()
        panel = destination
        panelOpen = true
    }
    val close = {
        if (panelOpen) dismissPanel()
        else if (editor.editingTextId != null) editor.finishText()
        else if (editor.hasContent) confirmClose = true else onClose()
    }
    val selected = editor.selected
    val activeTool = when {
        panelOpen -> when (panel) {
            is EditorPanel.Text -> 0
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
        onDismiss = close, editorChrome = true, modal = panelOpen,
        overlay = {
            PdfEditorSheetOverlay(visible = panelOpen, onDismiss = dismissPanel) {
                when (val current = panel) {
                    is EditorPanel.Shape -> PdfShapeSheet(initial = current.initial, onDismiss = dismissPanel) { shape ->
                        if (current.initial == null) editor.insertShape(shape) else editor.put(shape)
                        dismissPanel()
                    }
                    is EditorPanel.Link -> PdfLinkSheet(current.initial, onDismiss = dismissPanel) { label, address ->
                        val element = current.initial ?: editor.newText().let { it.copy(style = it.style.copy(color = PdfInk.Blue)) }
                        editor.putText(element.copy(value = label, linkUrl = address))
                        dismissPanel()
                    }
                    EditorPanel.Pages -> PdfPagesSheet(editor, onDismiss = dismissPanel)
                    is EditorPanel.Text -> PdfTextStyleSheet(current.initial, onDismiss = dismissPanel) {
                        editor.putText(it)
                        dismissPanel()
                    }
                    null -> Unit
                }
            }
        }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = DocklySpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PdfHeaderButton(DockSymbol.EditorBack, R.string.pdf_editor_back, mirrorsInRtl = true, onClick = close)
            Text(stringResource(R.string.pdf_tools_create), Modifier.weight(1f),
                fontSize = PdfEditorLayout.headerTitle, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            PdfHeaderButton(DockSymbol.EditorUndo, R.string.pdf_editor_undo, enabled = editor.canUndo,
                mirrorsInRtl = true, onClick = editor::undo)
            PdfHeaderButton(DockSymbol.EditorRedo, R.string.pdf_editor_redo, enabled = editor.canRedo,
                mirrorsInRtl = true, onClick = editor::redo)
            Box {
                PdfHeaderButton(DockSymbol.More, R.string.pdf_editor_options, filled = true) { menuOpen = true }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.pdf_tools_preview)) }, onClick = {
                        menuOpen = false
                        onPreview()
                    })
                    if (selected != null) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.pdf_tools_remove_object)) }, onClick = {
                            menuOpen = false
                            editor.deleteElement(selected.id)
                        })
                    }
                    if (editor.draft.pages.size > 1) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.pdf_tools_remove_page)) }, onClick = {
                            menuOpen = false
                            confirmDeletePage = true
                        })
                    }
                }
            }
        }

        PdfCommandRail(selected = activeTool, slots = 5) {
            EditorTopTool(DockSymbol.EditorText, R.string.pdf_editor_text, Modifier.weight(1f),
                active = activeTool == 0) {
                editor.addTextBlock()
            }
            EditorTopTool(DockSymbol.EditorImage, R.string.pdf_editor_image, Modifier.weight(1f),
                active = activeTool == 1, enabled = editor.canAddImage) {
                onPickImage(null)
            }
            EditorTopTool(DockSymbol.EditorShape, R.string.pdf_editor_shape, Modifier.weight(1f),
                active = activeTool == 2) {
                showPanel(EditorPanel.Shape(null))
            }
            EditorTopTool(DockSymbol.EditorLink, R.string.pdf_editor_link, Modifier.weight(1f),
                active = activeTool == 3) {
                showPanel(EditorPanel.Link((selected as? PdfElement.Text)?.takeIf { it.linkUrl != null }))
            }
            EditorTopTool(DockSymbol.EditorPage, R.string.pdf_editor_page, Modifier.weight(1f),
                active = activeTool == 4) { showPanel(EditorPanel.Pages) }
        }

        PdfEditorPage(
            model,
            Modifier.weight(1f).fillMaxWidth().padding(
                start = PdfEditorLayout.pageSideInset, end = PdfEditorLayout.pageSideInset, top = PdfEditorLayout.pageTopInset
            ),
            showNavigator = selected !is PdfElement.Image || editor.draft.pages.size > 1
        )
        when (selected) {
            is PdfElement.Text -> PdfTextToolbar(
                selected.style, onEdit = {
                    when {
                        selected.linkUrl != null -> showPanel(EditorPanel.Link(selected))
                        editor.editingTextId == selected.id -> editor.finishText()
                        else -> showPanel(EditorPanel.Text(selected))
                    }
                }, onChange = { editor.putText(selected.copy(style = it)) }, typing = editor.editingTextId == selected.id
            )
            is PdfElement.Image -> PdfImageInspector(model, selected, onReplace = { onPickImage(selected.id) })
            is PdfElement.Shape -> PdfInspector {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { editor.select(null) }) { Text(stringResource(R.string.pdf_tools_close_preview)) }
                    TextButton(onClick = { showPanel(EditorPanel.Shape(selected)) }) { Text(stringResource(R.string.pdf_editor_edit_shape)) }
                }
            }
            null -> PdfTextToolbar(
                editor.defaultTextStyle,
                onEdit = editor::addTextBlock,
                onChange = { editor.defaultTextStyle = it }
            )
        }
    }

    if (confirmClose) PdfEditorConfirmation(R.string.pdf_tools_discard_draft, { confirmClose = false }, onClose)
    if (confirmDeletePage) PdfEditorConfirmation(R.string.pdf_tools_remove_page, { confirmDeletePage = false }) {
        editor.deletePage()
        confirmDeletePage = false
    }
}

@Composable
private fun PdfHeaderButton(
    symbol: DockSymbol, label: Int, enabled: Boolean = true, filled: Boolean = false, mirrorsInRtl: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalDocklyColors.current
    val description = stringResource(label)
    val mirror = mirrorsInRtl && LocalLayoutDirection.current == LayoutDirection.Rtl
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(PdfEditorLayout.headerControl)
        .semantics { contentDescription = description }) {
        DockOutline(symbol, Modifier.size(PdfEditorLayout.headerIcon).graphicsLayer { scaleX = if (mirror) -1f else 1f }, filled) {
            if (enabled) colors.textPrimary else colors.textDisabled
        }
    }
}

@Composable
private fun EditorTopTool(
    icon: DockSymbol, label: Int, modifier: Modifier, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit
) {
    EditorControlTile(label, modifier, active, enabled, panel = false, destructive = false, onClick = onClick) { tint ->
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
    onClick: () -> Unit, icon: @Composable (Color) -> Unit
) {
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val background = when {
        destructive && light -> PdfEditorLayout.deleteTileLight
        destructive -> MaterialTheme.colorScheme.errorContainer
        colors.isGlass && !panel -> Color.Transparent
        colors.isGlass -> GlassStyle.pdfControlTint
        active && light -> PdfEditorLayout.activeTileLight
        active -> colors.primaryContainer
        panel && light -> PdfEditorLayout.editorTileLight
        panel -> colors.surfaceVariant
        else -> Color.Transparent
    }
    val foreground = when {
        !enabled -> colors.textDisabled
        colors.isGlass && active -> colors.dockSelectedIcon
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
    val animatedBackground by animateColorAsState(
        background,
        animationSpec = tween(DocklyMotion.dockTintDurationMillis, easing = DocklyMotion.glide),
        label = "Editor tool selection"
    )
    Column(
        modifier.heightIn(min = if (panel) PdfEditorLayout.panelTileHeight else PdfEditorLayout.topToolHeight)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled,
                role = Role.Button, onClick = onClick)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(PdfEditorLayout.panelInnerCorner))
            .drawBehind { drawRect(animatedBackground) }
            .then(if (colors.isGlass && panel) Modifier.border(
                PdfEditorLayout.selectionBorder / 2, GlassStyle.pdfControlBorder,
                RoundedCornerShape(PdfEditorLayout.panelInnerCorner)
            ) else Modifier)
            .padding(horizontal = DocklySpacing.xs, vertical = DocklySpacing.sm),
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
        colors.isGlass -> Modifier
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
    val shape = RoundedCornerShape(topStart = PdfEditorLayout.panelOuterCorner, topEnd = PdfEditorLayout.panelOuterCorner)
    val surface = when {
        colors.isGlass -> Modifier.pdfGlassPanel(shape)
        LocalAppearanceMode.current == AppearanceMode.Light -> Modifier.clip(shape)
            .background(Brush.verticalGradient(listOf(PdfEditorLayout.inspectorLightTop, PdfEditorLayout.inspectorLightBottom)))
            .border(PdfEditorLayout.selectionBorder / 2, PdfEditorLayout.inspectorLightTop, shape)
        else -> Modifier.dialogSurface(colors, shape)
    }
    Column(
        Modifier.fillMaxWidth().then(surface)
            .padding(horizontal = DocklySpacing.md, vertical = DocklySpacing.sm),
        content = content
    )
}

@Composable
internal fun PdfEditorPageCounter(index: Int, count: Int, onPage: (Int) -> Unit) {
    val colors = LocalDocklyColors.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        Modifier.widthIn(max = PdfEditorLayout.navigatorWidth).fillMaxWidth().height(PdfEditorLayout.navigatorHeight),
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

@Composable
internal fun PdfPageNavigator(index: Int, count: Int, onPage: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = DocklySpacing.lg),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = { onPage(index - 1) }, enabled = index > 0) { Text(stringResource(R.string.pdf_tools_previous_page)) }
        Text(stringResource(R.string.pdf_tools_page_count, index + 1, count), style = MaterialTheme.typography.labelLarge)
        TextButton(onClick = { onPage(index + 1) }, enabled = index + 1 < count) { Text(stringResource(R.string.pdf_tools_next_page)) }
    }
}
