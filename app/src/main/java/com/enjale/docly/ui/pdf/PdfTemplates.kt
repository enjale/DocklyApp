package com.enjale.docly.ui.pdf

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.*
import com.enjale.docly.ui.design.*

internal enum class PdfTemplate(val label: Int) {
    Report(R.string.pdf_template_report), Summary(R.string.pdf_template_summary),
    Cover(R.string.pdf_template_cover), Letter(R.string.pdf_template_letter)
}

@Composable
internal fun PdfStartScreen(gallery: Boolean, onGallery: () -> Unit, onClose: () -> Unit, onStart: (PdfDraft) -> Unit) {
    val colors = LocalDocklyColors.current
    val wide = LocalDocklyWideLayout.current
    PdfWorkspace(onDismiss = onClose) {
        Row(Modifier.fillMaxWidth().pdfGlassHeader(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.pdf_editor_back))
            }
            Text(
                stringResource(if (gallery) R.string.pdf_templates else R.string.pdf_tools_create),
                style = MaterialTheme.typography.titleLarge
            )
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DocklySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(DocklySpacing.md)
        ) {
            if (!gallery) {
                if (!wide) DocklyLogo(Modifier.padding(top = DocklySpacing.md))
                Text(stringResource(R.string.pdf_create_subtitle), style = MaterialTheme.typography.titleMedium,
                    color = colors.textSecondary)
                Spacer(Modifier.height(DocklySpacing.sm))
                if (wide) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)) {
                        PdfStartCard(Icons.Outlined.Add, R.string.pdf_create_blank, R.string.pdf_create_blank_detail,
                            Modifier.weight(1f)) { onStart(PdfDraft()) }
                        PdfStartCard(Icons.Outlined.Description, R.string.pdf_create_from_template, R.string.pdf_create_template_detail,
                            Modifier.weight(1f), onClick = onGallery)
                    }
                } else {
                    PdfStartCard(Icons.Outlined.Add, R.string.pdf_create_blank, R.string.pdf_create_blank_detail) { onStart(PdfDraft()) }
                    PdfStartCard(Icons.Outlined.Description, R.string.pdf_create_from_template, R.string.pdf_create_template_detail,
                        onClick = onGallery)
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = DocklySpacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.pdf_templates), style = MaterialTheme.typography.titleLarge)
                    TextButton(
                        onClick = onGallery,
                        modifier = if (colors.isGlass) Modifier.pdfGlassControl(CircleShape) else Modifier
                    ) { Text(stringResource(R.string.pdf_templates_all)) }
                }
                TemplateRow(PdfTemplate.entries, wide, onStart)
            } else {
                PdfTemplate.entries.chunked(if (wide) 4 else 2).forEach { row ->
                    TemplateRow(row, wide, onStart)
                }
            }
        }
    }
}

@Composable
private fun TemplateRow(templates: List<PdfTemplate>, wide: Boolean, onStart: (PdfDraft) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
        templates.forEach { template ->
            val modifier = if (wide) Modifier.weight(1f, fill = false).widthIn(max = DocklyWideLayout.templateWidth)
                else Modifier.weight(1f)
            TemplateCard(template, modifier, onStart)
        }
    }
}

