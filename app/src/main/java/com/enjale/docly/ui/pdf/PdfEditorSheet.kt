package com.enjale.docly.ui.pdf

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enjale.docly.R
import com.enjale.docly.ui.design.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val LocalSheetDrag = compositionLocalOf<Modifier> { Modifier }

@Composable
internal fun PdfEditorSheetOverlay(visible: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val scrim = if (light) PdfEditorLayout.editorSheetScrim else MaterialTheme.colorScheme.scrim.copy(alpha = 0.38f)
    val dismissLabel = stringResource(android.R.string.cancel)
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val distance = with(density) { PdfEditorLayout.sheetDragDismissDistance.toPx() }
    val velocity = with(density) { PdfEditorLayout.sheetDragDismissVelocity.toPx() }
    AnimatedVisibility(visible = visible, enter = EnterTransition.None, exit = ExitTransition.None) {
        LaunchedEffect(visible) {
            if (!visible) {
                focus.clearFocus(force = true)
                keyboard?.hide()
            }
        }
        val progress by transition.animateFloat(
            transitionSpec = {
                tween(
                    if (targetState == EnterExitState.Visible) DocklyMotion.editorSheetEnterMillis
                    else DocklyMotion.editorSheetExitMillis,
                    easing = DocklyMotion.glide
                )
            },
            label = "Editor sheet glide"
        ) { if (it == EnterExitState.Visible) 1f else 0f }
        var dragOffset by remember { mutableFloatStateOf(0f) }
        var settleJob by remember { mutableStateOf<Job?>(null) }
        val scope = rememberCoroutineScope()
        val drag = rememberDraggableState { delta -> dragOffset = (dragOffset + delta).coerceAtLeast(0f) }
        val handle = Modifier.draggable(
            state = drag,
            orientation = Orientation.Vertical,
            enabled = visible,
            onDragStarted = { settleJob?.cancel() },
            onDragStopped = { fling ->
                if (dragOffset >= distance || (dragOffset > 0f && fling >= velocity)) {
                    onDismiss()
                } else {
                    settleJob = scope.launch {
                        animate(dragOffset, 0f, animationSpec = tween(DocklyMotion.editorSheetSettleMillis, easing = DocklyMotion.glide)) {
                            value, _ -> dragOffset = value
                        }
                    }
                }
            }
        )
        Box(Modifier.fillMaxSize().clipToBounds()) {
            Box(Modifier.matchParentSize()
                .drawBehind { drawRect(scrim.copy(alpha = scrim.alpha * progress.coerceIn(0f, 1f))) }
                .clickable(interactionSource = null, indication = null, onClickLabel = dismissLabel, onClick = onDismiss))
            Box(
                Modifier.align(Alignment.BottomCenter).widthIn(max = PdfEditorLayout.sheetMaxWidth).fillMaxWidth().imePadding()
                    .graphicsLayer {
                        translationY = size.height * (1f - progress) + dragOffset * progress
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
    onAction: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val colors = LocalDocklyColors.current
    val shape = RoundedCornerShape(topStart = PdfEditorLayout.panelOuterCorner, topEnd = PdfEditorLayout.panelOuterCorner)
    val titleText = stringResource(title)
    val sheetHeight = minOf(PdfEditorLayout.sheetMaxHeight,
        LocalConfiguration.current.screenHeightDp.dp * heightFraction)
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { paneTitle = titleText },
        shape = shape, color = when {
            colors.isGlass -> Color.Transparent
            light -> PdfEditorLayout.inspectorLightBottom
            else -> colors.surfaceSecondary
        },
        contentColor = colors.textPrimary
    ) {
        Column(
            Modifier.fillMaxWidth().height(sheetHeight)
                .then(when {
                    colors.isGlass -> Modifier.pdfGlassPanel(shape)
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
                Modifier.weight(1f).verticalScroll(rememberScrollState())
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
                    Box(
                        Modifier.size(PdfEditorLayout.sheetBadgeSize).clip(RoundedCornerShape(DocklyShapes.document))
                            .then(if (light) Modifier.background(Brush.linearGradient(listOf(
                                PdfEditorLayout.sheetBadgeStart, PdfEditorLayout.sheetBadgeEnd
                            ))) else if (colors.isGlass) Modifier.glassCard(RoundedCornerShape(DocklyShapes.document))
                            else Modifier.background(colors.primaryContainer)),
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
                    val buttonShape = RoundedCornerShape(DocklyShapes.document)
                    Button(
                        onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = PdfEditorLayout.headerControl),
                        shape = buttonShape, colors = ButtonDefaults.buttonColors(
                            containerColor = if (light) PdfEditorLayout.editorTileLight else if (colors.isGlass) GlassStyle.pdfControlTint else colors.surfaceVariant,
                            contentColor = if (light) PdfEditorLayout.sheetAccentInk else colors.textPrimary
                        )
                    ) { Text(stringResource(android.R.string.cancel)) }
                    Button(
                        onClick = onAction, enabled = actionEnabled,
                        modifier = Modifier.weight(1f).heightIn(min = PdfEditorLayout.headerControl)
                            .then(if (colors.isGlass && actionEnabled) Modifier.glassSelection(null) else Modifier),
                        shape = if (colors.isGlass) androidx.compose.foundation.shape.CircleShape else buttonShape,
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
