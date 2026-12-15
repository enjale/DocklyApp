package com.enjale.docly.ui.pdf

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.*
import com.enjale.docly.ui.design.DocklySpacing
import com.enjale.docly.ui.design.AppearanceMode
import com.enjale.docly.ui.design.pdfGlassControl
import com.enjale.docly.ui.design.LocalAppearanceMode
import com.enjale.docly.ui.design.LocalDocklyWideLayout
import com.enjale.docly.ui.design.LocalDocklyColors
import com.enjale.docly.ui.design.PdfEditorLayout

@Composable
internal fun PdfTextToolbar(
    style: PdfTextStyle,
    onOpenColor: () -> Unit,
    onChange: (PdfTextStyle) -> Unit,
    onFinishTyping: (() -> Unit)? = null,
    objectActions: (@Composable () -> Unit)? = null
) {
    val colors = LocalDocklyColors.current
    val wide = LocalDocklyWideLayout.current
    var fontMenu by remember { mutableStateOf(false) }
    fun change(newStyle: PdfTextStyle) = onChange(newStyle)
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val controlBackground = if (light) PdfEditorLayout.inspectorLightBottom else colors.surfaceVariant
    val controlBorder = if (light) PdfEditorLayout.controlBorderLight else colors.border
    val pill = RoundedCornerShape(PdfEditorLayout.panelInnerCorner)
    val pillSurface = if (colors.isGlass) Modifier.pdfGlassControl(CircleShape)
        else Modifier.clip(pill).background(controlBackground).border(PdfEditorLayout.selectionBorder / 2, controlBorder, pill)
    val pillModifier = Modifier.heightIn(min = PdfEditorLayout.panelControlHeight).then(pillSurface)
    val objectControl: @Composable () -> Unit = {
        if (onFinishTyping != null) {
            IconButton(onClick = onFinishTyping,
                modifier = if (colors.isGlass) Modifier.pdfGlassControl(CircleShape, selected = true) else Modifier) {
                Icon(Icons.Outlined.Check, stringResource(R.string.pdf_editor_done_typing), Modifier.size(PdfEditorLayout.toolIcon))
            }
        } else {
            objectActions?.invoke()
        }
    }

    PdfInspector {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
            Box(Modifier.weight(1f)) {
                TextButton(onClick = { fontMenu = true }, modifier = Modifier.fillMaxWidth().then(pillModifier),
                    contentPadding = PaddingValues(horizontal = DocklySpacing.md)) {
                    Text(stringResource(style.font.label), Modifier.weight(1f), color = colors.textPrimary, maxLines = 1)
                    Icon(Icons.Outlined.KeyboardArrowDown, null, Modifier.size(PdfEditorLayout.toolIcon), tint = colors.textPrimary)
                }
                DropdownMenu(fontMenu, { fontMenu = false }) {
                    PdfFont.entries.forEach { font ->
                        DropdownMenuItem(text = { Text(stringResource(font.label)) }, onClick = {
                            change(style.copy(font = font))
                            fontMenu = false
                        })
                    }
                }
            }
            Row(pillModifier, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { change(style.copy(size = style.size - 1)) }, enabled = style.size > 8) {
                    Icon(Icons.Outlined.Remove, stringResource(R.string.pdf_editor_smaller))
                }
                Text(style.size.toString())
                IconButton(onClick = { change(style.copy(size = style.size + 1)) }, enabled = style.size < 72) {
                    Icon(Icons.Outlined.Add, stringResource(R.string.pdf_editor_larger))
                }
            }
            if (!wide) objectControl()
        }
        PdfFormatRow(wide, Arrangement.SpaceBetween) {
            FormatButton(Icons.Outlined.FormatBold, R.string.pdf_tools_bold, style.bold) { change(style.copy(bold = it)) }
            FormatButton(Icons.Outlined.FormatItalic, R.string.pdf_tools_italic, style.italic) { change(style.copy(italic = it)) }
            FormatButton(Icons.Outlined.FormatUnderlined, R.string.pdf_editor_underline, style.underline) { change(style.copy(underline = it)) }
            FormatButton(Icons.Outlined.FormatStrikethrough, R.string.pdf_editor_strike, style.strike) { change(style.copy(strike = it)) }
            Box(Modifier.size(PdfEditorLayout.headerControl), contentAlignment = Alignment.Center) {
                val argb = style.customColor ?: style.color.argb
                val label = stringResource(R.string.pdf_editor_current_color, "#${pdfHexDigits(argb)}")
                Box(
                    Modifier.size(PdfEditorLayout.toolIcon)
                        .background(Color(argb), CircleShape)
                        .border(PdfEditorLayout.selectionBorder / 2, colors.textSecondary, CircleShape)
                        .semantics { contentDescription = label }
                )
            }
            PdfColorWheelButton(onOpenColor)
            if (wide) objectControl()
        }
        PdfFormatRow(wide, Arrangement.spacedBy(DocklySpacing.sm)) {
            val options = listOf(
                Triple(PdfAlignment.Left, Icons.AutoMirrored.Outlined.FormatAlignLeft, R.string.pdf_editor_align_left),
                Triple(PdfAlignment.Center, Icons.Outlined.FormatAlignCenter, R.string.pdf_editor_align_center),
                Triple(PdfAlignment.Right, Icons.AutoMirrored.Outlined.FormatAlignRight, R.string.pdf_editor_align_right),
                Triple(PdfAlignment.Justified, Icons.Outlined.FormatAlignJustify, R.string.pdf_editor_align_justify)
            )
            Row(pillModifier) {
                for ((alignment, icon, label) in options) {
                    FormatButton(icon, label, style.alignment == alignment) { change(style.copy(alignment = alignment)) }
                }
            }
            Row(pillModifier) {
                FormatButton(Icons.AutoMirrored.Outlined.FormatListBulleted, R.string.pdf_editor_bullets, style.list == PdfList.Bulleted) {
                    change(style.copy(list = if (it) PdfList.Bulleted else PdfList.None))
                }
                FormatButton(Icons.Outlined.FormatListNumbered, R.string.pdf_editor_numbers, style.list == PdfList.Numbered) {
                    change(style.copy(list = if (it) PdfList.Numbered else PdfList.None))
                }
            }
        }
    }
}

