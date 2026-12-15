package com.enjale.docly.engine.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor

internal fun openPdfRenderer(descriptor: ParcelFileDescriptor): PdfRenderer = try {
    PdfRenderer(descriptor)
} catch (failure: Throwable) {
    runCatching { descriptor.close() }
    throw failure
}

internal fun PdfRenderer.Page.renderBitmap(width: Int, height: Int, transform: Matrix? = null): Bitmap {
    val bitmap = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    try {
        bitmap.eraseColor(Color.WHITE)
        render(bitmap, null, transform, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return bitmap
    } catch (failure: Throwable) {
        bitmap.recycle()
        throw failure
    }
}
