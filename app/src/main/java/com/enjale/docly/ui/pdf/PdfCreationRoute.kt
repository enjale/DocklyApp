package com.enjale.docly.ui.pdf

internal enum class PdfCreationRoute {
    Tools, Start, Templates, EditorFromStart, EditorFromTemplates;

    val isEditor: Boolean get() = this == EditorFromStart || this == EditorFromTemplates

    fun enterEditor(): PdfCreationRoute = if (this == Templates) EditorFromTemplates else EditorFromStart

    fun back(): PdfCreationRoute = when (this) {
        EditorFromStart, Templates -> Start
        EditorFromTemplates -> Templates
        Start, Tools -> Tools
    }
}