@Composable
private fun PdfFormatRow(wide: Boolean, arrangement: Arrangement.Horizontal, content: @Composable () -> Unit) {
    if (wide) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = arrangement, itemVerticalAlignment = Alignment.CenterVertically) {
            content()
        }
    } else {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = arrangement) { content() }
    }
}

@Composable
internal fun PdfTextObjectMenu(isLink: Boolean, onEdit: () -> Unit, onRemove: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Outlined.MoreHoriz, stringResource(R.string.pdf_editor_text_options),
                Modifier.size(PdfEditorLayout.toolIcon))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            val editLabel = if (isLink) R.string.pdf_editor_edit_link else R.string.pdf_tools_edit_text
            DropdownMenuItem(text = { Text(stringResource(editLabel)) }, onClick = {
                expanded = false
                onEdit()
            })
            DropdownMenuItem(text = { Text(stringResource(R.string.pdf_tools_remove_object)) }, onClick = {
                expanded = false
                onRemove()
            })
        }
    }
}

@Composable
internal fun PdfColorWheelButton(onClick: () -> Unit) {
    val label = stringResource(R.string.pdf_editor_open_color_picker)
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = label }) {
        Box(Modifier.size(PdfEditorLayout.toolIcon).clip(CircleShape)
            .background(Brush.sweepGradient(PdfEditorLayout.colorSweep)))
    }
}

@Composable
private fun FormatButton(icon: ImageVector, label: Int, selected: Boolean, onToggle: (Boolean) -> Unit) {
    val colors = LocalDocklyColors.current
    IconToggleButton(
        checked = selected, onCheckedChange = onToggle,
        modifier = if (colors.isGlass && selected) Modifier.pdfGlassControl(CircleShape, selected = true) else Modifier,
        colors = IconButtonDefaults.iconToggleButtonColors(
            checkedContainerColor = if (colors.isGlass) Color.Transparent else colors.primaryContainer,
            checkedContentColor = colors.dockSelectedIcon
        )
    ) { Icon(icon, stringResource(label), Modifier.size(PdfEditorLayout.toolIcon)) }
}

