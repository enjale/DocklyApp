package com.enjale.docly.ui.pdf

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enjale.docly.viewer.PdfViewerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun PdfViewerScreen(uri: Uri, onClose: () -> Unit, vm: PdfViewerViewModel = viewModel()) {
    LaunchedEffect(uri) { vm.open(uri) }
    Scaffold(topBar = { TopAppBar(title = { Text(vm.title ?: "Document") }, navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Close") } }) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
            when (val state = vm.state) {
                is PdfViewerViewModel.State.Loading -> CircularProgressIndicator()
                is PdfViewerViewModel.State.Error -> Text(state.message, Modifier.padding(24.dp))
                is PdfViewerViewModel.State.Ready -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("${state.pages} pages", style = MaterialTheme.typography.labelLarge); state.bitmaps.forEach { bitmap -> PdfPage(bitmap) } }
                null -> Text("Select a document to begin")
            }
        }
    }
}
@Composable private fun PdfPage(bitmap: Bitmap) { Image(bitmap.asImageBitmap(), "PDF page", Modifier.fillMaxWidth().padding(vertical = 8.dp)) }
