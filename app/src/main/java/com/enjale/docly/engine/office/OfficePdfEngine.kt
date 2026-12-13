package com.enjale.docly.engine.office

import android.net.Uri
import java.io.File

internal interface OfficePdfEngine {
    suspend fun convert(source: Uri, output: File): String
}

internal enum class OfficeInput(val extension: String, val mimeType: String, val mainPart: String) {
    Word("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "word/document.xml"),
    Excel("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xl/workbook.xml"),
    PowerPoint("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "ppt/presentation.xml");

    val sourceName: String get() = "input.$extension"
    val contentType: String get() = "$mimeType.main+xml"
}

internal val officeMimeTypes = OfficeInput.entries.map { it.mimeType }.toTypedArray()
