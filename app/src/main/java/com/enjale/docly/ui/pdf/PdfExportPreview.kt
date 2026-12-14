package com.enjale.docly.ui.pdf

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfExport
import com.enjale.docly.engine.pdf.PdfPreviewInfo
import com.enjale.docly.ui.design.DocklySpacing
import com.enjale.docly.ui.design.LocalDocklyColors
import com.enjale.docly.ui.design.PdfPreviewLayout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private enum class PreviewPanel { Thumbnails, Info }

@Composable
internal fun PdfExportPreview(
    model: PdfToolsViewModel,
    export: PdfExport,
    editable: Boolean,
    saveFailed: Boolean,
    canSave: Boolean,
    onClose: () -> Unit,
    onSave: () -> Unit
) {
    val document = export.file.absolutePath
    var index by rememberSaveable(document) { mutableIntStateOf(0) }
    var turns by rememberSaveable(document) { mutableIntStateOf(0) }
    var zoom by rememberSaveable(document) { mutableFloatStateOf(PdfPreviewLayout.minZoom) }
    var continuous by rememberSaveable(document) { mutableStateOf(false) }
    var fullScreen by rememberSaveable(document) { mutableStateOf(false) }
    var viewportReset by remember(document) { mutableIntStateOf(0) }
    var retry by remember(document) { mutableIntStateOf(0) }
    var readFailed by remember(document, retry) { mutableStateOf(false) }
    val info by produceState<PdfPreviewInfo?>(null, export, retry) {
        value = null
        try {
            value = model.previewInfo(export).takeIf { it.pageCount > 0 }
            readFailed = value == null
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            readFailed = true
        }
    }
    val count = info?.pageCount ?: 0
    val currentPage = index.coerceIn(0, (count - 1).coerceAtLeast(0))
    val pages = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val sheet = remember(document) { PdfEditorSheetState() }
    var panel by remember(document) { mutableStateOf(PreviewPanel.Info) }
    var externalBusy by remember(document) { mutableStateOf(false) }
    var externalError by remember(document) { mutableStateOf<Int?>(null) }

    LaunchedEffect(document, continuous, count) {
        if (continuous && count > 0) {
            pages.scrollToItem(currentPage)
            snapshotFlow { pages.firstVisibleItemIndex }.collect { index = it }
        }
    }
    fun goToPage(page: Int) {
        if (page !in 0 until count) return
        index = page
        if (continuous) scope.launch { pages.scrollToItem(page) }
    }
    fun openPanel(destination: PreviewPanel) {
        panel = destination
        sheet.show()
    }
    fun launchExternal(@StringRes errorMessage: Int, action: suspend () -> Unit) {
        if (externalBusy || !canSave) return
        externalBusy = true
        externalError = null
        scope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                externalError = errorMessage
            } finally {
                externalBusy = false
            }
        }
    }
    val dismiss: () -> Unit = {
        when {
            sheet.isMounted -> sheet.dismiss()
            fullScreen -> fullScreen = false
            !externalBusy -> onClose()
            else -> Unit
        }
    }

    PreviewSystemBars(fullScreen)
    PdfWorkspace(onDismiss = dismiss, modal = sheet.isMounted, overlay = {
        PdfEditorSheetOverlay(state = sheet, floating = true) {
            info?.let { details ->
                when (panel) {
                    PreviewPanel.Thumbnails -> PdfPreviewThumbnails(model, export, currentPage, count, sheet::dismiss) { page ->
                        goToPage(page)
                        sheet.dismiss()
                    }
                    PreviewPanel.Info -> PdfPreviewInfoSheet(export, details, sheet::dismiss)
                }
            }
        }
    }) {
        if (!fullScreen) {
            val available = canSave && !externalBusy
            PdfPreviewHeader(
                backLabel = if (editable) R.string.pdf_tools_back_to_editor else R.string.pdf_tools_close_preview,
                canClose = available, canSave = available && count > 0, onClose = dismiss, onSave = onSave
            ) {
                PdfPreviewMenu(available, externalBusy, count > 0, continuous,
                    onShare = { launchExternal(R.string.pdf_preview_share_failed) { sharePreviewPdf(context, export) } },
                    onPrint = { launchExternal(R.string.pdf_preview_print_failed) { printPreviewPdf(context, export, count) } },
                    onFullScreen = { fullScreen = true }, onThumbnails = { openPanel(PreviewPanel.Thumbnails) },
                    onContinuous = { continuous = !continuous }, onInfo = { openPanel(PreviewPanel.Info) })
            }
            if (export.fromOffice) {
                Text(stringResource(R.string.pdf_tools_office_preview_notice),
                    Modifier.padding(horizontal = DocklySpacing.lg, vertical = DocklySpacing.xs),
                    color = LocalDocklyColors.current.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
            val error = externalError ?: R.string.pdf_tools_save_failed.takeIf { saveFailed }
            if (error != null) {
                Text(stringResource(error), Modifier.padding(horizontal = DocklySpacing.lg, vertical = DocklySpacing.xs),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            when {
                count > 0 -> {
                    PdfPreviewPages(model, export, currentPage, count, turns, zoom, { zoom = it }, viewportReset, continuous, pages,
                        Modifier.fillMaxSize())
                    if (!continuous && (!fullScreen || count > 1)) PdfPreviewArrows(currentPage, count, ::goToPage)
                    if (fullScreen) {
                        PreviewCircleButton(Icons.Outlined.FullscreenExit, R.string.pdf_preview_exit_fullscreen,
                            modifier = Modifier.align(Alignment.TopEnd).padding(DocklySpacing.md)) { fullScreen = false }
                    }
                }
                readFailed -> Column(Modifier.padding(DocklySpacing.lg), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.pdf_preview_loading_failed))
                    TextButton(onClick = { retry++ }) { Text(stringResource(R.string.pdf_preview_retry)) }
                }
                else -> CircularProgressIndicator()
            }
        }

        if (!fullScreen && count > 0) {
            Box(Modifier.fillMaxWidth().padding(vertical = DocklySpacing.xs), contentAlignment = Alignment.Center) {
                PdfPreviewCounter(currentPage, count)
            }
            PdfPreviewToolbar(zoom, onZoom = { zoom = it }, onFit = { zoom = PdfPreviewLayout.minZoom; viewportReset++ },
                onRotate = { turns = (turns + 1) % 4 })
        }
    }
}

@Composable
private fun PreviewSystemBars(fullScreen: Boolean) {
    val window = LocalContext.current.previewActivity()?.window
    DisposableEffect(window, fullScreen) {
        val controller = if (fullScreen && window != null) WindowCompat.getInsetsController(window, window.decorView) else null
        val previousBehavior = controller?.systemBarsBehavior
        if (controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (controller != null && previousBehavior != null) {
                controller.show(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = previousBehavior
            }
        }
    }
}
