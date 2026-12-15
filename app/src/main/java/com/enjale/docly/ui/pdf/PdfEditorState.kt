package com.enjale.docly.ui.pdf

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import com.enjale.docly.engine.pdf.MAX_DRAFT_IMAGES
import com.enjale.docly.engine.pdf.MAX_DRAFT_PAGES
import com.enjale.docly.engine.pdf.MAX_BLOCK_TEXT
import com.enjale.docly.engine.pdf.PdfDraft
import com.enjale.docly.engine.pdf.PdfDraftPage
import com.enjale.docly.engine.pdf.PdfElement
import com.enjale.docly.engine.pdf.PdfFrame
import com.enjale.docly.engine.pdf.PdfCrop
import com.enjale.docly.engine.pdf.PdfPageOrientation
import com.enjale.docly.engine.pdf.PdfTextStyle
import com.enjale.docly.engine.pdf.draftTextLayout
import com.enjale.docly.engine.pdf.pdfDocumentBaseName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal class PdfEditorState {
    var draft by mutableStateOf(PdfDraft())
        private set
    var documentName by mutableStateOf<String?>(null)
        private set
    var pageIndex by mutableIntStateOf(0)
        private set
    var selectedId by mutableStateOf<Long?>(null)
        private set
    var editingTextId by mutableStateOf<Long?>(null)
        private set
    var editingImage by mutableStateOf<PdfElement.Image?>(null)
    var defaultTextStyle by mutableStateOf(PdfTextStyle(size = 24))
    private var nextId = 1L
    private data class Snapshot(val draft: PdfDraft, val page: Int, val selection: Long?)
    private data class GestureFrame(val id: Long, val page: Int, val frame: PdfFrame)
    private val past = ArrayDeque<Snapshot>()
    private val future = ArrayDeque<Snapshot>()
    private var gesture by mutableStateOf<GestureFrame?>(null)
    val isManipulating by derivedStateOf(structuralEqualityPolicy()) { gesture != null }
    private var typedInSession = false
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    val page: PdfDraftPage get() = draft.pages[pageIndex]
    val documentOrientation: PdfPageOrientation? get() =
        page.orientation.takeIf { orientation -> draft.pages.all { it.orientation == orientation } }
    val selected: PdfElement? get() = page.elements.firstOrNull { it.id == selectedId }
    private val imageCount: Int get() = draft.pages.sumOf { page -> page.elements.count { it is PdfElement.Image } }
    val canAddImage: Boolean get() = imageCount < MAX_DRAFT_IMAGES
    val canDuplicatePage: Boolean get() =
        draft.pages.size < MAX_DRAFT_PAGES && imageCount + page.elements.count { it is PdfElement.Image } <= MAX_DRAFT_IMAGES
    val hasContent: Boolean get() = documentName != null || draft.pages.any {
        it.elements.isNotEmpty() || it.orientation != PdfPageOrientation.Portrait
    }

    fun renameDocument(name: String) {
        documentName = pdfDocumentBaseName(name)
    }

    fun select(id: Long?) {
        if (editingTextId != id) finishText()
        selectedId = id
    }

    fun goTo(index: Int) {
        gesture = null
        pageIndex = index.coerceIn(draft.pages.indices)
        select(null)
    }

    fun addPage() {
        if (draft.pages.size >= MAX_DRAFT_PAGES) return
        update(PdfDraft(draft.pages + PdfDraftPage(orientation = page.orientation)))
        goTo(draft.pages.lastIndex)
    }

    fun deletePage() {
        if (draft.pages.size == 1) return
        update(PdfDraft(draft.pages.filterIndexed { index, _ -> index != pageIndex }))
        goTo(pageIndex)
    }

    fun duplicatePage() {
        if (!canDuplicatePage) return
        val copy = page.copy(elements = page.elements.map {
            when (it) {
                is PdfElement.Image -> it.copy(id = nextId++)
                is PdfElement.Shape -> it.copy(id = nextId++)
                is PdfElement.Text -> it.copy(id = nextId++)
            }
        })
        val position = pageIndex + 1
        val pages = draft.pages.toMutableList().apply { add(position, copy) }
        update(PdfDraft(pages))
        goTo(position)
    }

    fun movePage(source: Int, destination: Int) {
        if (source !in draft.pages.indices || destination !in draft.pages.indices || source == destination) return
        val activePage = when {
            pageIndex == source -> destination
            source < pageIndex && pageIndex <= destination -> pageIndex - 1
            destination <= pageIndex && pageIndex < source -> pageIndex + 1
            else -> pageIndex
        }
        val pages = draft.pages.toMutableList()
        pages.add(destination, pages.removeAt(source))
        finishText()
        gesture = null
        update(PdfDraft(pages))
        pageIndex = activePage
    }

    suspend fun setDocumentOrientation(orientation: PdfPageOrientation) {
        while (true) {
            val before = draft
            if (before.pages.all { it.orientation == orientation }) return
            val pages = withContext(Dispatchers.Default) {
                val context = currentCoroutineContext()
                before.pages.map { page ->
                    context.ensureActive()
                    if (page.orientation == orientation) page else page.copy(
                        orientation = orientation,
                        elements = page.elements.map { element ->
                            context.ensureActive()
                            when (element) {
                                is PdfElement.Text -> if (element.value.isEmpty()) element else element.fitText(orientation)
                                is PdfElement.Shape -> element.copy(frame = element.frame.fitToPage(page.orientation, orientation))
                                is PdfElement.Image -> element.copy(frame = element.frame.fitToPage(page.orientation, orientation))
                            }
                        }
                    )
                }
            }
            // Reapply to the latest draft if a page was edited while its layout was being calculated.
            endGesture()
            if (draft !== before) continue
            finishText()
            update(PdfDraft(pages))
            return
        }
    }

    fun newText(): PdfElement.Text {
        val count = page.elements.count { it is PdfElement.Text }
        return PdfElement.Text(nextId++, style = defaultTextStyle,
            frame = PdfFrame(0.06f, 0.06f + count % 8 * 0.10f, 0.88f, 0.12f))
    }

    fun addImage(uri: Uri) {
        if (canAddImage) put(PdfElement.Image(nextId++, uri))
    }

    fun replaceImage(id: Long, uri: Uri) {
        val image = page.elements.firstOrNull { it.id == id } as? PdfElement.Image ?: return
        put(image.copy(uri = uri, rotation = 0, crop = PdfCrop()))
    }

    fun insertShape(shape: PdfElement.Shape) = put(shape.copy(id = nextId++))

    fun addTextBlock() = put(newText())

    fun editText(id: Long) {
        if (page.elements.none { it.id == id && it is PdfElement.Text }) return
        select(id)
        editingTextId = id
    }

    fun finishText() {
        editingTextId = null
        typedInSession = false
    }

    fun typeText(id: Long, input: String) {
        val current = selected as? PdfElement.Text ?: return
        if (id != editingTextId || current.id != id) return
        val value = input.take(MAX_BLOCK_TEXT)
        if (current.value == value) return
        putText(current.copy(value = value), typing = true)
        typedInSession = true
    }

    fun putText(element: PdfElement.Text, typing: Boolean = false) {
        put(element.fitText(page.orientation), typing)
    }

    private fun PdfElement.Text.fitText(orientation: PdfPageOrientation): PdfElement.Text {
        val height = (draftTextLayout(this, orientation).height.toFloat() / orientation.height).coerceIn(0.035f, 1f)
        return copy(frame = frame.copy(height = height, y = frame.y.coerceAtMost(1f - height)))
    }

    fun put(element: PdfElement) = put(element, typing = false)

    private fun put(element: PdfElement, typing: Boolean) {
        val elements = page.elements
        replaceElements(
            if (elements.none { it.id == element.id }) elements + element
            else elements.map { if (it.id == element.id) element else it },
            typing
        )
        select(element.id)
    }

    fun deleteElement(id: Long) {
        replaceElements(page.elements.filter { it.id != id })
        select(null)
    }

    fun move(id: Long, dx: Float, dy: Float) {
        val element = page.elements.firstOrNull { it.id == id } ?: return
        if (element is PdfElement.Image && element.fillPage) return
        val frame = previewFrame(id) ?: element.frame
        updateFrame(element, frame.move(dx, dy))
    }

    fun resize(id: Long, dx: Float, dy: Float, left: Boolean, top: Boolean) {
        val element = page.elements.firstOrNull { it.id == id } ?: return
        if (element is PdfElement.Image && element.fillPage) return
        val frame = previewFrame(id) ?: element.frame
        val updated = when (element) {
            is PdfElement.Image -> frame.resizeCorner(dx, dy, left, top, element.aspectLocked)
            is PdfElement.Shape -> frame.resizeCorner(dx, dy, left, top, false)
            is PdfElement.Text -> if (dx == 0f) return else
                frame.resizeCorner(dx, 0f, left, false, false).copy(height = frame.height)
        }
        updateFrame(element, updated)
    }

    fun toggleFullPage(image: PdfElement.Image) {
        val replacement = image.copy(fillPage = !image.fillPage)
        if (replacement.fillPage) {
            replaceElements(listOf(replacement) + page.elements.filter { it.id != image.id })
            select(image.id)
        } else {
            put(replacement)
        }
    }

    fun reset() {
        start(PdfDraft())
    }

    fun start(initial: PdfDraft) {
        draft = initial
        documentName = null
        nextId = (initial.pages.flatMap { it.elements }.maxOfOrNull { it.id } ?: 0L) + 1L
        finishText()
        editingImage = null
        defaultTextStyle = PdfTextStyle(size = 24)
        past.clear()
        future.clear()
        gesture = null
        refreshHistory()
        goTo(0)
    }

    fun reorder(id: Long, destination: Int) {
        val list = page.elements.toMutableList()
        val current = list.indexOfFirst { it.id == id }
        if (current < 0) return
        val target = destination.coerceIn(list.indices)
        if (target == current) return
        val element = list.removeAt(current)
        list.add(target, element)
        replaceElements(list)
    }

    fun beginGesture(id: Long) {
        val element = page.elements.firstOrNull { it.id == id } ?: return
        if (element is PdfElement.Image && element.fillPage) return
        gesture = GestureFrame(id, pageIndex, element.frame)
    }

    // Read from a graphics layer during a drag so pointer updates never publish a new draft.
    fun previewFrame(id: Long): PdfFrame? = gesture?.takeIf { it.id == id }?.frame

    fun cancelGesture() {
        gesture = null
    }

    fun endGesture() {
        val finished = gesture ?: return
        gesture = null
        if (finished.page != pageIndex) return
        val element = page.elements.firstOrNull { it.id == finished.id } ?: return
        if (finished.frame != element.frame) commitFrame(element, finished.frame)
    }

    private fun updateFrame(element: PdfElement, frame: PdfFrame) {
        val pending = gesture
        if (pending != null && pending.id == element.id && pending.page == pageIndex) {
            gesture = pending.copy(frame = frame)
        } else {
            commitFrame(element, frame)
        }
    }

    private fun commitFrame(element: PdfElement, frame: PdfFrame) {
        when (element) {
            is PdfElement.Image -> put(element.copy(frame = frame))
            is PdfElement.Shape -> put(element.copy(frame = frame))
            is PdfElement.Text -> {
                val updated = element.copy(frame = frame)
                if (frame.width == element.frame.width) put(updated) else putText(updated)
            }
        }
    }

    fun undo() {
        val restore = past.removeLastOrNull() ?: return
        future.addLast(snapshot())
        restore(restore)
    }

    fun redo() {
        val restore = future.removeLastOrNull() ?: return
        past.addLast(snapshot())
        restore(restore)
    }

    private fun snapshot() = Snapshot(draft, pageIndex, selectedId)

    private fun restore(snapshot: Snapshot) {
        gesture = null
        finishText()
        draft = snapshot.draft
        pageIndex = snapshot.page
        selectedId = snapshot.selection
        refreshHistory()
    }

    private fun update(value: PdfDraft, typing: Boolean = false) {
        if (draft == value) return
        if (!typing || !typedInSession) record(snapshot())
        if (!typing) typedInSession = false
        draft = value
    }

    private fun record(before: Snapshot) {
        if (past.size >= 60) past.removeFirst()
        past.addLast(before)
        future.clear()
        refreshHistory()
    }

    private fun refreshHistory() {
        canUndo = past.isNotEmpty()
        canRedo = future.isNotEmpty()
    }

    private fun replaceElements(elements: List<PdfElement>, typing: Boolean = false) {
        replacePage(page.copy(elements = elements), typing)
    }

    private fun replacePage(replacement: PdfDraftPage, typing: Boolean = false) {
        update(PdfDraft(draft.pages.mapIndexed { index, page ->
            if (index == pageIndex) replacement else page
        }), typing)
    }
}