@Composable
private fun PdfStartCard(
    symbol: ImageVector, title: Int, description: Int, modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val colors = LocalDocklyColors.current
    val cardShape = RoundedCornerShape(if (colors.isGlass) PdfEditorLayout.glassPanelCorner else DocklyShapes.tool)
    val cardSurface = if (colors.isGlass) Modifier.pdfGlassShadow(cardShape).pdfGlassControl(cardShape)
        else Modifier.docklySurface(colors, cardShape)
    val badge = if (colors.isGlass) Modifier.size(PdfEditorLayout.glassStartIcon).pdfGlassControl(CircleShape, selected = true)
        else Modifier.size(PdfEditorLayout.startIconTile)
    Row(
        modifier.fillMaxWidth().then(cardSurface)
            .clickable(role = Role.Button, onClick = onClick).padding(DocklySpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(DocklySpacing.default),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (colors.isGlass) {
            Box(badge, contentAlignment = Alignment.Center) { Icon(symbol, null, tint = colors.dockSelectedIcon) }
        } else {
            Surface(shape = RoundedCornerShape(DocklyShapes.document), color = colors.dockSelected) {
                Box(badge, contentAlignment = Alignment.Center) {
                    Icon(symbol, null, tint = colors.dockSelectedIcon)
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(description), color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
        }
        if (colors.isGlass) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null,
                Modifier.size(PdfEditorLayout.toolIcon), tint = colors.textSecondary)
        }
    }
}

@Composable
private fun TemplateCard(template: PdfTemplate, modifier: Modifier, onStart: (PdfDraft) -> Unit) {
    val draft = templateDraft(template)
    val page = draft.pages.first()
    val orientation = page.orientation
    val elements = page.elements
    val textLayouts = remember(page) {
        elements.filterIsInstance<PdfElement.Text>().associate { it.id to draftTextLayout(it, orientation) }
    }
    val colors = LocalDocklyColors.current
    Column(
        modifier.clickable(role = Role.Button) { onStart(draft) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            Modifier.fillMaxWidth().aspectRatio(orientation.aspectRatio),
            shape = RoundedCornerShape(DocklyShapes.medium), color = PdfEditorLayout.paper,
            shadowElevation = DocklySpacing.xs
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    val saved = native.save()
                    native.scale(size.width / orientation.width, size.height / orientation.height)
                    for (element in elements) {
                        val bounds = element.frame.rect(orientation)
                        when (element) {
                            is PdfElement.Shape -> native.drawDraftShape(element, bounds)
                            is PdfElement.Text -> {
                                val block = native.save()
                                native.translate(bounds.left, bounds.top)
                                textLayouts.getValue(element.id).draw(native)
                                native.restoreToCount(block)
                            }
                            is PdfElement.Image -> Unit
                        }
                    }
                    native.restoreToCount(saved)
                }
            }
        }
        Text(stringResource(template.label), Modifier.padding(vertical = DocklySpacing.sm), color = colors.textPrimary,
            style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun templateDraft(template: PdfTemplate): PdfDraft {
    val title = stringResource(template.label)
    val headline = stringResource(if (template == PdfTemplate.Report) R.string.pdf_template_report_title else template.label)
    val placeholder = stringResource(R.string.pdf_template_placeholder)
    val heading = stringResource(R.string.pdf_template_heading)
    val author = stringResource(R.string.pdf_template_author)
    return remember(template, title, headline, placeholder, heading, author) {
        var id = 0L
        val orientation = PdfPageOrientation.Portrait
        fun text(value: String, y: Float, size: Int, bold: Boolean = false, ink: PdfInk = PdfInk.Black): PdfElement.Text {
            val item = PdfElement.Text(++id, value, PdfTextStyle(size = size, bold = bold, color = ink),
                PdfFrame(0.08f, y, 0.84f, 0.07f))
            val height = draftTextLayout(item, orientation).height.toFloat() / orientation.height
            return item.copy(frame = item.frame.copy(height = height))
        }
        fun shape(kind: PdfShape, color: PdfInk, frame: PdfFrame) = PdfElement.Shape(++id, kind, color, frame)
        val elements = when (template) {
            PdfTemplate.Report, PdfTemplate.Cover -> listOf(
                shape(PdfShape.Wave, PdfInk.Lavender, PdfFrame(0f, 0.64f, 1f, 0.36f)),
                shape(PdfShape.Wave, PdfInk.Periwinkle, PdfFrame(0f, 0.82f, 1f, 0.18f)),
                text("dockly.", 0.065f, 30, true),
                text(headline, 0.20f, 50, true),
                text(placeholder, 0.43f, 20, ink = PdfInk.Gray),
                text(author, 0.87f, 18, ink = PdfInk.Gray)
            )
            PdfTemplate.Summary, PdfTemplate.Letter -> listOf(
                shape(PdfShape.Rectangle, PdfInk.Periwinkle, PdfFrame(0.08f, 0.12f, 0.76f, 0.008f)),
                text(title, 0.065f, 30, true),
                text(author, 0.16f, 17, ink = PdfInk.Gray),
                text(heading, 0.28f, 23, true),
                text(placeholder, 0.34f, 20),
                text(placeholder, 0.50f, 20)
            )
        }
        PdfDraft(listOf(PdfDraftPage(elements)))
    }
}
