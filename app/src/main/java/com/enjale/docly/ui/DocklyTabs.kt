package com.enjale.docly.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.enjale.docly.ui.design.DocklyDimensions
import com.enjale.docly.ui.design.LocalDocklyWideLayout
import com.enjale.docly.ui.pdf.PdfToolsScreen

/**
 * The five small tabs keep their measured layouts and scroll state. Reading the
 * selected index inside the layer avoids a layout pass on every navigation tap.
 * Move inactive layers out of hit-testing bounds as well as hiding them.
 * Keep the document viewer and its resources outside this cache.
 */
@Composable
internal fun DocklyTabs(
    selected: () -> Int,
    onOpen: () -> Unit,
    onAppearance: () -> Unit,
    onCreatePdf: () -> Unit,
    onConvertPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Draw Home first, then prepare one lightweight tab per frame. A tap always
    // takes priority over the warm-up order.
    var prepared by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        for (index in 1..4) {
            withFrameNanos { }
            prepared = index
        }
    }

    val wide = LocalDocklyWideLayout.current
    fun Modifier.tab(index: Int) = fillMaxSize().graphicsLayer {
        val visible = selected() == index
        translationX = if (visible) 0f else size.width
        alpha = if (visible) 1f else 0f
    }.padding(bottom = if (wide || index <= 1) 0.dp else DocklyDimensions.tabBottomInset)

    Box(modifier.fillMaxSize().clipToBounds()) {
        Box(Modifier.tab(0)) { DocklyHomeScreen(onOpen = onOpen, onFormat = {}) }
        if (prepared >= 1 || selected() == 1) Box(Modifier.tab(1)) { FilesScreen(onOpen = onOpen) }
        if (prepared >= 2 || selected() == 2) Box(Modifier.tab(2)) { FavoritesScreen() }
        if (prepared >= 3 || selected() == 3) Box(Modifier.tab(3)) {
            PdfToolsScreen(onCreate = onCreatePdf, onConvert = onConvertPdf)
        }
        if (prepared >= 4 || selected() == 4) Box(Modifier.tab(4)) { SettingsScreen(onAppearance) }
    }
}
