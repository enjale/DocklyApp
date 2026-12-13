package com.enjale.docly.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.enjale.docly.ui.design.*
import com.enjale.docly.ui.pdf.*
import kotlinx.coroutines.launch

@Composable
internal fun DocklyApp(appearance: AppearanceMode, setAppearance: suspend (AppearanceMode) -> Unit) {
    val scope = rememberCoroutineScope()
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showAppearance by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) selectedUri = uri
    }
    val openDocument = { picker.launch(arrayOf("application/pdf", "text/plain", "text/csv")) }

    DocklyTheme(appearance) {
        DocklyBackground {
            Box(Modifier.fillMaxSize()) {
                PdfToolActions(viewerOpen = selectedUri != null) { onCreate, onConvert ->
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        DocklyTabs(
                            selected = { tab },
                            onOpen = openDocument,
                            onAppearance = { showAppearance = true },
                            onCreatePdf = onCreate,
                            onConvertPdf = onConvert
                        )
                        DocklyNavigationDock(
                            selected = tab,
                            onSelect = { tab = it },
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 23.dp)
                        )
                    }
                }
                selectedUri?.let { uri ->
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        PdfViewerScreen(uri = uri, onClose = { selectedUri = null })
                    }
                }
            }
        }
        if (showAppearance) {
            AppearanceDialog(
                current = appearance,
                onSelect = {
                    scope.launch { setAppearance(it) }
                    showAppearance = false
                },
                onDismiss = { showAppearance = false }
            )
        }
    }
}
