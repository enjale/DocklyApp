package com.enjale.docly

import android.net.Uri
import android.os.Bundle
import android.graphics.Color as AndroidColor
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enjale.docly.settings.AppPreferences
import com.enjale.docly.ui.*
import com.enjale.docly.ui.design.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparentBar = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = transparentBar, navigationBarStyle = transparentBar)
        setContent { DocklyApp(window) }
    }
}

@Composable
private fun DocklyApp(window: Window) {
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context) }
    val appearance by preferences.appearance.collectAsStateWithLifecycle(AppearanceMode.Light)
    val scope = rememberCoroutineScope()
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var tab by remember { mutableIntStateOf(0) }
    var showAppearance by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(OpenDocument()) { selectedUri = it }
    val openDocument = { picker.launch(arrayOf("application/pdf", "text/plain", "text/csv")) }
    LaunchedEffect(window, appearance) {
        val light = appearance == AppearanceMode.Light
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }

    DocklyTheme(appearance) {
        DocklyBackground {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                val uri = selectedUri
                if (uri != null) {
                    PdfViewerScreen(uri = uri, onClose = { selectedUri = null })
                } else {
                    DocklyTabs(
                        selected = { tab },
                        onOpen = openDocument,
                        onAppearance = { showAppearance = true }
                    )
                    DocklyNavigationDock(
                        selected = tab,
                        onSelect = { tab = it },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 23.dp)
                    )
                }
            }
        }
        if (showAppearance) {
            AppearanceDialog(
                current = appearance,
                onSelect = {
                    scope.launch { preferences.setAppearance(it) }
                    showAppearance = false
                },
                onDismiss = { showAppearance = false }
            )
        }
    }
}
