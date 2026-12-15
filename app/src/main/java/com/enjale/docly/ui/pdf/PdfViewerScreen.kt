package com.enjale.docly.ui.pdf

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfPageOrientation
import com.enjale.docly.ui.design.DocklySpacing
import com.enjale.docly.ui.design.PdfPreviewLayout
import com.enjale.docly.viewer.PdfViewerViewModel
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PdfViewerScreen(uri: Uri, onClose: () -> Unit, vm: PdfViewerViewModel = viewModel()) {
    DisposableEffect(vm, uri) {
        vm.open(uri)
        onDispose { vm.close() }
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Document") }, navigationIcon = {
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, stringResource(R.string.pdf_tools_close_preview)) }
        })
    }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
            when (val state = vm.state) {
                is PdfViewerViewModel.State.Error -> Text(state.message, Modifier.padding(DocklySpacing.xl))
                is PdfViewerViewModel.State.Ready -> key(uri) { PdfViewerPages(vm, state) }
                PdfViewerViewModel.State.Loading, null -> CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun PdfViewerPages(vm: PdfViewerViewModel, document: PdfViewerViewModel.State.Ready) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = DocklySpacing.md)) {
        val width = with(LocalDensity.current) { maxWidth.roundToPx() }.coerceIn(1, PdfPreviewLayout.scrollPageEdge)
        LazyColumn(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DocklySpacing.default),
            contentPadding = PaddingValues(vertical = DocklySpacing.md)) {
            item(contentType = "page count") {
                Text("${document.pageCount} pages", style = MaterialTheme.typography.labelLarge)
            }
            items(document.pageCount, key = { it }, contentType = { "page" }) { index ->
                PdfViewerPage(vm, document, index, width)
            }
        }
    }
}

@Composable
private fun PdfViewerPage(vm: PdfViewerViewModel, document: PdfViewerViewModel.State.Ready, index: Int, width: Int) {
    var retry by remember(document, index) { mutableIntStateOf(0) }
    val page by key(document, index, width, retry) {
        produceState<PreviewPageImage>(PreviewPageImage.Loading) {
            value = try {
                PreviewPageImage.Ready(vm.renderPage(document, index, width, PdfPreviewLayout.pageEdge).asImageBitmap())
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                PreviewPageImage.Failed
            }
        }
    }
    val modifier = Modifier.fillMaxWidth()
    when (val image = page) {
        is PreviewPageImage.Ready -> Image(image.bitmap,
            stringResource(R.string.pdf_tools_page_count, index + 1, document.pageCount),
            modifier.aspectRatio(image.bitmap.width.toFloat() / image.bitmap.height))
        PreviewPageImage.Loading -> Box(modifier.aspectRatio(PdfPageOrientation.Portrait.aspectRatio),
            contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        PreviewPageImage.Failed -> Column(modifier.aspectRatio(PdfPageOrientation.Portrait.aspectRatio),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.pdf_tools_preview_failed))
            TextButton(onClick = { retry++ }) { Text(stringResource(R.string.pdf_preview_retry)) }
        }
    }
}
