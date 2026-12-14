package com.enjale.docly.ui.pdf

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintJob
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PDF_MIME_TYPE
import com.enjale.docly.engine.pdf.PdfExport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.EmptyCoroutineContext

internal tailrec fun Context.previewActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.previewActivity()
    else -> null
}

internal suspend fun sharePreviewPdf(context: Context, export: PdfExport) {
    val activity = context.previewActivity() ?: throw IOException("No preview activity")
    val copy = stagePreview(activity, export.file, "preview-share")
    try {
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.preview-files", copy, export.suggestedName)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = PDF_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(activity.contentResolver, export.suggestedName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(Intent.createChooser(share, activity.getString(R.string.pdf_preview_share)))
    } catch (failure: Exception) {
        withContext(NonCancellable + Dispatchers.IO) { copy.delete() }
        throw failure
    }
}

internal suspend fun printPreviewPdf(context: Context, export: PdfExport, pageCount: Int) {
    val activity = context.previewActivity() ?: throw IOException("No preview activity")
    val manager = activity.getSystemService(PrintManager::class.java) ?: throw IOException("No print service")
    val copy = stagePreview(activity, export.file, "preview-print")
    val adapter = PreviewPrintAdapter(copy, export.suggestedName, pageCount, activity.getString(R.string.pdf_preview_print_failed))
    try {
        val job: PrintJob? = manager.print(export.suggestedName, adapter, null)
        if (job == null) throw IOException("Print job unavailable")
    } catch (failure: Exception) {
        adapter.onFinish()
        throw failure
    }
}

private suspend fun stagePreview(context: Context, source: File, directoryName: String): File {
    var pending: File? = null
    return try {
        val staged = withContext(Dispatchers.IO) {
            val directory = File(context.cacheDir, directoryName)
            if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create preview cache")
            val cutoff = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(24)
            directory.listFiles()?.forEach { if (it.isFile && it.lastModified() < cutoff) it.delete() }
            File.createTempFile("dockly-", ".pdf", directory).also { copy ->
                pending = copy
                source.inputStream().buffered().use { input ->
                    copy.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val size = input.read(buffer)
                            if (size < 0) break
                            output.write(buffer, 0, size)
                        }
                    }
                }
            }
        }
        pending = null
        staged
    } finally {
        pending?.let { copy -> withContext(NonCancellable + Dispatchers.IO) { copy.delete() } }
    }
}

private class PreviewPrintAdapter(
    private val document: File,
    private val name: String,
    private val count: Int,
    private val errorMessage: String
) : PrintDocumentAdapter() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onLayout(
        oldAttributes: PrintAttributes?, newAttributes: PrintAttributes?, cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback, extras: Bundle?
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
        } else {
            val info = PrintDocumentInfo.Builder(name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(count).build()
            callback.onLayoutFinished(info, oldAttributes != newAttributes)
        }
    }

    override fun onWrite(
        pages: Array<out PageRange>, destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal, callback: WriteResultCallback
    ) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    ParcelFileDescriptor.AutoCloseOutputStream(destination).buffered().use { output ->
                        document.inputStream().buffered().use { input ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (!cancellationSignal.isCanceled) {
                                currentCoroutineContext().ensureActive()
                                val size = input.read(buffer)
                                if (size < 0) break
                                output.write(buffer, 0, size)
                            }
                        }
                    }
                }
                if (cancellationSignal.isCanceled) callback.onWriteCancelled()
                else callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES)) // The print spooler applies the selected range.
            } catch (error: CancellationException) {
                callback.onWriteCancelled()
                throw error
            } catch (_: IOException) {
                if (cancellationSignal.isCanceled) callback.onWriteCancelled() else callback.onWriteFailed(errorMessage)
            } finally {
                runCatching { destination.close() }
            }
        }
    }

    override fun onFinish() {
        scope.cancel()
        Dispatchers.IO.dispatch(EmptyCoroutineContext) { document.delete() }
    }
}
