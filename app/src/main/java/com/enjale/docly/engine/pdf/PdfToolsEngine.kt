package com.enjale.docly.engine.pdf

import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.io.IOException
import java.io.OutputStream

internal interface PdfToolsEngine {
    suspend fun prepare(request: PdfToolRequest): PdfExport
    suspend fun save(export: PdfExport, destination: OutputStream)
    fun previewInfo(export: PdfExport): PdfPreviewInfo
    fun preview(export: PdfExport, index: Int, maxEdge: Int): Bitmap
    fun editorImage(uri: Uri): Bitmap
}

internal sealed interface PdfToolRequest {
    data class Create(val draft: PdfDraft, val baseName: String) : PdfToolRequest
    data class ConvertOffice(val source: Uri) : PdfToolRequest
}

internal data class PdfExport(
    val file: File,
    val baseName: String,
    val fromOffice: Boolean = false
) {
    val suggestedName: String get() = "$baseName.pdf"
}

internal data class PdfPreviewInfo(val pageCount: Int, val sizeBytes: Long)

internal enum class PdfToolError {
    InvalidImage, TextOverflow, UnsupportedOffice, InvalidOffice, OfficeTooLarge,
    OfficeEngineUnavailable, OfficeConversionFailed
}

internal class PdfToolException(val error: PdfToolError, cause: Throwable? = null) : IOException(cause)

internal const val PDF_MIME_TYPE = "application/pdf"

internal const val MAX_PDF_BASE_NAME_LENGTH = 80

internal fun pdfDocumentBaseName(input: String): String? {
    var name = input.trim()
    while (name.endsWith(".pdf", ignoreCase = true)) {
        name = name.dropLast(4).trimEnd()
    }
    return buildString {
        for (character in name) {
            if (!character.isISOControl()) append(if (character in "\\/:*?\"<>|") '_' else character)
        }
    }.trim { it.isWhitespace() || it == '.' }
        .take(MAX_PDF_BASE_NAME_LENGTH).dropLastWhile { it.isHighSurrogate() }
        .trimEnd { it.isWhitespace() || it == '.' }.ifEmpty { null }
}
