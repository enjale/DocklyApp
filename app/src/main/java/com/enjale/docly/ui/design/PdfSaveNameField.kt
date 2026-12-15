package com.enjale.docly.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import com.enjale.docly.R

@Composable
internal fun PdfSaveNameField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    isError: Boolean,
    onDone: () -> Unit
) {
    val colors = LocalDocklyColors.current
    val mode = LocalAppearanceMode.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(DocklyShapes.tool)
    val label = stringResource(R.string.pdf_save_file_name)
    val errorMessage = stringResource(R.string.pdf_save_name_required)
    val errorColor = MaterialTheme.colorScheme.error
    val outline = when {
        !enabled -> colors.border
        isError -> errorColor
        focused -> colors.primary
        mode == AppearanceMode.Light -> PdfSaveNameStyle.lightOutline
        mode == AppearanceMode.Dark -> PdfSaveNameStyle.darkOutline
        else -> PdfSaveNameStyle.glassOutline
    }
    val labelColor = when {
        !enabled -> colors.textDisabled
        isError -> errorColor
        focused -> colors.primary
        else -> colors.textSecondary
    }
    val surface = when (mode) {
        AppearanceMode.Light -> Modifier.lightShadow(colors.shadow, shape).clip(shape).background(colors.surface)
        AppearanceMode.Dark -> Modifier.clip(shape).background(colors.surfaceSecondary)
        AppearanceMode.LiquidGlass -> Modifier.pdfGlassShadow(shape).clip(shape).pdfGlassSheetPaint(shape)
    }

    Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                if (isError) error(errorMessage)
            },
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(
                color = if (enabled) colors.textPrimary else colors.textDisabled,
                fontSize = PdfSaveNameStyle.nameSize,
                fontWeight = FontWeight.SemiBold
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            interactionSource = interaction,
            cursorBrush = SolidColor(if (isError) errorColor else colors.primary),
            decorationBox = { input ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = DocklyDimensions.fileCardHeight).then(surface)
                        .border(if (focused || isError) PdfSaveNameStyle.activeOutlineWidth else PdfSaveNameStyle.outlineWidth,
                            outline, shape)
                        .padding(horizontal = DocklySpacing.md, vertical = DocklySpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md)
                ) {
                    DocklyDocumentIcon("pdf", Modifier.clearAndSetSemantics {})
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
                        Text(label, Modifier.clearAndSetSemantics {}, color = labelColor,
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        input()
                    }
                    Icon(Icons.Outlined.Edit, contentDescription = null,
                        modifier = Modifier.size(DocklyDimensions.icon), tint = labelColor)
                }
            }
        )
        if (isError) {
            Text(errorMessage, Modifier.padding(horizontal = DocklySpacing.md).clearAndSetSemantics {},
                color = errorColor, style = MaterialTheme.typography.bodySmall)
        }
    }
}
