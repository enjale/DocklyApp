package com.enjale.docly.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.abs
import kotlin.math.roundToInt

private val destinations = listOf(
    "Home" to DockSymbol.Home,
    "Files" to DockSymbol.Files,
    "Favorites" to DockSymbol.Favorites,
    "PDF Tools" to DockSymbol.Tools,
    "Settings" to DockSymbol.Settings
)

private val glide = CubicBezierEasing(0.32f, 0.06f, 0.32f, 1f)

@Composable
fun DocklyNavigationDock(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val position = remember { Animatable(selected.toFloat()) }
    var draggedSlot by remember { mutableStateOf<Float?>(null) }
    var dockWidth by remember { mutableIntStateOf(0) }
    val isDragging by remember { derivedStateOf { draggedSlot != null } }
    val isSettled by remember(selected) {
        derivedStateOf { !isDragging && !position.isRunning && abs(position.value - selected) < 0.003f }
    }
    val dragLift by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = tween(DocklyMotion.dockPressMillis),
        label = "Glass dock lift"
    )

    LaunchedEffect(selected, isDragging) {
        if (!isDragging) {
            val distance = abs(selected - position.value)
            if (distance > 0f) {
                position.animateTo(selected.toFloat(), tween(DocklyMotion.dockSlideMillis(distance), easing = glide))
            }
        }
    }
    val glassDrag = rememberDraggableState { pixels ->
        val slotWidth = dockWidth.toFloat() / destinations.size
        val slot = draggedSlot
        if (slot != null && slotWidth > 0f) {
            draggedSlot = (slot + pixels * direction / slotWidth).coerceIn(0f, destinations.lastIndex.toFloat())
        }
    }
    val touch = if (colors.isGlass) {
        Modifier
            .onSizeChanged { dockWidth = it.width }
            .draggable(
                state = glassDrag,
                orientation = Orientation.Horizontal,
                onDragStarted = {
                    draggedSlot = position.value
                    position.stop()
                },
                onDragStopped = {
                    val slot = draggedSlot ?: position.value
                    position.snapTo(slot)
                    draggedSlot = null
                    onSelect(slot.roundToInt())
                }
            )
    } else {
        Modifier
    }
    val dockBackdrop = if (colors.isGlass && LocalGlassBackdrop.current?.refracts == true) {
        rememberLayerBackdrop()
    } else {
        null
    }
    val dockSurface = if (colors.isGlass) {
        Modifier.opticalSurface(
            CircleShape,
            colors.dockBackground,
            polished = true,
            exportedBackdrop = dockBackdrop
        )
    } else {
        val shadow = if (light) Modifier.lightShadow(colors.shadow, floating = true)
        else Modifier.shadow(3.dp, CircleShape)
        shadow.clip(CircleShape)
            .background(colors.dockBackground)
            .border(0.5.dp, colors.border, CircleShape)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DocklyDimensions.dockMargin)
            .height(DocklyDimensions.dockHeight)
            .then(dockSurface)
            .padding(horizontal = 5.dp, vertical = 8.dp)
            .then(touch),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .fillMaxWidth(1f / destinations.size)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = size.width * direction * (draggedSlot ?: position.value)
                    // Widen only in motion. No extra animation or bounce on arrival.
                    val stretch = (abs(position.velocity) / 5f).coerceAtMost(1f)
                    val restWidth = if (colors.isGlass) 0.90f else 1f
                    scaleX = restWidth + DocklyMotion.dockStretch * stretch + 0.10f * dragLift
                    scaleY = 1f - 0.045f * stretch + 0.06f * dragLift
                }
                .then(
                    if (colors.isGlass) {
                        Modifier.glassSelection(if (isSettled) dockBackdrop else null)
                    } else {
                        Modifier.background(colors.dockSelected, CircleShape)
                    }
                )
        )

        Row(Modifier.fillMaxSize().selectableGroup()) {
            destinations.forEachIndexed { index, (label, symbol) ->
                DockTab(label, symbol, index == selected, { onSelect(index) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DockTab(
    label: String,
    symbol: DockSymbol,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val colors = LocalDocklyColors.current
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (pressed) DocklyMotion.dockPressScale else 1f,
        tween(DocklyMotion.dockPressMillis),
        label = "Dock press"
    )
    val emphasis by animateFloatAsState(
        if (selected) 1f else 0f,
        tween(DocklyMotion.dockTintDurationMillis, easing = glide),
        label = "Dock emphasis"
    )
    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = interactions,
                indication = null,
                onClick = onClick
            )
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        // Read animated values only during drawing, including the label color.
        DockOutline(symbol, Modifier.size(23.dp).graphicsLayer {
            translationY = -1.dp.toPx() * emphasis
            scaleX = 1f + 0.055f * emphasis
            scaleY = scaleX
        }) { lerp(colors.iconSecondary, colors.dockSelectedIcon, emphasis) }
        BasicText(
            text = label,
            color = { lerp(colors.textSecondary, colors.dockSelectedIcon, emphasis) },
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp
            ),
            maxLines = 1
        )
    }
}
