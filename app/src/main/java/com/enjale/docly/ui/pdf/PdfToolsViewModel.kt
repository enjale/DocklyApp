package com.enjale.docly.ui.pdf

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.AndroidPdfToolsEngine
import com.enjale.docly.engine.pdf.PdfExport
import com.enjale.docly.engine.pdf.PdfPreviewInfo
import com.enjale.docly.engine.pdf.PdfToolError
import com.enjale.docly.engine.pdf.PdfToolException
import com.enjale.docly.engine.pdf.PdfToolRequest
import com.enjale.docly.engine.pdf.PdfToolsEngine
import com.enjale.docly.storage.PdfSaveLocations
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.EmptyCoroutineContext

internal class PdfToolsViewModel(application: Application) : AndroidViewModel(application) {
    private val engine: PdfToolsEngine = AndroidPdfToolsEngine(application)
    val saveLocations = PdfSaveLocations(application)
    private val previewDispatcher = Dispatchers.IO.limitedParallelism(2)
    val editor = PdfEditorState()

    sealed interface State {
        data object Idle : State
        data object Preparing : State
        data class Ready(val export: PdfExport) : State
        data class ChoosingDestination(val export: PdfExport, val saveFailed: Boolean = false) : State
        data class Saving(val export: PdfExport) : State
        data class Saved(val export: PdfExport) : State
        data class Failed(val message: Int) : State
    }

    var state by mutableStateOf<State>(State.Idle)
        private set

    fun prepare(request: PdfToolRequest) {
        if (state != State.Idle) return
        state = State.Preparing
        viewModelScope.launch {
            var staged: PdfExport? = null
            try {
                val export = withContext(Dispatchers.IO) { engine.prepare(request).also { staged = it } }
                state = State.Ready(export)
                staged = null
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                state = State.Failed(error.messageResource())
            } finally {
                withContext(NonCancellable + Dispatchers.IO) { staged?.file?.delete() }
            }
        }
    }

    fun chooseDestination() {
        val ready = state as? State.Ready ?: return
        state = State.ChoosingDestination(ready.export)
    }

    fun cancelSave() {
        val choosing = state as? State.ChoosingDestination ?: return
        state = State.Ready(choosing.export)
    }

    fun resumeFolderSelection() {
        val saved = state as? State.Saved ?: return
        state = State.ChoosingDestination(saved.export)
    }

    fun saveInFolder(folder: String, name: String) {
        val pending = state as? State.ChoosingDestination ?: return
        val export = pending.export
        state = State.Saving(export)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    saveLocations.writeNewPdf(folder, name) { destination -> engine.save(export, destination) }
                }
                state = State.Saved(export)
            } catch (error: CancellationException) {
                withContext(NonCancellable + Dispatchers.IO) { export.file.delete() }
                throw error
            } catch (_: Exception) {
                state = State.ChoosingDestination(export, saveFailed = true)
            }
        }
    }

    fun dismiss() {
        when (val current = state) {
            is State.Ready -> discard(current.export)
            is State.Saved -> discard(current.export)
            is State.Failed -> Unit
            else -> return
        }
        state = State.Idle
    }

    suspend fun previewInfo(export: PdfExport): PdfPreviewInfo =
        withContext(previewDispatcher) { engine.previewInfo(export) }

    suspend fun preview(export: PdfExport, page: Int, maxEdge: Int): Bitmap {
        var pending: Bitmap? = null
        try {
            val bitmap = withContext(previewDispatcher) { engine.preview(export, page, maxEdge).also { pending = it } }
            pending = null
            return bitmap
        } finally {
            pending?.recycle()
        }
    }

    suspend fun editorImage(uri: Uri): Bitmap = withContext(Dispatchers.IO) { engine.editorImage(uri) }

    override fun onCleared() {
        when (val current = state) {
            is State.Ready -> discard(current.export)
            is State.ChoosingDestination -> discard(current.export)
            is State.Saved -> discard(current.export)
            else -> Unit
        }
        super.onCleared()
    }

    private fun discard(export: PdfExport) {
        Dispatchers.IO.dispatch(EmptyCoroutineContext) { export.file.delete() }
    }

    private fun Exception.messageResource(): Int =
        when ((this as? PdfToolException)?.error) {
            PdfToolError.InvalidImage -> R.string.pdf_tools_invalid_image
            PdfToolError.TextOverflow -> R.string.pdf_tools_text_overflow
            PdfToolError.UnsupportedOffice -> R.string.pdf_tools_office_unsupported
            PdfToolError.InvalidOffice -> R.string.pdf_tools_office_invalid
            PdfToolError.OfficeTooLarge -> R.string.pdf_tools_office_large
            PdfToolError.OfficeEngineUnavailable -> R.string.pdf_tools_office_engine_unavailable
            PdfToolError.OfficeConversionFailed -> R.string.pdf_tools_office_conversion_failed
            null -> R.string.pdf_tools_prepare_failed
        }
}
