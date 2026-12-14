package com.enjale.docly.engine.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import com.enjale.docly.engine.office.OfficePdfEngine
import com.enjale.docly.engine.office.LibreOfficePdfEngine
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException
import kotlin.math.ceil
import kotlin.math.sqrt

internal class AndroidPdfToolsEngine(context: Context) : PdfToolsEngine {
    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver
    private val officeEngine: OfficePdfEngine = LibreOfficePdfEngine(appContext)

    override suspend fun prepare(request: PdfToolRequest): PdfExport {
        val file = File.createTempFile("dockly-export-", ".pdf", appContext.cacheDir)
        try {
            return when (request) {
                is PdfToolRequest.Create -> {
                    val images = request.draft.pages.flatMap { it.elements.filterIsInstance<PdfElement.Image>() }
                    val uris = images.map { it.uri }.toSet()
                    writeDraft(file, request.draft, uris)
                    PdfExport(file, request.baseName, uris)
                }
                is PdfToolRequest.ConvertOffice -> {
                    val name = officeEngine.convert(request.source, file)
                    PdfExport(file, name, setOf(request.source), fromOffice = true)
                }
            }
        } catch (failure: Throwable) {
            file.delete()
            throw failure
        }
    }

    override suspend fun save(export: PdfExport, destination: Uri) {
        if (export.sources.any { isSameDocument(it, destination) }) {
            throw IOException("Destination matches a source document")
        }
        export.file.inputStream().use { input ->
            val output = resolver.openOutputStream(destination, "wt")
                ?: throw IOException("Cannot open the destination")
            output.use {
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                }
            }
        }
    }

    override fun previewInfo(export: PdfExport): PdfPreviewInfo =
        openPreview(export).use { PdfPreviewInfo(it.pageCount, export.file.length()) }

    override fun preview(export: PdfExport, index: Int, maxEdge: Int): Bitmap =
        openPreview(export).use { renderer ->
            renderer.openPage(index).use { page ->
                val scale = minOf(2f, maxEdge.toFloat() / maxOf(page.width, page.height))
                val width = ceil(page.width.toDouble() * scale).toInt().coerceAtLeast(1)
                val height = ceil(page.height.toDouble() * scale).toInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                try {
                    bitmap.eraseColor(Color.WHITE)
                    val matrix = Matrix().apply { setScale(scale, scale) }
                    page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                } catch (failure: Throwable) {
                    bitmap.recycle()
                    throw failure
                }
            }
        }

    private fun openPreview(export: PdfExport): PdfRenderer {
        val descriptor = ParcelFileDescriptor.open(export.file, ParcelFileDescriptor.MODE_READ_ONLY)
        return try {
            PdfRenderer(descriptor)
        } catch (failure: Throwable) {
            runCatching { descriptor.close() }
            throw failure
        }
    }

    override fun editorImage(uri: Uri): Bitmap = readImage(uri, 512)

    private fun isSameDocument(source: Uri, destination: Uri): Boolean =
        source == destination || (
            source.authority == destination.authority &&
                DocumentsContract.isDocumentUri(appContext, source) &&
                DocumentsContract.isDocumentUri(appContext, destination) &&
                DocumentsContract.getDocumentId(source) == DocumentsContract.getDocumentId(destination)
            )

    private suspend fun writeDraft(file: File, draft: PdfDraft, images: Set<Uri>) {
        val bitmaps = mutableMapOf<Uri, Bitmap>()
        try {
            val edge = minOf(2000, sqrt(8_000_000.0 / images.size.coerceAtLeast(1)).toInt())
            for (uri in images) {
                currentCoroutineContext().ensureActive()
                bitmaps[uri] = readImage(uri, edge)
            }
            writePdf(file) {
                for (page in draft.pages) {
                    currentCoroutineContext().ensureActive()
                    val orientation = page.orientation
                    page(orientation) { canvas ->
                        page.elements.forEach { element ->
                            when (element) {
                                is PdfElement.Image -> {
                                    canvas.drawDraftImage(bitmaps.getValue(element.uri), element.visibleFrame.rect(orientation), element)
                                }
                                is PdfElement.Text -> if (element.value.isNotBlank()) canvas.drawDraftText(element, orientation)
                                is PdfElement.Shape -> canvas.drawDraftShape(element, element.frame.rect(orientation))
                            }
                        }
                    }
                }
            }
            appendDraftLinks(file, draft.pages.map { page ->
                val orientation = page.orientation
                page.elements.filterIsInstance<PdfElement.Text>().mapNotNull { element ->
                    element.linkUrl?.let { address ->
                        val rect = element.frame.rect(orientation)
                        val top = orientation.height - rect.top
                        val bottom = top - draftTextLayout(element, orientation).height
                        PdfPageLink(rect.left, bottom, rect.right, top, address)
                    }
                }
            })
        } finally {
            bitmaps.values.forEach { it.recycle() }
        }
    }

    private fun Canvas.drawDraftText(element: PdfElement.Text, orientation: PdfPageOrientation) {
        val rect = element.frame.rect(orientation)
        val layout = draftTextLayout(element, orientation)
        if (layout.height > orientation.height - rect.top) throw PdfToolException(PdfToolError.TextOverflow)
        val saved = save()
        translate(rect.left, rect.top)
        try {
            layout.draw(this)
        } finally {
            restoreToCount(saved)
        }
    }

    private fun readImage(uri: Uri, maxEdge: Int): Bitmap {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            val edge = maxOf(options.outWidth, options.outHeight)
            if (edge <= 0 || options.outMimeType !in listOf("image/jpeg", "image/png")) {
                throw PdfToolException(PdfToolError.InvalidImage)
            }
            val orientation = if (options.outMimeType == "image/jpeg") {
                resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
            } else {
                ExifInterface.ORIENTATION_NORMAL
            }
            options.inJustDecodeBounds = false
            options.inSampleSize = 1
            while (ceil(edge.toDouble() / options.inSampleSize) > maxEdge) options.inSampleSize *= 2
            val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: throw PdfToolException(PdfToolError.InvalidImage)
            val transform = orientationMatrix(orientation)
            if (transform.isIdentity) return bitmap
            try {
                return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
                    .also { if (it !== bitmap) bitmap.recycle() }
            } catch (failure: Throwable) {
                bitmap.recycle()
                throw failure
            }
        } catch (error: PdfToolException) {
            throw error
        } catch (error: IOException) {
            throw PdfToolException(PdfToolError.InvalidImage, error)
        }
    }

    private fun orientationMatrix(orientation: Int) = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(270f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                setRotate(90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                setRotate(-90f)
                postScale(-1f, 1f)
            }
        }
    }
}
