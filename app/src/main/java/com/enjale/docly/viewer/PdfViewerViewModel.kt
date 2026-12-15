package com.enjale.docly.viewer

import android.app.Application
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.enjale.docly.engine.pdf.openPdfRenderer
import com.enjale.docly.engine.pdf.renderBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.EmptyCoroutineContext

internal class PdfViewerViewModel(private val application: Application) : AndroidViewModel(application) {
    sealed interface State {
        data object Loading : State
        data class Ready(val pageCount: Int, val renderer: PdfRenderer) : State
        data class Error(val message: String) : State
    }

    // PdfRenderer can only have one page open at a time. Keep rendering and closing on the same queue.
    private val pdfDispatcher = Dispatchers.IO.limitedParallelism(1)
    private var loadJob: Job? = null
    var state by mutableStateOf<State?>(null)
        private set

    fun open(uri: Uri) {
        close()
        state = State.Loading
        loadJob = viewModelScope.launch {
            var pending: PdfRenderer? = null
            try {
                val document = withContext(pdfDispatcher) {
                    val descriptor = application.contentResolver.openFileDescriptor(uri, "r")
                        ?: throw IOException("File unavailable")
                    val renderer = openPdfRenderer(descriptor).also { pending = it }
                    State.Ready(renderer.pageCount, renderer)
                }
                state = document
                pending = null
            } catch (error: CancellationException) {
                throw error
            } catch (_: SecurityException) {
                state = State.Error("This PDF is password-protected or unsupported.")
            } catch (_: Exception) {
                state = State.Error("Could not open this document.")
            } finally {
                pending?.let { renderer -> withContext(NonCancellable + pdfDispatcher) { renderer.close() } }
            }
        }
    }

    suspend fun renderPage(document: State.Ready, index: Int, maxWidth: Int, maxHeight: Int): Bitmap {
        var pending: Bitmap? = null
        try {
            val bitmap = withContext(pdfDispatcher) {
                document.renderer.openPage(index).use { page ->
                    val scale = minOf(2f, maxWidth.toFloat() / page.width, maxHeight.toFloat() / page.height)
                    page.renderBitmap((page.width * scale).toInt(), (page.height * scale).toInt())
                        .also { pending = it }
                }
            }
            pending = null
            return bitmap
        } finally {
            pending?.recycle()
        }
    }

    fun close() {
        loadJob?.cancel()
        loadJob = null
        val document = state as? State.Ready
        state = null
        if (document != null) {
            pdfDispatcher.dispatch(EmptyCoroutineContext) { document.renderer.close() }
        }
    }

    override fun onCleared() {
        close()
        super.onCleared()
    }
}
