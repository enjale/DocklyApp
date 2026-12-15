package com.enjale.docly.ui.design

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color

@Composable
internal fun PdfPopupMenu(expanded: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalDocklyColors.current
    val shape = RoundedCornerShape(DocklyShapes.dialog)
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = PdfPreviewLayout.menuWidth)
            .then(if (colors.isGlass) Modifier.clip(shape).pdfGlassSheetPaint(shape) else Modifier),
        shape = shape,
        containerColor = if (colors.isGlass) Color.Transparent else colors.surface,
        content = content
    )
}
