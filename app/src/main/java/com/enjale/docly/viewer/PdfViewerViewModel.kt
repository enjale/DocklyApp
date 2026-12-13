package com.enjale.docly.viewer

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PdfViewerViewModel(app: Application) : AndroidViewModel(app) {
    sealed interface State { data object Loading : State; data class Ready(val pages: Int, val bitmaps: List<Bitmap>) : State; data class Error(val message: String) : State }
    var state by androidx.compose.runtime.mutableStateOf<State?>(null); private set
    var title by androidx.compose.runtime.mutableStateOf<String?>(null); private set
    private var descriptor: ParcelFileDescriptor? = null
    fun open(uri: Uri) { state = State.Loading; viewModelScope.launch { state = try { withContext(Dispatchers.IO) { render(uri) } } catch (e: SecurityException) { State.Error("This PDF is password-protected or unsupported.") } catch (e: Exception) { State.Error("Could not open this document.") } } }
    private fun render(uri: Uri): State {
        descriptor?.close()
        descriptor = getApplication<Application>().contentResolver.openFileDescriptor(uri, "r") ?: error("File unavailable")
        val renderer = PdfRenderer(descriptor!!)
        return try {
            val count = renderer.pageCount
            val images = buildList {
                for (i in 0 until count) renderer.openPage(i).use { page ->
                    val scale = minOf(2f, 1200f / page.width)
                    val bitmap = Bitmap.createBitmap((page.width * scale).toInt(), (page.height * scale).toInt(), Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    add(bitmap)
                }
            }
            State.Ready(count, images)
        } finally {
            renderer.close()
            descriptor = null
        }
    }
    override fun onCleared() { descriptor?.close(); descriptor = null; (state as? State.Ready)?.bitmaps?.forEach { it.recycle() } }
}
