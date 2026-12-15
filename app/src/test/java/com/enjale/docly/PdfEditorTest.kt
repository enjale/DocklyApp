package com.enjale.docly

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.enjale.docly.engine.pdf.PdfFrame
import com.enjale.docly.engine.pdf.PdfDraft
import com.enjale.docly.engine.pdf.PdfDraftPage
import com.enjale.docly.engine.pdf.PdfElement
import com.enjale.docly.engine.pdf.PdfExport
import com.enjale.docly.engine.pdf.PdfInk
import com.enjale.docly.engine.pdf.PdfPageLink
import com.enjale.docly.engine.pdf.PdfPageOrientation
import com.enjale.docly.engine.pdf.PdfShape
import com.enjale.docly.engine.pdf.appendDraftLinks
import com.enjale.docly.engine.pdf.pdfWebUrl
import com.enjale.docly.ui.pdf.PdfEditorState
import com.enjale.docly.ui.pdf.PdfEditorViewport
import com.enjale.docly.ui.pdf.PdfEditorZoom
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PdfEditorTest {
    @get:Rule val files = TemporaryFolder()

    @Test
    fun lockedCornerResizeKeepsOppositeCornerAndAspectRatio() {
        val frame = PdfFrame(0.25f, 0.25f, 0.5f, 0.25f)
        val resized = frame.resizeCorner(-0.125f, -0.02f, left = true, top = true, locked = true)
        assertEquals(2f, resized.width / resized.height, 0.001f)
        assertEquals(0.75f, resized.x + resized.width, 0.001f)
        assertEquals(0.5f, resized.y + resized.height, 0.001f)
    }

    @Test
    fun aDragProducesOneUndoStep() {
        val editor = PdfEditorState()
        editor.insertShape(PdfElement.Shape(0L, PdfShape.Rectangle, PdfInk.Blue))
        val before = editor.draft
        val id = editor.selected!!.id
        editor.beginGesture(id)
        assertTrue(editor.isManipulating)
        repeat(3) { editor.move(id, 0.05f, 0.05f) }
        assertSame(before, editor.draft)
        assertNotEquals(editor.selected!!.frame, editor.previewFrame(id))
        editor.endGesture()
        assertFalse(editor.isManipulating)
        assertNull(editor.previewFrame(id))
        val moved = editor.draft
        assertNotEquals(before, moved)
        editor.undo()
        assertEquals(before, editor.draft)
        editor.redo()
        assertEquals(moved, editor.draft)
    }

    @Test
    fun takingOverAnObjectDragForAPinchDiscardsItsPreview() {
        val editor = PdfEditorState()
        editor.insertShape(PdfElement.Shape(0L, PdfShape.Rectangle, PdfInk.Blue))
        val before = editor.draft
        val id = editor.selected!!.id
        editor.beginGesture(id)
        editor.move(id, 0.1f, 0.1f)
        editor.cancelGesture()
        editor.endGesture()

        assertFalse(editor.isManipulating)
        assertNull(editor.previewFrame(id))
        assertSame(before, editor.draft)
        editor.undo()
        assertTrue(editor.page.elements.isEmpty())
    }

    @Test
    fun pinchingKeepsTheSamePagePointUnderTheFingersInBothOrientations() {
        for (orientation in PdfPageOrientation.entries) {
            for (window in listOf(Size(320f, 480f), Size(480f, 320f))) {
                val width = minOf(window.width, window.height * orientation.aspectRatio)
                val page = Size(width, width / orientation.aspectRatio)
                val viewport = PdfEditorViewport(window, page, centerVertically = window.width > window.height)
                val initial = PdfEditorZoom()
                val pagePoint = Offset(page.width / 2, page.height / 2)
                val centroid = viewport.origin(initial) + pagePoint
                val pan = Offset(10f, -10f)
                val zoomed = viewport.transform(initial, centroid, pan, 4f)

                assertEquals(4f, zoomed.scale, 0f)
                val movedPoint = viewport.origin(zoomed) + pagePoint * zoomed.scale
                assertEquals(centroid.x + pan.x, movedPoint.x, 0.001f)
                assertEquals(centroid.y + pan.y, movedPoint.y, 0.001f)
            }
        }
    }

    @Test
    fun zoomClampsPanToPageEdgesAndReturnsToTheFittedPosition() {
        val viewport = PdfEditorViewport(Size(400f, 500f), Size(300f, 420f), centerVertically = true)
        val initial = PdfEditorZoom()
        val center = Offset(200f, 250f)
        val zoomed = viewport.transform(initial, center, Offset.Zero, 20f)
        assertEquals(4f, zoomed.scale, 0f)

        val atEdge = viewport.transform(zoomed, center, Offset(-5000f, 5000f), 1f)
        assertEquals(Offset(-800f, 0f), viewport.origin(atEdge))
        val fitted = viewport.transform(atEdge, center, Offset.Zero, 0.01f)
        assertEquals(initial, fitted)
        assertEquals(Offset(50f, 40f), viewport.origin(fitted))
    }

    @Test
    fun insertingAnEmptyTextBlockDoesNotBeginEditing() {
        val editor = PdfEditorState()
        editor.addTextBlock()
        val inserted = editor.selected as PdfElement.Text
        assertEquals("", inserted.value)
        assertNull(editor.editingTextId)
        editor.editText(inserted.id)
        assertEquals(inserted.id, editor.editingTextId)
        editor.finishText()
        assertNull(editor.editingTextId)
        assertEquals(inserted, editor.selected)
    }

    @Test
    fun documentNameSuppliesOnePdfExtensionAndResetsForANewDraft() {
        val editor = PdfEditorState()
        editor.renameDocument("  Informe de gestión/2026.PDF  ")
        assertTrue(editor.hasContent)
        val export = PdfExport(files.newFile("preview.pdf"), requireNotNull(editor.documentName), emptySet())
        assertEquals("Informe de gestión_2026.pdf", export.suggestedName)

        editor.renameDocument(" .pdf ")
        assertNull(editor.documentName)
        editor.renameDocument("Another PDF")
        editor.reset()
        assertNull(editor.documentName)
        assertFalse(editor.hasContent)
    }

    @Test
    fun shapeHexColorsStayIndependentWhenEditingAndUndoing() {
        val editor = PdfEditorState()
        editor.insertShape(PdfElement.Shape(0L, PdfShape.Star, PdfInk.Blue, border = PdfInk.Gray, borderWidth = 5f))
        val original = editor.selected as PdfElement.Shape
        val fill = 0xFF2196F3.toInt()
        val border = 0xFFF97D31.toInt()

        val changed = original.withFillArgb(fill).withBorderArgb(border)
        editor.put(changed)
        val transparentBorder = changed.withBorderArgb(null)
        editor.put(transparentBorder)

        val current = editor.page.elements.single() as PdfElement.Shape
        assertEquals(PdfShape.Star, current.shape)
        assertEquals(5f, current.borderWidth, 0f)
        assertEquals(fill, current.fillArgb)
        assertNull(current.borderArgb)
        editor.undo()
        val restored = editor.page.elements.single() as PdfElement.Shape
        assertEquals(fill, restored.fillArgb)
        assertEquals(border, restored.borderArgb)
        editor.undo()
        assertEquals(original, editor.page.elements.single())
    }

    @Test
    fun duplicatingAndReorderingPagesPreservesIndependentElementsAndUndo() {
        val editor = PdfEditorState()
        editor.addTextBlock()
        val original = editor.page
        editor.duplicatePage()
        val duplicate = editor.page
        assertNotEquals(original.elements.single().id, duplicate.elements.single().id)
        editor.movePage(1, 0)
        assertEquals(listOf(duplicate, original), editor.draft.pages)
        editor.undo()
        assertEquals(listOf(original, duplicate), editor.draft.pages)
    }

    @Test
    fun movingAnotherPageAcrossTheDocumentKeepsTheActivePageAndCanBeUndone() {
        val editor = PdfEditorState()
        repeat(4) { index ->
            if (index > 0) editor.addPage()
            editor.addTextBlock()
        }
        val original = editor.draft.pages
        editor.goTo(2)
        editor.movePage(0, 3)
        assertEquals(listOf(original[1], original[2], original[3], original[0]), editor.draft.pages)
        assertEquals(1, editor.pageIndex)
        assertSame(original[2], editor.page)

        editor.undo()
        assertEquals(original, editor.draft.pages)
        assertEquals(2, editor.pageIndex)
        editor.redo()
        assertSame(original[2], editor.page)
        assertSame(original[0], editor.draft.pages.last())
    }

    @Test
    fun deletingTheCurrentPageImmediatelyLeavesAtLeastOnePageAndCanBeUndone() {
        val editor = PdfEditorState()
        val first = editor.page
        editor.addPage()
        editor.addTextBlock()
        val second = editor.page
        editor.deletePage()
        editor.deletePage()
        assertEquals(listOf(first), editor.draft.pages)
        assertEquals(0, editor.pageIndex)

        editor.undo()
        assertEquals(listOf(first, second), editor.draft.pages)
        assertEquals(1, editor.pageIndex)
    }

    @Test
    fun documentOrientationChangesEveryPageAndIsInheritedByNewPages() = runBlocking {
        val editor = PdfEditorState()
        repeat(5) { editor.addPage() }
        editor.goTo(2)
        val portrait = editor.draft
        editor.setDocumentOrientation(PdfPageOrientation.Landscape)
        assertTrue(editor.hasContent)
        assertTrue(editor.draft.pages.all { it.orientation == PdfPageOrientation.Landscape })
        assertEquals(2, editor.pageIndex)
        assertEquals(842, editor.page.orientation.width)
        assertEquals(595, editor.page.orientation.height)

        editor.undo()
        assertEquals(portrait, editor.draft)
        editor.redo()
        assertTrue(editor.draft.pages.all { it.orientation == PdfPageOrientation.Landscape })
        editor.addTextBlock()
        editor.duplicatePage()
        assertEquals(PdfPageOrientation.Landscape, editor.page.orientation)
        assertEquals(1, editor.page.elements.size)
        editor.addPage()
        assertEquals(PdfPageOrientation.Landscape, editor.page.orientation)
        assertTrue(editor.page.elements.isEmpty())
        editor.setDocumentOrientation(PdfPageOrientation.Portrait)
        assertTrue(editor.draft.pages.all { it.orientation == PdfPageOrientation.Portrait })
    }

    @Test
    fun orientationAlsoUpdatesNonSelectedPagesInAMixedDraftAndPreservesShapeProportions() = runBlocking {
        val editor = PdfEditorState()
        val frame = PdfFrame(0.5f, 0.1f, 0.4f, 0.85f)
        val portrait = PdfDraftPage(listOf(PdfElement.Shape(1L, PdfShape.Oval, PdfInk.Blue, frame)))
        val landscape = PdfDraftPage(orientation = PdfPageOrientation.Landscape)
        val before = PdfDraft(listOf(landscape, portrait))
        editor.start(before)
        assertNull(editor.documentOrientation)

        editor.setDocumentOrientation(PdfPageOrientation.Landscape)
        assertEquals(PdfPageOrientation.Landscape, editor.documentOrientation)
        assertSame(landscape, editor.page)
        val updated = editor.draft.pages[1]
        val fitted = updated.elements.single().frame
        val oldRatio = frame.width * portrait.orientation.width / (frame.height * portrait.orientation.height)
        val newRatio = fitted.width * updated.orientation.width / (fitted.height * updated.orientation.height)
        assertEquals(oldRatio, newRatio, 0.001f)
        assertTrue(fitted.x + fitted.width <= 1f)
        assertTrue(fitted.y + fitted.height <= 1f)
        editor.undo()
        assertEquals(before, editor.draft)
    }

    @Test
    fun websiteLinksRejectOtherSchemesAndCredentials() {
        assertEquals("https://example.com/a(b)", pdfWebUrl(" https://example.com/a(b) "))
        assertNull(pdfWebUrl("javascript:alert(1)"))
        assertNull(pdfWebUrl("file:///data/local/file"))
        assertNull(pdfWebUrl("https://name:password@example.com/"))
    }

    @Test
    fun linkIsWrittenToTheRequestedPageWithAnIncrementalCrossReference() {
        val fixture = files.newFile("fixture.pdf")
        val content = StringBuilder("%PDF-1.4\n")
        val offsets = listOf(
            "<< /Type /Catalog /Pages 2 0 R >>",
            "<< /Type /Pages /Kids [4 0 R 3 0 R] /Count 2 >>",
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] >>",
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] >>"
        ).mapIndexed { index, dictionary ->
            content.length.also { content.append("${index + 1} 0 obj\n$dictionary\nendobj\n") }
        }
        val previous = content.length
        content.append("xref\n0 5\n0000000000 65535 f \n")
        offsets.forEach { content.append("${it.toString().padStart(10, '0')} 00000 n \n") }
        content.append("trailer\n<< /Size 5 /Root 1 0 R >>\nstartxref\n$previous\n%%EOF\n")
        fixture.writeText(content.toString())

        appendDraftLinks(fixture, listOf(listOf(PdfPageLink(12f, 10f, 72f, 38f, "https://example.com/a(b)")), emptyList()))

        val revision = fixture.readText().removePrefix(content.toString())
        assertTrue(revision.contains("/Subtype /Link /Rect [12.000 10.000 72.000 38.000]"))
        assertTrue(revision.contains("/URI <68747470733a2f2f6578616d706c652e636f6d2f61286229>"))
        assertTrue(Regex("4 0 obj.*?/Annots \\[5 0 R]", RegexOption.DOT_MATCHES_ALL).containsMatchIn(revision))
        assertFalse(revision.contains("3 0 obj"))
        assertTrue(revision.contains("/Prev $previous"))
    }
}
