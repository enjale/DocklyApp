package com.enjale.docly.engine.pdf

import android.net.Uri

internal const val PDF_PAGE_WIDTH = 595
internal const val PDF_PAGE_HEIGHT = 842
internal const val MAX_DRAFT_PAGES = 30
internal const val MAX_DRAFT_IMAGES = 30
internal const val MAX_BLOCK_TEXT = 4_000

internal data class PdfDraft(val pages: List<PdfDraftPage> = listOf(PdfDraftPage()))

internal data class PdfDraftPage(
    val elements: List<PdfElement> = emptyList(),
    val orientation: PdfPageOrientation = PdfPageOrientation.Portrait
)

internal enum class PdfPageOrientation(val width: Int, val height: Int) {
    Portrait(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT),
    Landscape(PDF_PAGE_HEIGHT, PDF_PAGE_WIDTH);

    val aspectRatio: Float get() = width.toFloat() / height
}

internal enum class PdfFont(val androidFamily: String) {
    Sans("sans-serif"), Serif("serif"), Mono("monospace")
}

internal data class PdfTextStyle(
    val font: PdfFont = PdfFont.Sans,
    val size: Int = 16,
    val color: PdfInk = PdfInk.Black,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val alignment: PdfAlignment = PdfAlignment.Left,
    val list: PdfList = PdfList.None,
    val customColor: Int? = null
)

internal enum class PdfAlignment { Left, Center, Right, Justified }
internal enum class PdfList { None, Bulleted, Numbered }
internal enum class PdfShape { Rectangle, Oval, Line, Triangle, Diamond, Star, Wave }

internal enum class PdfInk(val argb: Int) {
    Black(0xFF000000.toInt()),
    Gray(0xFF454D5D.toInt()),
    Blue(0xFF174EA6.toInt()),
    Green(0xFF17653A.toInt()),
    Red(0xFFB3261E.toInt()),
    Purple(0xFF623DA5.toInt()),
    Pink(0xFFD14B8C.toInt()),
    Orange(0xFFD57526.toInt()),
    White(0xFFFFFFFF.toInt()),
    Lavender(0xFFE4E1FF.toInt()),
    Periwinkle(0xFFAAA8F6.toInt())
}

/** Fractions inset from the original image; cropping is non-destructive. */
internal data class PdfCrop(val left: Float = 0f, val top: Float = 0f, val right: Float = 0f, val bottom: Float = 0f)

/** Coordinates and dimensions are fractions of the page. */
internal data class PdfFrame(val x: Float, val y: Float, val width: Float, val height: Float) {
    fun move(dx: Float, dy: Float) =
        copy(x = (x + dx).coerceIn(0f, 1f - width), y = (y + dy).coerceIn(0f, 1f - height))

    fun resize(dw: Float, dh: Float) = copy(
        width = (width + dw).coerceIn(minOf(MIN_SIZE, 1f - x), 1f - x),
        height = (height + dh).coerceIn(minOf(MIN_SIZE, 1f - y), 1f - y)
    )

    fun fitToPage(from: PdfPageOrientation, to: PdfPageOrientation): PdfFrame {
        val targetWidth = width * from.width / to.width
        val targetHeight = height * from.height / to.height
        val scale = 1f / maxOf(1f, targetWidth, targetHeight)
        val fittedWidth = (targetWidth * scale).coerceAtMost(1f)
        val fittedHeight = (targetHeight * scale).coerceAtMost(1f)
        return PdfFrame(x.coerceAtMost(1f - fittedWidth), y.coerceAtMost(1f - fittedHeight), fittedWidth, fittedHeight)
    }

    fun resizeCorner(dx: Float, dy: Float, left: Boolean, top: Boolean, locked: Boolean): PdfFrame {
        val anchorX = if (left) x + width else x
        val anchorY = if (top) y + height else y
        val maxWidth = if (left) anchorX else 1 - anchorX
        val maxHeight = if (top) anchorY else 1 - anchorY
        var newWidth = width + if (left) -dx else dx
        var newHeight = height + if (top) -dy else dy
        if (locked) {
            val limit = minOf(maxWidth / width, maxHeight / height)
            val minimum = minOf(limit, maxOf(MIN_SIZE / width, MIN_SIZE / height))
            val scale = (if (kotlin.math.abs(dx / width) >= kotlin.math.abs(dy / height)) {
                newWidth / width
            } else {
                newHeight / height
            }).coerceIn(minimum, limit)
            newWidth = width * scale
            newHeight = height * scale
        }
        newWidth = newWidth.coerceIn(minOf(MIN_SIZE, maxWidth), maxWidth)
        newHeight = newHeight.coerceIn(minOf(MIN_SIZE, maxHeight), maxHeight)
        return PdfFrame(
            if (left) anchorX - newWidth else x,
            if (top) anchorY - newHeight else y,
            newWidth, newHeight
        )
    }

    companion object {
        const val MIN_SIZE = 0.08f
        val FullPage = PdfFrame(0f, 0f, 1f, 1f)
    }
}

internal sealed interface PdfElement {
    val id: Long
    val frame: PdfFrame

    data class Text(
        override val id: Long,
        val value: String = "",
        val style: PdfTextStyle = PdfTextStyle(),
        override val frame: PdfFrame = PdfFrame(0.06f, 0.06f, 0.88f, 0.2f),
        val linkUrl: String? = null
    ) : PdfElement

    data class Image(
        override val id: Long,
        val uri: Uri,
        override val frame: PdfFrame = PdfFrame(0.12f, 0.25f, 0.60f, 0.45f),
        val fillPage: Boolean = false,
        val aspectLocked: Boolean = false,
        val crop: PdfCrop = PdfCrop(),
        val rotation: Int = 0,
        val opacity: Float = 1f,
        val background: PdfInk? = null
    ) : PdfElement {
        val visibleFrame: PdfFrame get() = if (fillPage) PdfFrame.FullPage else frame
    }

    data class Shape(
        override val id: Long,
        val shape: PdfShape,
        val color: PdfInk?,
        override val frame: PdfFrame = PdfFrame(0.15f, 0.30f, 0.45f, 0.20f),
        val border: PdfInk? = null,
        val borderWidth: Float = 2f,
        val customFillColor: Int? = null,
        val customBorderColor: Int? = null
    ) : PdfElement {
        val fillArgb: Int? get() = customFillColor ?: color?.argb
        val borderArgb: Int? get() = customBorderColor ?: border?.argb

        fun withFillArgb(argb: Int?): Shape = if (argb == fillArgb) this else copy(color = null, customFillColor = argb)

        fun withBorderArgb(argb: Int?): Shape = if (argb == borderArgb) this else copy(border = null, customBorderColor = argb)
    }
}
