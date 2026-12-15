package com.enjale.docly.ui.pdf

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.enjale.docly.R
import com.enjale.docly.ui.design.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val LocalSheetDrag = compositionLocalOf<Modifier> { Modifier }

@Stable
internal class PdfEditorSheetState {
    var isOpen by mutableStateOf(false)
        private set
    var isMounted by mutableStateOf(false)
        private set

    fun show() {
        isMounted = true
        isOpen = true
    }

    fun dismiss() {
        isOpen = false
    }

    fun finishDismissal() {
        if (!isOpen) isMounted = false
    }
}

@Composable
internal fun PdfEditorSheetOverlay(
    state: PdfEditorSheetState,
    onDismiss: () -> Unit = state::dismiss,
    floating: Boolean = false,
    bottomClearance: Dp = 0.dp,
    backgrounded: Boolean = false,
    sidePanel: Boolean = false,
    content: @Composable () -> Unit
) {
    if (!state.isMounted) return

    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val glass = LocalDocklyColors.current.isGlass
    val dockMotion = glass || floating
    val visible = state.isOpen
    val enterMillis = if (floating) DocklyMotion.floatingSheetMillis else if (glass) DocklyMotion.dockPressMillis else DocklyMotion.editorSheetEnterMillis
    val exitMillis = if (floating) DocklyMotion.floatingSheetMillis else if (glass) DocklyMotion.dockPressMillis else DocklyMotion.editorSheetExitMillis
    val settleMillis = if (floating) DocklyMotion.floatingSheetMillis else if (glass) DocklyMotion.dockPressMillis else DocklyMotion.editorSheetSettleMillis
    val scrim = when {
        glass -> GlassStyle.pdfSheetScrim
        light -> PdfEditorLayout.editorSheetScrim
        else -> MaterialTheme.colorScheme.scrim.copy(alpha = 0.38f)
    }
    val sheetInset = if (glass || floating || sidePanel) Modifier.padding(
        start = PdfEditorLayout.glassPanelInset,
        end = PdfEditorLayout.glassPanelInset,
        bottom = DocklySpacing.sm + bottomClearance
    ) else Modifier
    val dismissLabel = stringResource(android.R.string.cancel)
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val distance = with(density) { PdfEditorLayout.sheetDragDismissDistance.toPx() }
    val velocity = with(density) { PdfEditorLayout.sheetDragDismissVelocity.toPx() }
    val glassShape = remember { RoundedCornerShape(PdfEditorLayout.glassPanelCorner) }
    val progress = remember { Animatable(0f) }
    var measured by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(visible, measured) {
        if (visible) {
            if (dockMotion && !measured) return@LaunchedEffect
            // The full slide waits a frame after layout; the short picker transition can start immediately.
            if (glass && !floating && progress.value == 0f) withFrameNanos { }
            progress.animateTo(1f, tween(enterMillis, easing = DocklyMotion.glide))
        } else {
            settleJob?.cancel()
            focus.clearFocus(force = true)
            keyboard?.hide()
            if (progress.value > 0f) progress.animateTo(0f, tween(exitMillis, easing = DocklyMotion.glide))
            state.finishDismissal()
        }
    }
    val drag = rememberDraggableState { delta -> dragOffset = (dragOffset + delta).coerceAtLeast(0f) }
    val handle = Modifier.draggable(
        state = drag,
        orientation = Orientation.Vertical,
        enabled = visible,
        onDragStarted = { settleJob?.cancel() },
        onDragStopped = { fling ->
            if (!state.isOpen) return@draggable
            if (dragOffset >= distance || (dragOffset > 0f && fling >= velocity)) {
                onDismiss()
            } else {
                settleJob = scope.launch {
                    animate(dragOffset, 0f, animationSpec = tween(settleMillis, easing = DocklyMotion.glide)) {
                        value, _ -> dragOffset = value
                    }
                }
            }
        }
    )
    val accessibility = if (backgrounded) Modifier.clearAndSetSemantics {} else Modifier
    Box(Modifier.fillMaxSize().clipToBounds().then(accessibility)) {
        val shade = if (dockMotion) Modifier.graphicsLayer {
            alpha = progress.value.coerceIn(0f, 1f)
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }.background(scrim) else Modifier.drawBehind {
            drawRect(scrim.copy(alpha = scrim.alpha * progress.value.coerceIn(0f, 1f)))
        }
        Box(Modifier.matchParentSize().then(shade)
            .clickable(interactionSource = null, indication = null, onClickLabel = dismissLabel, onClick = onDismiss))
        Box(
            Modifier.align(if (sidePanel) Alignment.BottomEnd else Alignment.BottomCenter).then(sheetInset)
                .widthIn(max = if (sidePanel) DocklyWideLayout.editorSheetWidth else PdfEditorLayout.sheetMaxWidth)
                .fillMaxWidth().imePadding()
                .then(if (dockMotion) Modifier.onSizeChanged { if (it.height > 0) measured = true } else Modifier)
                .graphicsLayer {
                    var hiddenY = size.height
                    if (glass) {
                        shape = glassShape
                        clip = true
                        shadowElevation = GlassStyle.pdfSheetShadowElevation.toPx()
                        ambientShadowColor = GlassStyle.pdfShadow
                        spotShadowColor = GlassStyle.pdfShadow
                    }
                    val fraction = progress.value
                    if (floating) {
                        // A short lift keeps the picker close to its final position during the fade.
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                        alpha = fraction
                        translationY = PdfEditorLayout.floatingSheetTravel.toPx() * (1f - fraction) + dragOffset
                    } else {
                        if (glass) hiddenY += DocklySpacing.sm.toPx() + shadowElevation
                        translationY = hiddenY * (1f - fraction) + dragOffset * fraction
                    }
                }
                .pointerInput(Unit) { detectTapGestures(onTap = {}) }
        ) {
            CompositionLocalProvider(LocalSheetDrag provides handle, content = content)
        }
        if (!visible) {
            Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures(onTap = {}) })
        }
    }
}

