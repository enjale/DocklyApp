package com.enjale.docly.engine.api

import java.io.InputStream

/** Platform-neutral boundary for future document engines. */
interface DocumentEngine {
    fun supports(format: DocumentFormat): Boolean
    fun open(source: InputStream): RenderedDocument
}

enum class DocumentFormat { PDF, DOC, DOCX, XLS, XLSX, PPT, PPTX, ODT, ODS, ODP, TXT, CSV }

data class RenderedDocument(val pageCount: Int, val pages: Sequence<RenderedPage>)
data class RenderedPage(val width: Int, val height: Int)
