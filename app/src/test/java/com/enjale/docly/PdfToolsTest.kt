package com.enjale.docly

import com.enjale.docly.engine.office.OfficeInput
import com.enjale.docly.engine.office.isActiveOfficePart
import com.enjale.docly.engine.pdf.PdfFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfToolsTest {
    @Test
    fun movingAnImageKeepsItsFrameInsideThePage() {
        val frame = PdfFrame(0.25f, 0.25f, 0.5f, 0.5f)
        assertEquals(PdfFrame(0.5f, 0f, 0.5f, 0.5f), frame.move(1f, -1f))
    }

    @Test
    fun resizingAnImageKeepsItsAnchorAndClampsBothDimensions() {
        val frame = PdfFrame(0.25f, 0.5f, 0.5f, 0.25f)
        assertEquals(PdfFrame(0.25f, 0.5f, 0.75f, PdfFrame.MIN_SIZE), frame.resize(1f, -1f))
    }

    @Test
    fun stagedOfficeFilesRetainTheirFormatExtensions() {
        assertEquals(listOf("input.docx", "input.xlsx", "input.pptx"), OfficeInput.entries.map { it.sourceName })
    }

    @Test
    fun officePackageRejectsActiveXAndVbaParts() {
        assertTrue(isActiveOfficePart("word/vbaProject.bin"))
        assertTrue(isActiveOfficePart("xl/ActiveX/activeX1.bin"))
        assertFalse(isActiveOfficePart("ppt/media/image1.png"))
    }
}
