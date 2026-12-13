package com.enjale.docly.engine.pdf

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.URI
import java.util.Locale

internal data class PdfPageLink(val left: Float, val bottom: Float, val right: Float, val top: Float, val url: String)

internal fun pdfWebUrl(input: String): String? = runCatching {
    val uri = URI(input.trim())
    require(uri.scheme?.lowercase(Locale.ROOT) in setOf("https", "http") && uri.host != null)
    require(uri.userInfo == null && input.length <= 2048)
    uri.toASCIIString()
}.getOrNull()

/** Appends URI annotations only to a PDF just produced by Android's PdfDocument. */
internal fun appendDraftLinks(file: File, pages: List<List<PdfPageLink>>) {
    if (pages.all { it.isEmpty() }) return
    RandomAccessFile(file, "rw").use { pdf ->
        val length = pdf.length()
        val tail = pdf.text(maxOf(0L, length - 4096), minOf(length, 4096L).toInt())
        val previous = Regex("startxref\\s+(\\d+)\\s+%%EOF").findAll(tail).lastOrNull()
            ?.groupValues?.get(1)?.toLongOrNull() ?: linkFormatError()
        pdf.seek(previous)
        if (pdf.readLine()?.trim() != "xref") linkFormatError()
        val offsets = mutableMapOf<Int, Long>()
        while (true) {
            val header = pdf.readLine()?.trim()?.takeIf(String::isNotEmpty) ?: linkFormatError()
            if (header == "trailer") break
            val section = header.split(Regex("\\s+")).mapNotNull(String::toIntOrNull)
            if (section.size != 2 || section[1] !in 1..100_000) linkFormatError()
            repeat(section[1]) { index ->
                val fields = pdf.readLine()?.trim()?.split(Regex("\\s+")) ?: linkFormatError()
                if (fields.size == 3 && fields[1] == "00000" && fields[2] == "n") {
                    offsets[section[0] + index] = fields[0].toLong()
                }
            }
        }
        val trailer = pdf.text(pdf.filePointer, minOf(2048L, length - pdf.filePointer).toInt())
        val root = trailer.reference("Root")
        val size = Regex("/Size\\s+(\\d+)").find(trailer)?.groupValues?.get(1)?.toInt() ?: linkFormatError()
        fun dictionary(id: Int): String {
            val offset = offsets[id] ?: linkFormatError()
            val objectText = pdf.text(offset, minOf(32_768L, length - offset).toInt())
            val start = Regex("^\\s*$id\\s+0\\s+obj\\s*").find(objectText)?.range?.last?.plus(1) ?: linkFormatError()
            val end = objectText.indexOf("endobj", start)
            if (end <= start) linkFormatError()
            return objectText.substring(start, end).trim()
        }
        val ordered = mutableListOf<Pair<Int, String>>()
        val visited = mutableSetOf<Int>()
        fun visit(id: Int, depth: Int) {
            if (depth > 16 || !visited.add(id)) linkFormatError()
            val page = dictionary(id)
            if (Regex("/Type\\s*/Page(?![A-Za-z])").containsMatchIn(page)) {
                ordered += id to page
                return
            }
            val kids = Regex("/Kids\\s*\\[([^\\]]*)]").find(page)?.groupValues?.get(1) ?: linkFormatError()
            Regex("(\\d+)\\s+0\\s+R").findAll(kids).forEach { visit(it.groupValues[1].toInt(), depth + 1) }
        }
        visit(dictionary(root).reference("Pages"), 0)
        if (ordered.size != pages.size) linkFormatError()

        val changed = sortedMapOf<Int, Long>()
        var nextObject = size
        fun appendObject(id: Int, data: String) {
            changed[id] = pdf.filePointer
            pdf.writeBytes("$id 0 obj\n$data\nendobj\n")
        }
        pdf.seek(length)
        pdf.writeBytes("\n")
        for ((index, links) in pages.withIndex()) {
            if (links.isEmpty()) continue
            val (id, dictionary) = ordered[index]
            if ("/Annots" in dictionary || !dictionary.endsWith(">>")) linkFormatError()
            val annotations = links.map { link ->
                val address = pdfWebUrl(link.url) ?: linkFormatError()
                val uriHex = address.toByteArray(Charsets.US_ASCII).joinToString("") {
                    (it.toInt() and 255).toString(16).padStart(2, '0')
                }
                val annotation = nextObject++
                val rectangle = "%.3f %.3f %.3f %.3f".format(Locale.ROOT, link.left, link.bottom, link.right, link.top)
                appendObject(annotation, "<< /Type /Annot /Subtype /Link /Rect [$rectangle] /Border [0 0 0] /A << /S /URI /URI <$uriHex> >> >>")
                "$annotation 0 R"
            }
            appendObject(id, dictionary.dropLast(2) + "\n/Annots [${annotations.joinToString(" ")}] >>")
        }
        val xref = pdf.filePointer
        pdf.writeBytes("xref\n")
        for ((id, offset) in changed) {
            pdf.writeBytes("$id 1\n${offset.toString().padStart(10, '0')} 00000 n \n")
        }
        val info = Regex("/Info\\s+(\\d+\\s+0\\s+R)").find(trailer)?.groupValues?.get(1)
        pdf.writeBytes("trailer\n<< /Size $nextObject /Root $root 0 R /Prev $previous")
        info?.let { pdf.writeBytes(" /Info $it") }
        pdf.writeBytes(" >>\nstartxref\n$xref\n%%EOF\n")
    }
}

private fun String.reference(key: String): Int =
    Regex("/$key\\s+(\\d+)\\s+0\\s+R").find(this)?.groupValues?.get(1)?.toInt() ?: linkFormatError()

private fun RandomAccessFile.text(offset: Long, count: Int): String {
    if (offset < 0 || count < 0) linkFormatError()
    val bytes = ByteArray(count)
    seek(offset)
    readFully(bytes)
    return String(bytes, Charsets.ISO_8859_1)
}

private fun linkFormatError(): Nothing = throw IOException("Could not add links to the generated PDF")
