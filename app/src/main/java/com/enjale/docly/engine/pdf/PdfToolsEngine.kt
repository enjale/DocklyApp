package com.enjale.docly.engine.pdf

import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.io.IOException

internal interface PdfToolsEngine {
    suspend fun prepare(request: PdfToolRequest): PdfExport
    suspend fun save(export: PdfExport, destination: Uri)
    fun preview(export: PdfExport, index: Int): PdfPreview
    fun editorImage(uri: Uri): Bitmap
}

internal sealed interface PdfToolRequest {
    data class Create(val draft: PdfDraft) : PdfToolRequest
    data class ConvertOffice(val source: Uri) : PdfToolRequest
}

internal data class PdfExport(
    val file: File,
    val baseName: String,
    val sources: Set<Uri>,
    val fromOffice: Boolean = false
) {
    val suggestedName: String get() = "$baseName.pdf"
}

internal data class PdfPreview(val bitmap: Bitmap, val pageCount: Int)

internal enum class PdfToolError {
    InvalidImage, TextOverflow, UnsupportedOffice, InvalidOffice, OfficeTooLarge,
    OfficeEngineUnavailable, OfficeConversionFailed
}

internal class PdfToolException(val error: PdfToolError, cause: Throwable? = null) : IOException(cause)

internal const val PDF_MIME_TYPE = "application/pdf"
