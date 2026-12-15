package com.enjale.docly.ui.pdf

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enjale.docly.R
import com.enjale.docly.engine.office.officeMimeTypes
import com.enjale.docly.engine.pdf.PdfToolRequest
import com.enjale.docly.ui.design.DocklyShapes
import com.enjale.docly.ui.pdf.PdfToolsViewModel.State

private class LocalDocumentContract<I, O>(
    private val contract: ActivityResultContract<I, O>
) : ActivityResultContract<I, O>() {
    override fun createIntent(context: Context, input: I): Intent =
        contract.createIntent(context, input)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .putExtra(Intent.EXTRA_LOCAL_ONLY, true)

    override fun parseResult(resultCode: Int, intent: Intent?): O = contract.parseResult(resultCode, intent)
}

private val openDocument = LocalDocumentContract(ActivityResultContracts.OpenDocument())

@Composable
internal fun PdfToolActions(
    viewerOpen: Boolean,
    content: @Composable (onCreate: () -> Unit, onConvert: () -> Unit) -> Unit
) {
    val model: PdfToolsViewModel = viewModel()
    var route by rememberSaveable { mutableStateOf(PdfCreationRoute.Tools) }
    val creationUi = rememberSaveableStateHolder()
    var replacingImage by rememberSaveable { mutableStateOf<Long?>(null) }
    var officeNotice by rememberSaveable { mutableStateOf(false) }
    var pickerUnavailable by rememberSaveable { mutableStateOf(false) }
    val shape = RoundedCornerShape(DocklyShapes.dialog)

    val imagesPicker = rememberLauncherForActivityResult(openDocument) { uri ->
        val target = replacingImage
        replacingImage = null
        if (route.isEditor && uri != null) {
            if (target == null) model.editor.addImage(uri) else model.editor.replaceImage(target, uri)
        }
    }
    val officePicker = rememberLauncherForActivityResult(openDocument) { uri ->
        if (uri != null) model.prepare(PdfToolRequest.ConvertOffice(uri))
    }

    if (officeNotice) {
        AlertDialog(
            onDismissRequest = { officeNotice = false },
            shape = shape,
            title = { Text(stringResource(R.string.pdf_tools_convert)) },
            text = { Text(stringResource(R.string.pdf_tools_office_picker_notice)) },
            dismissButton = {
                DialogButton(android.R.string.cancel) { officeNotice = false }
            },
            confirmButton = {
                DialogButton(R.string.pdf_tools_choose_office) {
                    officeNotice = false
                    try {
                        officePicker.launch(officeMimeTypes)
                    } catch (_: ActivityNotFoundException) {
                        pickerUnavailable = true
                    }
                }
            }
        )
    }

    val state = model.state
    val export = when (state) {
        is State.Ready -> state.export
        is State.ChoosingDestination -> state.export
        is State.Saving -> state.export
        is State.Saved -> state.export
        else -> null
    }
    val hideTabs = viewerOpen || route != PdfCreationRoute.Tools || export != null
    Box(Modifier.fillMaxSize().clipToBounds().graphicsLayer {
        alpha = if (hideTabs) 0f else 1f
        translationX = if (hideTabs) size.width else 0f
    }.then(if (hideTabs) Modifier.clearAndSetSemantics {} else Modifier)) {
        content({ route = PdfCreationRoute.Start }, { officeNotice = true })
    }
    if (export != null) {
        val previewUi = rememberSaveableStateHolder()
        if (state is State.ChoosingDestination || state is State.Saving || state is State.Saved) {
            PdfSaveLocationScreen(
                model = model,
                export = export,
                saving = state is State.Saving,
                saved = state is State.Saved,
                saveFailed = (state as? State.ChoosingDestination)?.saveFailed == true,
                onFinish = {
                    route = PdfCreationRoute.Tools
                    model.editor.reset()
                    model.dismiss()
                }
            )
        } else {
            previewUi.SaveableStateProvider(export.file.absolutePath) {
                PdfExportPreview(
                    model = model,
                    export = export,
                    editable = route.isEditor,
                    onClose = model::dismiss,
                    onSave = model::chooseDestination
                )
            }
        }
    } else if (route.isEditor) {
        val defaultName = stringResource(R.string.pdf_editor_untitled_pdf)
        PdfEditorScreen(
            model = model,
            defaultName = defaultName,
            onClose = {
                route = route.back()
                model.editor.reset()
            },
            onPickImage = { target ->
                replacingImage = target
                try {
                    imagesPicker.launch(arrayOf("image/jpeg", "image/png"))
                } catch (_: ActivityNotFoundException) {
                    replacingImage = null
                    pickerUnavailable = true
                }
            },
            onPreview = {
                model.editor.finishText()
                model.prepare(PdfToolRequest.Create(model.editor.draft, model.editor.documentName ?: defaultName))
            }
        )
    } else if (route != PdfCreationRoute.Tools) {
        creationUi.SaveableStateProvider(route) {
            PdfStartScreen(
                gallery = route == PdfCreationRoute.Templates,
                onGallery = { route = PdfCreationRoute.Templates },
                onClose = { route = route.back() }
            ) {
                model.editor.start(it)
                route = route.enterEditor()
            }
        }
    }

    when (state) {
        State.Preparing, is State.Saving -> AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            shape = shape,
            title = {
                Text(stringResource(if (state == State.Preparing) R.string.pdf_tools_preparing else R.string.pdf_tools_saving))
            },
            text = { CircularProgressIndicator() },
            confirmButton = {}
        )
        is State.Failed -> PdfToolMessage(R.string.pdf_tools_error, state.message, model::dismiss)
        else -> Unit
    }
    if (pickerUnavailable) {
        PdfToolMessage(R.string.pdf_tools_error, R.string.pdf_tools_picker_unavailable, onDismiss = {
            pickerUnavailable = false
        })
    }
}

@Composable
internal fun PdfToolMessage(title: Int, message: Int, onDismiss: () -> Unit, onConfirm: () -> Unit = onDismiss) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(DocklyShapes.dialog),
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(message)) },
        confirmButton = { DialogButton(android.R.string.ok, onConfirm) }
    )
}

@Composable
private fun DialogButton(label: Int, onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(label)) }
}
