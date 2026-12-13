package com.enjale.docly.ui.pdf

import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfFont
import com.enjale.docly.engine.pdf.PdfInk

internal val PdfFont.label: Int
    get() = when (this) {
        PdfFont.Sans -> R.string.pdf_tools_sans
        PdfFont.Serif -> R.string.pdf_tools_serif
        PdfFont.Mono -> R.string.pdf_tools_mono
    }

internal val PdfInk.label: Int
    get() = when (this) {
        PdfInk.Black -> R.string.pdf_tools_ink_black
        PdfInk.Gray -> R.string.pdf_tools_ink_gray
        PdfInk.Blue -> R.string.pdf_tools_ink_blue
        PdfInk.Green -> R.string.pdf_tools_ink_green
        PdfInk.Red -> R.string.pdf_tools_ink_red
        PdfInk.Purple -> R.string.pdf_tools_ink_purple
        PdfInk.Pink -> R.string.pdf_tools_ink_pink
        PdfInk.Orange -> R.string.pdf_tools_ink_orange
        PdfInk.White -> R.string.pdf_tools_ink_white
        PdfInk.Lavender -> R.string.pdf_editor_lavender
        PdfInk.Periwinkle -> R.string.pdf_editor_periwinkle
    }
