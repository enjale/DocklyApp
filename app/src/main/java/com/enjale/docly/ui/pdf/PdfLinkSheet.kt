package com.enjale.docly.ui.pdf

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfElement
import com.enjale.docly.engine.pdf.pdfWebUrl
import com.enjale.docly.ui.design.*

@Composable
internal fun PdfLinkSheet(element: PdfElement.Text?, onDismiss: () -> Unit, onApply: (String, String) -> Unit) {
    var label by remember { mutableStateOf(element?.value.orEmpty()) }
    var url by remember { mutableStateOf(element?.linkUrl.orEmpty()) }
    val valid = pdfWebUrl(url)
    val colors = LocalDocklyColors.current
    val light = LocalAppearanceMode.current == AppearanceMode.Light
    val corner = RoundedCornerShape(PdfEditorLayout.panelInnerCorner)
    PdfEditorSheet(
        if (element == null) R.string.pdf_editor_insert_link else R.string.pdf_editor_edit_link,
        R.string.pdf_editor_link_sheet_detail, Icons.Outlined.Link, onDismiss,
        action = R.string.pdf_tools_apply, actionEnabled = valid != null,
        onAction = { valid?.let { onApply(label.ifBlank { it }, it) } }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
            Text(stringResource(R.string.pdf_editor_link_label), style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(label, { label = it.take(250) }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text(stringResource(R.string.pdf_editor_link_example)) }, shape = corner,
                colors = pdfSheetFieldColors())
        }
        Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
            Text(stringResource(R.string.pdf_editor_web_address), style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(url, { url = it.take(2048) }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("https://") }, shape = corner, colors = pdfSheetFieldColors(),
                trailingIcon = { Icon(Icons.Outlined.Link, null, tint = colors.textSecondary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), isError = url.isNotBlank() && valid == null)
        }
        if (label.isNotBlank() || url.isNotBlank()) {
            val previewSurface = if (colors.isGlass) Modifier.pdfGlassControl(corner)
                else Modifier.background(if (light) PdfEditorLayout.activeTileLight else colors.primaryContainer, corner)
            val badgeSurface = if (colors.isGlass) Modifier.pdfGlassControl(CircleShape, selected = true)
                else Modifier.background(if (light) PdfEditorLayout.sheetBadgeStart else colors.dockSelected, CircleShape)
            Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
                Text(stringResource(R.string.pdf_tools_preview), style = MaterialTheme.typography.titleSmall)
                Row(
                    Modifier.fillMaxWidth().then(previewSurface).padding(DocklySpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md), verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(PdfEditorLayout.panelControlHeight).then(badgeSurface), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Link, null, tint = if (light) PdfEditorLayout.sheetAccentInk else colors.dockSelectedIcon)
                    }
                    Column {
                        Text(label.ifBlank { url }, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (url.isNotBlank()) Text(url, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