@Composable
internal fun PdfEditorSheet(
    @StringRes title: Int,
    @StringRes description: Int,
    icon: ImageVector,
    onDismiss: () -> Unit,
    @StringRes action: Int? = null,
    actionEnabled: Boolean = true,
    heightFraction: Float = PdfEditorLayout.sheetHeightFraction,
    floating: Boolean = false,
    @StringRes closeLabel: Int? = null,
    onAction: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val colors = LocalDocklyColors.current
    val wide = LocalDocklyWideLayout.current
    val shape = if (colors.isGlass || floating || wide) RoundedCornerShape(PdfEditorLayout.glassPanelCorner)
        else RoundedCornerShape(topStart = PdfEditorLayout.panelOuterCorner, topEnd = PdfEditorLayout.panelOuterCorner)
    val titleText = stringResource(title)
    val sheetHeight = minOf(PdfEditorLayout.sheetMaxHeight,
        LocalConfiguration.current.screenHeightDp.dp * (if (wide) maxOf(heightFraction, DocklyWideLayout.sheetHeightFraction) else heightFraction))
    val pane = Modifier.fillMaxWidth().semantics { paneTitle = titleText }
    val body: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier.fillMaxWidth().then(if (colors.isGlass || floating) Modifier.heightIn(max = sheetHeight) else Modifier.height(sheetHeight))
                .then(when {
                    light -> Modifier.background(Brush.verticalGradient(listOf(
                        PdfEditorLayout.inspectorLightTop, PdfEditorLayout.inspectorLightBottom
                    )))
                    else -> Modifier
                })
        ) {
            Box(
                Modifier.fillMaxWidth().then(LocalSheetDrag.current).padding(vertical = DocklySpacing.sm),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(PdfEditorLayout.sheetHandleWidth, PdfEditorLayout.sheetHandleHeight)
                    .background(if (colors.isGlass) GlassStyle.rimLight else if (light) PdfEditorLayout.sheetHandle else colors.textDisabled,
                        RoundedCornerShape(DocklyShapes.small)))
            }
            Column(
                Modifier.weight(1f, fill = !colors.isGlass && !floating).verticalScroll(rememberScrollState())
                    .padding(start = DocklySpacing.lg, end = DocklySpacing.lg, top = DocklySpacing.md, bottom = DocklySpacing.lg),
                verticalArrangement = Arrangement.spacedBy(DocklySpacing.default)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
                        Text(titleText, fontSize = PdfEditorLayout.sheetHeading, fontWeight = FontWeight.Bold)
                        Text(stringResource(description), color = colors.textSecondary,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    if (closeLabel != null) {
                        IconButton(onClick = onDismiss,
                            modifier = if (colors.isGlass) Modifier.pdfGlassControl(CircleShape) else Modifier) {
                            Icon(Icons.Outlined.Close, stringResource(closeLabel))
                        }
                    } else Box(
                        Modifier.size(PdfEditorLayout.sheetBadgeSize)
                            .then(if (light) Modifier.clip(RoundedCornerShape(DocklyShapes.document)).background(Brush.linearGradient(listOf(
                                PdfEditorLayout.sheetBadgeStart, PdfEditorLayout.sheetBadgeEnd
                            ))) else if (colors.isGlass) Modifier.pdfGlassControl(CircleShape, selected = true)
                            else Modifier.background(colors.primaryContainer, RoundedCornerShape(DocklyShapes.document))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, Modifier.size(PdfEditorLayout.sheetBadgeSize / 2),
                            tint = if (light) PdfEditorLayout.sheetAccentInk else colors.dockSelectedIcon)
                    }
                }
                content()
            }
            if (action != null) {
                Row(
                    Modifier.fillMaxWidth().padding(start = DocklySpacing.lg, end = DocklySpacing.lg, bottom = DocklySpacing.default),
                    horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)
                ) {
                    val buttonShape = if (colors.isGlass) CircleShape else RoundedCornerShape(DocklyShapes.document)
                    val applySurface = if (colors.isGlass) {
                        val tint = if (floating && actionEnabled) Modifier.background(GlassStyle.pdfPrimaryTint, buttonShape)
                            else Modifier
                        tint.pdfGlassControl(buttonShape, selected = actionEnabled)
                    } else Modifier
                    Button(
                        onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = PdfEditorLayout.headerControl)
                            .then(if (colors.isGlass) Modifier.pdfGlassControl(buttonShape) else Modifier),
                        shape = buttonShape, colors = ButtonDefaults.buttonColors(
                            containerColor = if (colors.isGlass) Color.Transparent else if (light) PdfEditorLayout.editorTileLight else colors.surfaceVariant,
                            contentColor = if (light) PdfEditorLayout.sheetAccentInk else colors.textPrimary
                        )
                    ) { Text(stringResource(android.R.string.cancel)) }
                    Button(
                        onClick = onAction, enabled = actionEnabled,
                        modifier = Modifier.weight(1f).heightIn(min = PdfEditorLayout.headerControl)
                            .then(applySurface),
                        shape = buttonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (colors.isGlass) Color.Transparent else if (light) PdfEditorLayout.sheetPrimary else colors.primary,
                            contentColor = if (colors.isGlass) colors.dockSelectedIcon else if (light) PdfEditorLayout.sheetPrimaryInk else colors.background
                        )
                    ) {
                        Icon(Icons.Outlined.Check, null, Modifier.size(PdfEditorLayout.toolIcon))
                        Spacer(Modifier.width(DocklySpacing.xs))
                        Text(stringResource(action))
                    }
                }
            }
        }
    }
    if (colors.isGlass) {
        CompositionLocalProvider(LocalContentColor provides colors.textPrimary) {
            body(pane.pdfGlassSheetPaint(shape))
        }
    } else {
        Surface(
            modifier = pane, shape = shape,
            color = if (light) PdfEditorLayout.inspectorLightBottom else colors.surfaceSecondary,
            contentColor = colors.textPrimary
        ) { body(Modifier) }
    }
}

@Composable
internal fun pdfSheetFieldColors(): TextFieldColors {
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val colors = LocalDocklyColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = if (light) PdfEditorLayout.sheetPrimary else colors.primary,
        unfocusedBorderColor = if (light) PdfEditorLayout.controlBorderLight else if (colors.isGlass) GlassStyle.pdfControlBorder else colors.border,
        focusedContainerColor = if (light) PdfEditorLayout.inspectorLightTop else if (colors.isGlass) GlassStyle.pdfControlTint else colors.surfaceVariant,
        unfocusedContainerColor = if (light) PdfEditorLayout.inspectorLightTop else if (colors.isGlass) GlassStyle.pdfControlTint else colors.surfaceVariant,
        disabledContainerColor = Color.Transparent
    )
}
