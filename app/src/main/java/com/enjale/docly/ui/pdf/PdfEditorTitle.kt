package com.enjale.docly.ui.pdf

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.MAX_PDF_BASE_NAME_LENGTH
import com.enjale.docly.ui.design.DocklyShapes
import com.enjale.docly.ui.design.DocklySpacing
import com.enjale.docly.ui.design.LocalDocklyColors
import com.enjale.docly.ui.design.PdfEditorLayout

@Composable
internal fun PdfEditorTitle(
    name: String,
    editing: TextFieldValue?,
    onStart: () -> Unit,
    onChange: (TextFieldValue) -> Unit,
    onDone: () -> Unit,
    onFocusLost: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDocklyColors.current
    val style = TextStyle(color = colors.textPrimary, fontSize = PdfEditorLayout.headerTitle, fontWeight = FontWeight.Bold)
    if (editing == null) {
        BasicText(text = name, modifier = modifier.heightIn(min = PdfEditorLayout.headerControl)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.pdf_editor_rename_document), onClick = onStart)
            .wrapContentHeight(), style = style, maxLines = 1, overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = PdfEditorLayout.minHeaderTitle, maxFontSize = PdfEditorLayout.headerTitle))
        return
    }

    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var wasFocused by remember { mutableStateOf(false) }
    val label = stringResource(R.string.pdf_editor_document_name)
    val inputLimit = MAX_PDF_BASE_NAME_LENGTH + ".pdf".length
    BasicTextField(value = editing, onValueChange = { updated ->
        val input = updated.text.take(inputLimit).dropLastWhile { it.isHighSurrogate() }
        onChange(if (input == updated.text) updated else updated.copy(text = input))
    }, modifier = modifier.heightIn(min = PdfEditorLayout.previewBadgeSize)
        .border(PdfEditorLayout.selectionBorder / 2, colors.primary, RoundedCornerShape(DocklyShapes.medium))
        .padding(horizontal = DocklySpacing.xs).wrapContentHeight()
        .focusRequester(focus).onFocusChanged {
            if (it.isFocused) wasFocused = true else if (wasFocused) onFocusLost()
        }.semantics { contentDescription = label },
        singleLine = true, textStyle = style, cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() })
    )
    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }
}
