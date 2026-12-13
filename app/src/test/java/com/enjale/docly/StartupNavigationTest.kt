package com.enjale.docly

import com.enjale.docly.settings.savedAppearance
import com.enjale.docly.ui.pdf.PdfCreationRoute
import com.enjale.docly.ui.design.AppearanceMode
import org.junit.Assert.assertEquals
import org.junit.Test

class StartupNavigationTest {
    @Test
    fun savedDarkAndGlassModesAreRestored() {
        assertEquals(AppearanceMode.Dark, savedAppearance("Dark"))
        assertEquals(AppearanceMode.LiquidGlass, savedAppearance("LiquidGlass"))
    }

    @Test
    fun lightIsTheDefaultWhenNoValidModeWasSaved() {
        assertEquals(AppearanceMode.Light, savedAppearance(null))
        assertEquals(AppearanceMode.Light, savedAppearance("Unavailable"))
    }

    @Test
    fun editorOpenedFromCreatePdfReturnsToCreatePdf() {
        val editor = PdfCreationRoute.Start.enterEditor()
        assertEquals(PdfCreationRoute.Start, editor.back())
        assertEquals(PdfCreationRoute.Tools, editor.back().back())
    }

    @Test
    fun editorOpenedFromTemplateGalleryReturnsToGallery() {
        val editor = PdfCreationRoute.Templates.enterEditor()
        assertEquals(PdfCreationRoute.Templates, editor.back())
        assertEquals(PdfCreationRoute.Start, editor.back().back())
    }
}
