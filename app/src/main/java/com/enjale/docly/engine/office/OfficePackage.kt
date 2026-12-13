package com.enjale.docly.engine.office

import android.util.Xml
import com.enjale.docly.engine.pdf.PdfToolError
import com.enjale.docly.engine.pdf.PdfToolException
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipException
import java.util.zip.ZipFile

internal fun inspectOfficeInput(file: File): OfficeInput = try {
    ZipFile(file).use { zip ->
        if (zip.size() > 8_000) officeTooLarge()
        val names = mutableSetOf<String>()
        var uncompressedBytes = 0L
        for (entry in zip.entries()) {
            if (!names.add(entry.name)) invalidOffice()
            if (isActiveOfficePart(entry.name)) unsupportedOffice()
            val size = entry.size
            if (size < 0 || size > MAX_EXPANDED_BYTES - uncompressedBytes) officeTooLarge()
            uncompressedBytes += size
        }
        val manifest = zip.getEntry("[Content_Types].xml") ?: invalidOffice()
        if (manifest.size > MAX_MANIFEST_BYTES) officeTooLarge()
        val bytes = zip.getInputStream(manifest).use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count == -1) break
                if (count + output.size() > MAX_MANIFEST_BYTES) officeTooLarge()
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        val format = detectOfficeFormat(bytes)
        if (zip.getEntry(format.mainPart)?.isDirectory != false) invalidOffice()
        format
    }
} catch (failure: ZipException) {
    throw PdfToolException(PdfToolError.InvalidOffice, failure)
} catch (failure: XmlPullParserException) {
    throw PdfToolException(PdfToolError.InvalidOffice, failure)
}

private fun detectOfficeFormat(bytes: ByteArray): OfficeInput {
    val parser = Xml.newPullParser().apply {
        setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
        setInput(bytes.inputStream(), null)
    }
    var detected: OfficeInput? = null
    while (parser.nextToken() != XmlPullParser.END_DOCUMENT) {
        if (parser.eventType == XmlPullParser.DOCDECL) invalidOffice()
        if (parser.eventType != XmlPullParser.START_TAG) continue
        if (parser.depth == 1 && (parser.name != "Types" || parser.namespace != CONTENT_TYPES_NAMESPACE)) {
            invalidOffice()
        }
        if (parser.depth != 2 || parser.namespace != CONTENT_TYPES_NAMESPACE) continue
        val contentType = parser.getAttributeValue(null, "ContentType") ?: continue
        if (contentType.contains("macroEnabled", ignoreCase = true) ||
            contentType.contains("vbaProject", ignoreCase = true) ||
            contentType.contains("activeX", ignoreCase = true)
        ) unsupportedOffice()
        if (parser.name != "Override") continue
        val partName = parser.getAttributeValue(null, "PartName")
        val kind = OfficeInput.entries.firstOrNull { it.contentType == contentType && "/${it.mainPart}" == partName }
            ?: continue
        if (detected != null) invalidOffice()
        detected = kind
    }
    return detected ?: unsupportedOffice()
}

internal fun isActiveOfficePart(name: String): Boolean = name.split('/', '\\').any {
    it.equals("activeX", ignoreCase = true) || it.startsWith("vbaProject", ignoreCase = true)
}

internal fun invalidOffice(): Nothing = throw PdfToolException(PdfToolError.InvalidOffice)
internal fun officeTooLarge(): Nothing = throw PdfToolException(PdfToolError.OfficeTooLarge)
private fun unsupportedOffice(): Nothing = throw PdfToolException(PdfToolError.UnsupportedOffice)

private const val CONTENT_TYPES_NAMESPACE = "http://schemas.openxmlformats.org/package/2006/content-types"
private const val MAX_MANIFEST_BYTES = 1024 * 1024
private const val MAX_EXPANDED_BYTES = 256L * 1024 * 1024
