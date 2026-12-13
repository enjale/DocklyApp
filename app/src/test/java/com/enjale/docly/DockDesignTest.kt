package com.enjale.docly

import androidx.compose.ui.graphics.Color
import com.enjale.docly.ui.design.DocklyMotion
import com.enjale.docly.ui.design.DocklyPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DockDesignTest {
    @Test fun lightControlsStayOpaqueAndDistinctFromTheBackground() {
        val light = DocklyPalette.light
        assertFalse(light.isGlass)
        assertEquals(Color.White, light.surface)
        assertEquals(Color.White, light.dockBackground)
        assertNotEquals(light.background, light.surface)
        assertEquals(1f, light.background.alpha, 0f)
        assertEquals(1f, light.dockSelected.alpha, 0f)
    }

    @Test fun interruptedSlidesUseBoundedDistanceBasedTiming() {
        assertEquals(460, DocklyMotion.dockSlideMillis(0.25f))
        assertEquals(460, DocklyMotion.dockSlideMillis(1f))
        assertEquals(523, DocklyMotion.dockSlideMillis(2.5f))
        assertEquals(586, DocklyMotion.dockSlideMillis(4f))
    }
}
