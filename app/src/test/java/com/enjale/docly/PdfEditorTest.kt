package com.enjale.docly

import com.enjale.docly.engine.pdf.PdfFrame
import com.enjale.docly.engine.pdf.PdfElement
import com.enjale.docly.engine.pdf.PdfInk
import com.enjale.docly.engine.pdf.PdfPageLink
import com.enjale.docly.engine.pdf.PdfShape
import com.enjale.docly.engine.pdf.appendDraftLinks
import com.enjale.docly.engine.pdf.pdfWebUrl
import com.enjale.docly.ui.pdf.PdfEditorState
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
    fun duplicatingAndReorderingPagesPreservesIndependentElementsAndUndo() {
        val editor = PdfEditorState()
        editor.addTextBlock()
        val original = editor.page
        editor.duplicatePage()
        val duplicate = editor.page
        assertNotEquals(original.elements.single().id, duplicate.elements.single().id)
        editor.movePage(0)
        assertEquals(listOf(duplicate, original), editor.draft.pages)
        editor.undo()
        assertEquals(listOf(original, duplicate), editor.draft.pages)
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
