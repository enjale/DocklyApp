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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.*
import com.enjale.docly.ui.design.*

@Composable
internal fun PdfTextStyleSheet(
    element: PdfElement.Text,
    onDismiss: () -> Unit,
    onOpenColor: (PdfElement.Text) -> Unit,
    onApply: (PdfElement.Text) -> Unit
) {
    var draft by remember(element.id) { mutableStateOf(element) }
    var fontMenu by remember { mutableStateOf(false) }
    val style = draft.style
    val color = style.customColor ?: style.color.argb
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val corner = RoundedCornerShape(PdfEditorLayout.panelInnerCorner)
    val fieldColors = pdfSheetFieldColors()
    fun change(value: PdfTextStyle) { draft = draft.copy(style = value) }
    PdfEditorSheet(
        R.string.pdf_tools_edit_text, R.string.pdf_editor_text_sheet_detail, Icons.Outlined.TextFields,
        onDismiss, action = R.string.pdf_tools_apply, heightFraction = PdfEditorLayout.textSheetHeightFraction,
        onAction = { onApply(draft) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
            OutlinedTextField(
                draft.value, { draft = draft.copy(value = it.take(MAX_BLOCK_TEXT)) }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.pdf_tools_document_text)) }, maxLines = 4,
                shape = corner, colors = fieldColors
            )
            Text(stringResource(R.string.pdf_tools_font), style = MaterialTheme.typography.titleSmall)
            Box {
                OutlinedButton(
                    onClick = { fontMenu = true }, modifier = Modifier.fillMaxWidth(), shape = corner,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary)
                ) {
                    Text(stringResource(style.font.label), Modifier.weight(1f))
                    Icon(Icons.Outlined.KeyboardArrowDown, null)
                }
                DropdownMenu(expanded = fontMenu, onDismissRequest = { fontMenu = false }) {
                    PdfFont.entries.forEach { font ->
                        DropdownMenuItem(text = { Text(stringResource(font.label)) }, onClick = {
                            change(style.copy(font = font))
                            fontMenu = false
                        })
                    }
                }
            }
            Text(stringResource(R.string.pdf_editor_size), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                Text(stringResource(R.string.pdf_editor_width_value, style.size),
                    Modifier.weight(1f).border(PdfEditorLayout.selectionBorder / 2, colors.border, corner).padding(DocklySpacing.md))
                IconButton(onClick = { change(style.copy(size = style.size - 1)) }, enabled = style.size > 8) {
                    Icon(Icons.Outlined.Remove, stringResource(R.string.pdf_editor_smaller))
                }
                IconButton(onClick = { change(style.copy(size = style.size + 1)) }, enabled = style.size < 72) {
                    Icon(Icons.Outlined.Add, stringResource(R.string.pdf_editor_larger))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
                SheetFormatButton(Icons.Outlined.FormatBold, R.string.pdf_tools_bold, style.bold, Modifier.weight(1f)) {
                    change(style.copy(bold = !style.bold))
                }
                SheetFormatButton(Icons.Outlined.FormatItalic, R.string.pdf_tools_italic, style.italic, Modifier.weight(1f)) {
                    change(style.copy(italic = !style.italic))
                }
                SheetFormatButton(Icons.Outlined.FormatUnderlined, R.string.pdf_editor_underline, style.underline, Modifier.weight(1f)) {
                    change(style.copy(underline = !style.underline))
                }
                SheetFormatButton(Icons.Outlined.FormatStrikethrough, R.string.pdf_editor_strike, style.strike, Modifier.weight(1f)) {
                    change(style.copy(strike = !style.strike))
                }
            }
            Text(stringResource(R.string.pdf_tools_color), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                listOf(PdfInk.Black, PdfInk.Gray, PdfInk.Blue, PdfInk.Purple, PdfInk.Pink, PdfInk.Orange).forEach { ink ->
                    val description = stringResource(ink.label)
                    IconButton(onClick = { change(style.copy(color = ink, customColor = null)) },
                        modifier = Modifier.semantics { contentDescription = description }) {
                        Box(Modifier.size(PdfEditorLayout.sheetSwatch).background(Color(ink.argb), CircleShape)
                            .border(PdfEditorLayout.selectionBorder,
                                if (color == ink.argb) colors.primary else colors.border, CircleShape))
                    }
                }
                PdfColorWheelButton { onOpenColor(draft) }
            }
            Text(stringResource(R.string.pdf_editor_align), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
                val options = listOf(
                    Triple(PdfAlignment.Left, Icons.AutoMirrored.Outlined.FormatAlignLeft, R.string.pdf_editor_align_left),
                    Triple(PdfAlignment.Center, Icons.Outlined.FormatAlignCenter, R.string.pdf_editor_align_center),
                    Triple(PdfAlignment.Right, Icons.AutoMirrored.Outlined.FormatAlignRight, R.string.pdf_editor_align_right),
                    Triple(PdfAlignment.Justified, Icons.Outlined.FormatAlignJustify, R.string.pdf_editor_align_justify)
                )
                options.forEach { (alignment, icon, label) ->
                    SheetFormatButton(icon, label, style.alignment == alignment, Modifier.weight(1f)) {
                        change(style.copy(alignment = alignment))
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetFormatButton(icon: ImageVector, label: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val shape = RoundedCornerShape(PdfEditorLayout.panelInnerCorner)
    FilledTonalIconToggleButton(
        checked = selected, onCheckedChange = { onClick() },
        modifier = modifier.then(if (colors.isGlass) Modifier.pdfGlassControl(shape, selected) else Modifier),
        shape = shape,
        colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
            containerColor = if (colors.isGlass) Color.Transparent else if (light) PdfEditorLayout.inspectorLightTop else colors.surfaceVariant,
            contentColor = colors.textPrimary,
            checkedContainerColor = if (colors.isGlass) Color.Transparent else if (light) PdfEditorLayout.activeTileLight else colors.primaryContainer,
            checkedContentColor = if (light) PdfEditorLayout.sheetAccentInk else colors.dockSelectedIcon
        )
    ) { Icon(icon, stringResource(label), Modifier.size(PdfEditorLayout.toolIcon)) }
}
