package com.enjale.docly.engine.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.os.Build
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File

internal class PdfCanvas(private val document: PdfDocument) {
    private var pageCount = 0

    fun page(orientation: PdfPageOrientation, draw: (Canvas) -> Unit) {
        val page = document.startPage(PdfDocument.PageInfo.Builder(orientation.width, orientation.height, ++pageCount).create())
        try {
            page.canvas.drawColor(Color.WHITE)
            draw(page.canvas)
        } finally {
            document.finishPage(page)
        }
    }
}

internal suspend fun writePdf(file: File, draw: suspend PdfCanvas.() -> Unit) {
    val document = PdfDocument()
    try {
        PdfCanvas(document).draw()
        currentCoroutineContext().ensureActive()
        file.outputStream().buffered().use(document::writeTo)
    } finally {
        document.close()
    }
}

internal fun PdfFrame.rect(orientation: PdfPageOrientation) = RectF(
    x * orientation.width, y * orientation.height,
    (x + width) * orientation.width, (y + height) * orientation.height
)

internal fun draftTextLayout(element: PdfElement.Text, orientation: PdfPageOrientation): StaticLayout {
    val style = element.style
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = style.customColor ?: style.color.argb
        textSize = style.size.toFloat()
        isUnderlineText = style.underline || element.linkUrl != null
        isStrikeThruText = style.strike
        val faceStyle = (if (style.bold) Typeface.BOLD else Typeface.NORMAL) or
            (if (style.italic) Typeface.ITALIC else Typeface.NORMAL)
        typeface = Typeface.create(style.font.androidFamily, faceStyle)
    }
    val text = when (style.list) {
        PdfList.None -> element.value
        PdfList.Bulleted -> element.value.lineSequence().joinToString("\n") { "•  $it" }
        PdfList.Numbered -> element.value.lineSequence().mapIndexed { index, line -> "${index + 1}.  $line" }.joinToString("\n")
    }
    val width = (element.frame.width * orientation.width).toInt().coerceAtLeast(1)
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
        .setTextDirection(android.text.TextDirectionHeuristics.LTR)
        .setAlignment(when (style.alignment) {
            PdfAlignment.Left, PdfAlignment.Justified -> Layout.Alignment.ALIGN_NORMAL
            PdfAlignment.Center -> Layout.Alignment.ALIGN_CENTER
            PdfAlignment.Right -> Layout.Alignment.ALIGN_OPPOSITE
        })
        .apply {
            if (Build.VERSION.SDK_INT >= 26 && style.alignment == PdfAlignment.Justified) {
                setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)
            }
        }
        .build()
}

internal fun Canvas.drawDraftImage(bitmap: Bitmap, frame: RectF, image: PdfElement.Image) {
    val crop = image.crop
    val left = (bitmap.width * crop.left).toInt().coerceIn(0, bitmap.width - 1)
    val top = (bitmap.height * crop.top).toInt().coerceIn(0, bitmap.height - 1)
    val source = Rect(left, top,
        (bitmap.width * (1 - crop.right)).toInt().coerceIn(left + 1, bitmap.width),
        (bitmap.height * (1 - crop.bottom)).toInt().coerceIn(top + 1, bitmap.height)
    )
    val rotated = image.rotation % 2 != 0
    val scaleX = frame.width() / if (rotated) source.height() else source.width()
    val scaleY = frame.height() / if (rotated) source.width() else source.height()
    val scale = if (image.fillPage) maxOf(scaleX, scaleY) else minOf(scaleX, scaleY)
    val halfWidth = source.width() * scale / 2f
    val halfHeight = source.height() * scale / 2f
    val destination = RectF(-halfWidth, -halfHeight, halfWidth, halfHeight)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (255 * image.opacity).toInt() }
    val saved = save()
    try {
        clipRect(frame)
        image.background?.let {
            val background = Paint().apply { color = it.argb }
            drawRect(frame, background)
        }
        translate(frame.centerX(), frame.centerY())
        rotate(image.rotation * 90f)
        drawBitmap(bitmap, source, destination, paint)
    } finally {
        restoreToCount(saved)
    }
}

internal fun Canvas.drawDraftShape(element: PdfElement.Shape, frame: RectF) {
    val inset = if (element.borderArgb != null) element.borderWidth / 2f else 0f
    val box = RectF(frame).apply { inset(inset.coerceAtMost(width() / 2), inset.coerceAtMost(height() / 2)) }
    val path = Path().apply {
        when (element.shape) {
            PdfShape.Rectangle -> addRect(box, Path.Direction.CW)
            PdfShape.Oval -> addOval(box, Path.Direction.CW)
            PdfShape.Line -> {
                moveTo(box.left, box.bottom)
                lineTo(box.right, box.top)
            }
            PdfShape.Triangle -> {
                moveTo(box.centerX(), box.top)
                lineTo(box.right, box.bottom)
                lineTo(box.left, box.bottom)
                close()
            }
            PdfShape.Diamond -> {
                moveTo(box.centerX(), box.top)
                lineTo(box.right, box.centerY())
                lineTo(box.centerX(), box.bottom)
                lineTo(box.left, box.centerY())
                close()
            }
            PdfShape.Star -> {
                for (index in 0 until 10) {
                    val angle = index * Math.PI / 5 - Math.PI / 2
                    val radius = if (index % 2 == 0) 0.5f else 0.22f
                    val x = box.centerX() + box.width() * radius * kotlin.math.cos(angle).toFloat()
                    val y = box.centerY() + box.height() * radius * kotlin.math.sin(angle).toFloat()
                    if (index == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            PdfShape.Wave -> {
                val w = frame.width()
                val h = frame.height()
                moveTo(frame.left, frame.bottom - h * 0.18f)
                cubicTo(frame.left + w * 0.35f, frame.top - h * 0.25f, frame.left + w * 0.54f,
                    frame.bottom + h * 0.12f, frame.right, frame.top)
                lineTo(frame.right, frame.bottom)
                lineTo(frame.left, frame.bottom)
                close()
            }
        }
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    element.fillArgb?.takeIf { element.shape != PdfShape.Line }?.let {
        paint.color = it
        drawPath(path, paint)
    }
    element.borderArgb?.let {
        paint.color = it
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = element.borderWidth
        paint.strokeJoin = Paint.Join.ROUND
        drawPath(path, paint)
    }
}
