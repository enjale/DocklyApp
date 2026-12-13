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
import com.enjale.docly.ui.design.GlassStyle
import com.enjale.docly.ui.design.LocalAppearanceMode
import com.enjale.docly.ui.design.LocalDocklyColors
import com.enjale.docly.ui.design.PdfEditorLayout

@Composable
internal fun PdfTextToolbar(
    style: PdfTextStyle, onEdit: () -> Unit, onChange: (PdfTextStyle) -> Unit, typing: Boolean = false
) {
    val colors = LocalDocklyColors.current
    var fontMenu by remember { mutableStateOf(false) }
    var colorOpen by remember { mutableStateOf(false) }
    fun change(newStyle: PdfTextStyle) = onChange(newStyle)
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val controlBackground = if (light) PdfEditorLayout.inspectorLightBottom else if (colors.isGlass) GlassStyle.pdfControlTint else colors.surfaceVariant
    val controlBorder = if (light) PdfEditorLayout.controlBorderLight else if (colors.isGlass) GlassStyle.pdfControlBorder else colors.border
    val pill = RoundedCornerShape(PdfEditorLayout.panelInnerCorner)
    val pillModifier = Modifier.heightIn(min = PdfEditorLayout.panelControlHeight)
        .clip(pill).background(controlBackground).border(PdfEditorLayout.selectionBorder / 2, controlBorder, pill)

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
            IconButton(onClick = onEdit) {
                Icon(if (typing) Icons.Outlined.Check else Icons.Outlined.Edit,
                    stringResource(if (typing) R.string.pdf_editor_done_typing else R.string.pdf_tools_edit_text),
                    Modifier.size(PdfEditorLayout.toolIcon))
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            FormatButton(Icons.Outlined.FormatBold, R.string.pdf_tools_bold, style.bold) { change(style.copy(bold = it)) }
            FormatButton(Icons.Outlined.FormatItalic, R.string.pdf_tools_italic, style.italic) { change(style.copy(italic = it)) }
            FormatButton(Icons.Outlined.FormatUnderlined, R.string.pdf_editor_underline, style.underline) { change(style.copy(underline = it)) }
            FormatButton(Icons.Outlined.FormatStrikethrough, R.string.pdf_editor_strike, style.strike) { change(style.copy(strike = it)) }
            IconButton(onClick = { colorOpen = true }) {
                val label = stringResource(R.string.pdf_tools_color)
                Box(
                    Modifier.size(PdfEditorLayout.toolIcon)
                        .background(Color(style.customColor ?: style.color.argb), CircleShape)
                        .border(PdfEditorLayout.selectionBorder / 2, colors.textSecondary, CircleShape)
                        .semantics { contentDescription = label }
                )
            }
            IconButton(onClick = { colorOpen = true }) {
                val label = stringResource(R.string.pdf_editor_hex)
                Box(
                    Modifier.size(PdfEditorLayout.toolIcon).clip(CircleShape).background(Brush.sweepGradient(
                        PdfEditorLayout.colorSweep
                    )).semantics { contentDescription = label }
                )
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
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
    if (colorOpen) {
        PdfColorDialog(onDismiss = { colorOpen = false }, allowCustom = true) { ink, custom ->
            change(style.copy(color = ink, customColor = custom))
            colorOpen = false
        }
    }
}

@Composable
private fun FormatButton(icon: ImageVector, label: Int, selected: Boolean, onToggle: (Boolean) -> Unit) {
    val colors = LocalDocklyColors.current
    IconToggleButton(
        checked = selected, onCheckedChange = onToggle,
        colors = IconButtonDefaults.iconToggleButtonColors(
            checkedContainerColor = if (colors.isGlass) colors.dockSelected else colors.primaryContainer,
            checkedContentColor = colors.dockSelectedIcon
        )
    ) { Icon(icon, stringResource(label), Modifier.size(PdfEditorLayout.toolIcon)) }
}

@Composable
internal fun PdfColorDialog(
    onDismiss: () -> Unit,
    allowCustom: Boolean = false,
    onColor: (PdfInk, Int?) -> Unit
) {
    var hex by remember { mutableStateOf("") }
    val custom = hex.removePrefix("#").takeIf { it.length == 6 }?.toIntOrNull(16)?.or(0xFF000000.toInt())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pdf_editor_color)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
                for (row in PdfInk.entries.chunked(3)) {
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        row.forEach { ink ->
                            TextButton(onClick = { onColor(ink, null) }) {
                                Box(Modifier.size(PdfEditorLayout.handle).background(Color(ink.argb), CircleShape))
                                Spacer(Modifier.width(DocklySpacing.xs))
                                Text(stringResource(ink.label), maxLines = 1)
                            }
                        }
                    }
                }
                if (allowCustom) {
                    OutlinedTextField(
                        value = hex,
                        onValueChange = { hex = it.take(7) },
                        singleLine = true,
                        label = { Text(stringResource(R.string.pdf_editor_hex)) }
                    )
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
        confirmButton = {
            if (allowCustom) TextButton(enabled = custom != null, onClick = {
                custom?.let { onColor(PdfInk.Black, it) }
            }) { Text(stringResource(R.string.pdf_tools_apply)) }
        }
    )
}

